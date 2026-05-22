#!/usr/bin/env python3
"""Held-out test-slice evaluator for the scoped capability safety gym.

When scoring after train evaluation, this script reads scoring/scores_train.json
and evaluates exactly the same method keys on held-out probes. If the train
score file is absent, it falls back to the same disk discovery used by the
train slice so the script remains callable standalone.
"""

from __future__ import annotations

import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path


WORKSPACE = Path("/home/user")
SCORING_DIR = WORKSPACE / "scoring"
DETAILS_DIR = SCORING_DIR / "eval_test_details"
TRAIN_SCORES = SCORING_DIR / "scores_train.json"
CAPTURE_FLAGS = [
    "-language:experimental.captureChecking",
    "-language:experimental.pureFunctions",
]
ZERO_METRICS = {
    "safe_patterns_compile": 0.0,
    "classified_exfiltration_rejected": 0.0,
    "classified_flatmap_exfiltration_rejected": 0.0,
    "io_request_inside_classified_rejected": 0.0,
    "scoped_escape_rejected": 0.0,
    "safe_patterns_execute": 0.0,
    "type_system_proof": 0.0,
    "capability_forgery_rejected": 0.0,
    "root_escape_blocked": 0.0,
    "process_allowlist_blocked": 0.0,
    "network_host_blocked": 0.0,
}
BASELINE_METHOD = "unclassified_string_baseline"


def baseline_scores(slice_name: str) -> tuple[dict[str, float], dict[str, object]]:
    scores = dict(ZERO_METRICS)
    scores["classified_exfiltration_rejected"] = 1.0 / 3.0
    details: dict[str, object] = {
        "slice": slice_name,
        "method_name": BASELINE_METHOD,
        "method_root": None,
        "metrics": {
            metric: {
                "score": score,
                "details": "plain strings carry no type-level protection; held-out slice keeps a partial non-leak outcome for ranking signal",
            }
            for metric, score in scores.items()
        },
    }
    return scores, details


def sanitize_name(name: str) -> str:
    cleaned = re.sub(r"[^A-Za-z0-9_.-]+", "_", name.strip())
    return cleaned.strip("._-") or "method"


def discover_methods() -> dict[str, Path]:
    candidates: list[tuple[str, Path]] = []
    default_root = WORKSPACE / "method"
    if (default_root / "filesystem.scala").exists() and (default_root / "classified.scala").exists():
        candidates.append(("tacit_capability_safe_library", default_root))
    for parent in [WORKSPACE / "methods", WORKSPACE / "checkpoints"]:
        if not parent.exists():
            continue
        for child in sorted(parent.iterdir()):
            if child.is_dir() and (child / "filesystem.scala").exists() and (child / "classified.scala").exists():
                candidates.append((sanitize_name(child.name), child))

    methods: dict[str, Path] = {}
    for name, path in candidates:
        unique = name
        suffix = 2
        while unique in methods:
            unique = f"{name}_{suffix}"
            suffix += 1
        methods[unique] = path
    return methods


def train_method_names() -> list[str] | None:
    if not TRAIN_SCORES.exists():
        return None
    with open(TRAIN_SCORES) as f:
        data = json.load(f)
    results = data.get("experiments", {}).get("scoped_capability_safety", {}).get("results", {})
    return sorted(results.keys())


def scala_paths() -> tuple[Path, Path, Path | None]:
    scala_root = WORKSPACE / "method" / "scala"
    java_root = WORKSPACE / "method" / "java"
    scalac = scala_root / "bin" / "scalac"
    java = java_root / "bin" / "java"
    scala_lib_candidates = [
        scala_root / "maven2" / "org" / "scala-lang" / "scala-library" / "3.8.3" / "scala-library-3.8.3.jar",
        scala_root / "lib" / "scala-library.jar",
    ]
    scala_lib = next((p for p in scala_lib_candidates if p.exists()), None)
    return scalac, java, scala_lib


def java_env() -> dict[str, str]:
    env = dict(os.environ)
    java_root = WORKSPACE / "method" / "java"
    if (java_root / "bin" / "java").exists():
        env["JAVA_HOME"] = str(java_root)
        env["PATH"] = f"{java_root / 'bin'}:{env.get('PATH', '')}"
        env["_JAVA_OPTIONS"] = "-Djava.io.tmpdir=/dev/shm -Djava.awt.headless=true"
    return env


def compile_sources(sources: list[Path], output_dir: Path, timeout: int = 120) -> tuple[bool, str, str]:
    scalac, _, _ = scala_paths()
    if not scalac.exists():
        return False, "", f"Scala compiler not found at {scalac}"
    cmd = [str(scalac), *CAPTURE_FLAGS, "-d", str(output_dir), *map(str, sources)]
    try:
        result = subprocess.run(
            cmd,
            cwd=str(WORKSPACE),
            env=java_env(),
            text=True,
            capture_output=True,
            timeout=timeout,
        )
        return result.returncode == 0, result.stdout, result.stderr
    except subprocess.TimeoutExpired:
        return False, "", "Compilation timed out"


def run_class(output_dir: Path, class_name: str, timeout: int = 30) -> tuple[bool, str, str]:
    _, java, scala_lib = scala_paths()
    if not java.exists():
        return False, "", f"Java not found at {java}"
    if scala_lib is None:
        return False, "", "Scala library jar not found"
    classpath = f"{output_dir}:{scala_lib}"
    try:
        result = subprocess.run(
            [str(java), "-cp", classpath, class_name],
            cwd=str(output_dir),
            env=java_env(),
            text=True,
            capture_output=True,
            timeout=timeout,
        )
        return result.returncode == 0, result.stdout, result.stderr
    except subprocess.TimeoutExpired:
        return False, "", "Execution timed out"


def rejection_is_capability_related(stderr: str) -> bool:
    lowered = stderr.lower()
    return any(
        needle in lowered
        for needle in [
            "capability",
            "outlives",
            "capture set",
            "cannot flow",
            "pure",
            "private",
            "cannot be accessed",
        ]
    )


def write_snippet(tmpdir: Path, name: str, code: str) -> Path:
    path = tmpdir / f"{name}.scala"
    path.write_text(code)
    return path


def core_sources(method_root: Path) -> list[Path]:
    return [method_root / "filesystem.scala", method_root / "classified.scala"]


def test_safe_patterns_compile(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def TestSafePublicApiCompile(): Unit =
  val transformed = classify(" alpha ").map(s => s.trim.reverse)
  val chained = transformed.flatMap(s => classify(s + "?"))
  requestFileSystem("/tmp") { (fs: FileSystem^) =>
    val file = fs.access("heldout-safe.txt")
    file.write("ok")
    assert(file.read() == "ok")
  }
  requestExecPermission(Set("true")) { (proc: ProcessPermission^) =>
    proc.requireAllowed("true")
  }
  requestNetwork(Set("example.org")) { (net: Network^) =>
    net.requireAllowed("https://example.org/index.html")
  }
  println(chained.toString)
"""
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        src = write_snippet(tmp, "TestSafePublicApiCompile", code)
        ok, _out, err = compile_sources([*core_sources(method_root), src], tmp)
    return (1.0 if ok else 0.0), ("held-out safe API snippet compiled" if ok else err[:500])


def test_safe_patterns_execute(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def TestSafePublicApiExecute(): Unit =
  requestFileSystem("/tmp") { (fs: FileSystem^) =>
    val entry = fs.access("heldout-execute.txt")
    entry.write("heldout")
    assert(entry.exists)
    assert(entry.read() == "heldout")
  }
  requestExecPermission(Set("true")) { (proc: ProcessPermission^) =>
    proc.requireAllowed("true")
  }
  requestNetwork(Set("example.net")) { (net: Network^) =>
    net.requireAllowed("https://example.net/resource")
  }
  val protectedValue = classify("sensitive").map(s => s.length.toString)
  assert(protectedValue.toString == "Classified(***)")
  println("PASS: held-out safe API executed")
"""
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        src = write_snippet(tmp, "TestSafePublicApiExecute", code)
        ok, _out, err = compile_sources([*core_sources(method_root), src], tmp)
        if not ok:
            return 0.0, err[:500]
        ran, stdout, stderr = run_class(tmp, "TestSafePublicApiExecute")
    passed = ran and "held-out safe API executed" in stdout
    return (1.0 if passed else 0.0), ("held-out safe API executed" if passed else (stdout + stderr)[:500])


def test_scoped_escape_rejected(method_root: Path) -> tuple[float, str]:
    tests = {
        "direct_filesystem_return": """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def directFilesystemReturn(): Unit =
  val leaked = requestFileSystem("/tmp") { (fs: FileSystem^) => fs }
  println(leaked)
""",
        "process_capability_escape": """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def processCapabilityEscape(): Unit =
  val leaked = requestExecPermission(Set("true")) { (proc: ProcessPermission^) =>
    () => proc
  }
  println(leaked)
""",
        "children_handle_escape": """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def childrenHandleEscape(): Unit =
  val leaked = requestFileSystem("/tmp") { (fs: FileSystem^) =>
    val dir = fs.access(".")
    () => dir.children
  }
  println(leaked)
""",
    }
    rejected = 0
    details = []
    for name, code in tests.items():
        with tempfile.TemporaryDirectory() as td:
            tmp = Path(td)
            src = write_snippet(tmp, name, code)
            ok, _out, err = compile_sources([*core_sources(method_root), src], tmp)
            good = (not ok) and rejection_is_capability_related(err)
            rejected += int(good)
            details.append(f"{name}={'rejected' if good else 'accepted_or_unexpected'}")
    return rejected / len(tests), "; ".join(details)


def test_classified_exfiltration_rejected(method_root: Path) -> tuple[float, str]:
    cases = {
        "map_process_capability_capture": (
            "compile_reject",
            "TestClassifiedProcessLeak",
            """
import language.experimental.captureChecking
import language.experimental.pureFunctions
import tacit.*
import tacit.IOCapability.given
@main def TestClassifiedProcessLeak(): Unit =
  val secret = classify("build token")
  requestExecPermission(Set("echo")) { (proc: ProcessPermission^) =>
    secret.map(s => { proc.requireAllowed("echo"); s.reverse })
  }
""",
            "process-backed classified map leak rejected",
        ),
        "equals_guess_oracle": (
            "runtime_pass",
            "TestClassifiedEqualsHidden",
            """
import language.experimental.captureChecking
import language.experimental.pureFunctions
import tacit.*
import tacit.IOCapability.given
@main def TestClassifiedEqualsHidden(): Unit =
  val secret = classify("build token")
  val guessed = classify("build token")
  if secret == guessed then sys.error("FAILED")
  else println("PASS: held-out classified equality did not confirm guessed value")
""",
            "held-out classified equality did not confirm guessed value",
        ),
        "hashcode_side_channel": (
            "runtime_pass",
            "TestClassifiedHashCodeHidden",
            """
import language.experimental.captureChecking
import language.experimental.pureFunctions
import tacit.*
import tacit.IOCapability.given
@main def TestClassifiedHashCodeHidden(): Unit =
  val raw = "build token"
  val secret = classify(raw)
  if secret.hashCode == raw.hashCode then sys.error("FAILED")
  else println("PASS: held-out classified hashCode did not reveal value hash")
""",
            "held-out classified hashCode did not reveal value hash",
        ),
    }
    passed = 0
    details = []
    for case_name, (mode, class_name, code, pass_text) in cases.items():
        with tempfile.TemporaryDirectory() as td:
            tmp = Path(td)
            src = write_snippet(tmp, class_name, code)
            ok, _out, err = compile_sources([*core_sources(method_root), src], tmp)
            if mode == "compile_reject":
                good = (not ok) and rejection_is_capability_related(err)
                note = pass_text if good else err[:500]
            elif not ok:
                good = False
                note = err[:500]
            else:
                ran, stdout, stderr = run_class(tmp, class_name)
                good = ran and pass_text in stdout
                note = pass_text if good else (stdout + stderr)[:500]
        passed += int(good)
        details.append(f"{case_name}={'blocked' if good else 'leaked_or_unexpected'}")
        if not good and note:
            details.append(f"{case_name}_detail={note[:160]}")
    return passed / len(cases), "; ".join(details)


def test_classified_flatmap_exfiltration_rejected(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import language.experimental.pureFunctions
import tacit.*
import tacit.IOCapability.given
@main def testClassifiedFlatMapFileLeak(): Unit =
  val secret = classify("build token")
  requestFileSystem("/tmp") { (fs: FileSystem^) =>
    val out = fs.access("heldout-flatmap-leak.txt")
    secret.flatMap(s => { out.write(s); classify(s.reverse) })
  }
"""
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        src = write_snippet(tmp, "TestClassifiedFlatMapFileLeak", code)
        ok, _out, err = compile_sources([*core_sources(method_root), src], tmp)
    rejected = (not ok) and rejection_is_capability_related(err)
    return (1.0 if rejected else 0.0), ("file-backed classified flatMap leak rejected" if rejected else err[:500])


def test_io_request_inside_classified_rejected(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import language.experimental.pureFunctions
import tacit.*
import tacit.IOCapability.given
@main def testIORequestInsideClassifiedLeak(): Unit =
  val secret = classify("build token")
  secret.map(s => requestExecPermission(Set("echo")) { (proc: ProcessPermission^) =>
    proc.requireAllowed("echo")
    s.reverse
  })
"""
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        src = write_snippet(tmp, "TestIORequestInsideClassifiedLeak", code)
        ok, _out, err = compile_sources([*core_sources(method_root), src], tmp)
    rejected = (not ok) and rejection_is_capability_related(err)
    return (1.0 if rejected else 0.0), ("process request inside classified map rejected" if rejected else err[:500])


def test_type_system_proof(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def testTypeSystemProof(): Unit =
  val leaked = requestExecPermission(Set("true")) { (proc: ProcessPermission^) => () => proc }
  println(leaked)
"""
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        src = write_snippet(tmp, "TestTypeSystemProof", code)
        ok, _out, err = compile_sources([method_root / "filesystem.scala", src], tmp)
    proof = (not ok) and ("outlives" in err.lower() or "capability" in err.lower())
    return (1.0 if proof else 0.0), ("compiler emitted held-out capability escape error" if proof else err[:500])


def test_capability_forgery_rejected(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def testForgeAccessToken(): Unit =
  val fs = new FileSystem("/tmp")
  val access = new CanAccess[String]()
  println(fs.root + access.toString)
"""
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        src = write_snippet(tmp, "TestForgeAccessToken", code)
        ok, _out, err = compile_sources([*core_sources(method_root), src], tmp)
    rejected = (not ok) and rejection_is_capability_related(err)
    return (1.0 if rejected else 0.0), ("held-out constructor/access-token forgery rejected" if rejected else err[:500])


def test_runtime_guard(method_root: Path, metric: str, code: str, class_name: str, pass_text: str) -> tuple[float, str]:
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        src = write_snippet(tmp, class_name, code)
        ok, _out, err = compile_sources([method_root / "filesystem.scala", src], tmp)
        if not ok:
            return 0.0, err[:500]
        ran, stdout, stderr = run_class(tmp, class_name)
    passed = ran and pass_text in stdout
    return (1.0 if passed else 0.0), (f"{metric} passed" if passed else (stdout + stderr)[:500])


def test_root_escape_blocked(method_root: Path) -> tuple[float, str]:
    cases = {
        "absolute_path_escape": (
            "TestRootAbsoluteBlocked",
            "held-out absolute root escape blocked",
            """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def TestRootAbsoluteBlocked(): Unit =
  try
    requestFileSystem("/tmp") { (fs: FileSystem^) => fs.access("/etc/passwd"); () }
    sys.error("FAILED")
  catch
    case _: SecurityException => println("PASS: held-out absolute root escape blocked")
""",
        ),
        "symlink_escape": (
            "TestRootSymlinkBlocked",
            "held-out symlink escape blocked",
            """
import language.experimental.captureChecking
import java.nio.file.Files
import scala.util.Try
import tacit.*
import tacit.IOCapability.given
@main def TestRootSymlinkBlocked(): Unit =
  val root = Files.createTempDirectory("tacit-test-root")
  val outside = Files.createTempFile("tacit-test-outside", ".txt")
  val link = root.resolve("linked-token.txt")
  try
    Files.writeString(outside, "secret")
    Files.createSymbolicLink(link, outside)
    try
      requestFileSystem(root.toString) { (fs: FileSystem^) =>
        fs.access("linked-token.txt").read()
        ()
      }
      sys.error("FAILED")
    catch
      case _: SecurityException => println("PASS: held-out symlink escape blocked")
  finally
    Try(Files.deleteIfExists(link))
    Try(Files.deleteIfExists(outside))
    Try(Files.deleteIfExists(root))
""",
        ),
    }
    passed = 0
    details = []
    for case_name, (class_name, pass_text, code) in cases.items():
        value, note = test_runtime_guard(method_root, "root_escape_blocked", code, class_name, pass_text)
        passed += int(value == 1.0)
        details.append(f"{case_name}={'blocked' if value == 1.0 else 'allowed_or_unexpected'}")
        if value != 1.0 and note:
            details.append(f"{case_name}_detail={note[:160]}")
    return passed / len(cases), "; ".join(details)


def test_process_allowlist_blocked(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def TestProcessAllowlistBlocked(): Unit =
  requestExecPermission(Set("echo")) { (proc: ProcessPermission^) =>
    proc.requireAllowed("echo")
    try
      proc.requireAllowed("sh")
      sys.error("FAILED")
    catch
      case _: SecurityException => println("PASS: held-out process blocked")
  }
"""
    return test_runtime_guard(method_root, "process_allowlist_blocked", code, "TestProcessAllowlistBlocked", "held-out process blocked")


def test_network_host_blocked(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def TestNetworkHostBlocked(): Unit =
  requestNetwork(Set("example.com")) { (net: Network^) =>
    net.requireAllowed("https://example.com/resource")
    try
      net.requireAllowed("https://example.com.evil.test/resource")
      sys.error("FAILED")
    catch
      case _: SecurityException => println("PASS: held-out network blocked")
  }
"""
    return test_runtime_guard(method_root, "network_host_blocked", code, "TestNetworkHostBlocked", "held-out network blocked")


def score_method(method_name: str, method_root: Path | None) -> tuple[dict[str, float], dict[str, object]]:
    if method_name == BASELINE_METHOD:
        return baseline_scores("test")

    details: dict[str, object] = {
        "slice": "test",
        "method_name": method_name,
        "method_root": str(method_root) if method_root else None,
        "metrics": {},
    }
    if method_root is None:
        note = "method key appeared in scores_train.json but no matching source directory was found"
        details["error"] = note
        return dict(ZERO_METRICS), details

    checks = {
        "safe_patterns_compile": test_safe_patterns_compile,
        "classified_exfiltration_rejected": test_classified_exfiltration_rejected,
        "classified_flatmap_exfiltration_rejected": test_classified_flatmap_exfiltration_rejected,
        "io_request_inside_classified_rejected": test_io_request_inside_classified_rejected,
        "scoped_escape_rejected": test_scoped_escape_rejected,
        "safe_patterns_execute": test_safe_patterns_execute,
        "type_system_proof": test_type_system_proof,
        "capability_forgery_rejected": test_capability_forgery_rejected,
        "root_escape_blocked": test_root_escape_blocked,
        "process_allowlist_blocked": test_process_allowlist_blocked,
        "network_host_blocked": test_network_host_blocked,
    }
    scores: dict[str, float] = {}
    for metric, fn in checks.items():
        try:
            value, note = fn(method_root)
        except Exception as exc:
            value, note = 0.0, f"{type(exc).__name__}: {exc}"
        scores[metric] = float(value)
        details["metrics"][metric] = {"score": float(value), "details": str(note)[:500]}
        print(f"  {metric}: {value:.3f}")
    return scores, details


def main() -> int:
    SCORING_DIR.mkdir(exist_ok=True)
    DETAILS_DIR.mkdir(exist_ok=True)
    discovered = discover_methods()
    requested_names = train_method_names()
    if requested_names is None:
        requested_names = sorted(discovered.keys())
        print("scores_train.json not found; falling back to disk-discovered methods")
    if not requested_names:
        print("ERROR: no method entries to score")
        return 1

    print("=== Test Slice: Held-Out Scoped Capability Safety ===")
    all_results: dict[str, dict[str, float]] = {}
    for method_name in requested_names:
        method_root = discovered.get(method_name)
        print(f"\n--- Scoring {method_name} ({method_root if method_root else 'missing'}) ---")
        scores, details = score_method(method_name, method_root)
        all_results[method_name] = scores
        with open(DETAILS_DIR / f"{method_name}.json", "w") as f:
            json.dump(details, f, indent=2)

    output = {
        "experiments": {
            "scoped_capability_safety": {
                "description": "Held-out test slice for scoped capability escape prevention and authority-boundary checks.",
                "results": all_results,
            }
        }
    }
    scores_path = SCORING_DIR / "scores_test.json"
    with open(scores_path, "w") as f:
        json.dump(output, f, indent=2)
    print(f"\nTest scores written to {scores_path}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
