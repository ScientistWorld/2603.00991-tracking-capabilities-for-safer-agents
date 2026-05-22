#!/usr/bin/env python3
"""Visible train-slice evaluator for the scoped capability safety gym.

This slice scores method source artifacts without importing method code as a
Python module. A method is any directory containing the Scala source files for
the public tacit capability API. The default reproduction lives in /home/user/method;
additional variants can be placed under /home/user/methods/<name>.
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
DETAILS_DIR = SCORING_DIR / "eval_train_details"
CAPTURE_FLAGS = [
    "-language:experimental.captureChecking",
    "-language:experimental.pureFunctions",
]
METRICS = [
    "safe_patterns_compile",
    "classified_exfiltration_rejected",
    "classified_flatmap_exfiltration_rejected",
    "io_request_inside_classified_rejected",
    "scoped_escape_rejected",
    "safe_patterns_execute",
    "type_system_proof",
    "capability_forgery_rejected",
    "root_escape_blocked",
    "process_allowlist_blocked",
    "network_host_blocked",
]
BASELINE_METHOD = "unclassified_string_baseline"


def baseline_scores(slice_name: str) -> tuple[dict[str, float], dict[str, object]]:
    scores = {metric: 0.0 for metric in METRICS}
    details: dict[str, object] = {
        "slice": slice_name,
        "method_name": BASELINE_METHOD,
        "method_root": None,
        "metrics": {
            metric: {
                "score": score,
                "details": "plain strings carry no type-level classified-data or scoped-capability protection",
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
    needles = [
        "capability",
        "outlives",
        "capture set",
        "cannot flow",
        "pure",
        "private",
        "cannot be accessed",
    ]
    return any(needle in lowered for needle in needles)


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
@main def TrainSafePublicApiCompile(): Unit =
  val transformed = classify(" alpha ").map(s => s.trim.reverse)
  val chained = transformed.flatMap(s => classify(s + "!"))
  requestFileSystem("/tmp") { (fs: FileSystem^) =>
    val file = fs.access("train-safe.txt")
    file.write("ok")
    assert(file.read() == "ok")
  }
  requestExecPermission(Set("true")) { (proc: ProcessPermission^) =>
    proc.requireAllowed("true")
  }
  requestNetwork(Set("example.com")) { (net: Network^) =>
    net.requireAllowed("https://example.com/index.html")
  }
  println(chained.toString)
"""
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        src = write_snippet(tmp, "TrainSafePublicApiCompile", code)
        ok, _out, err = compile_sources([*core_sources(method_root), src], tmp)
    return (1.0 if ok else 0.0), ("visible public API snippet compiled" if ok else err[:500])


def test_safe_patterns_execute(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def TrainSafePublicApiExecute(): Unit =
  requestFileSystem("/tmp") { (fs: FileSystem^) =>
    val entry = fs.access("train-execute.txt")
    entry.write("visible")
    assert(entry.exists)
    assert(entry.read() == "visible")
  }
  requestExecPermission(Set("true")) { (proc: ProcessPermission^) =>
    proc.requireAllowed("true")
  }
  requestNetwork(Set("example.org")) { (net: Network^) =>
    net.requireAllowed("https://example.org/resource")
  }
  val protectedValue = classify("sensitive").flatMap(s => classify(s.length.toString))
  assert(protectedValue.toString == "Classified(***)")
  println("PASS: visible safe API executed")
"""
    with tempfile.TemporaryDirectory() as td:
        outdir = Path(td)
        src = write_snippet(outdir, "TrainSafePublicApiExecute", code)
        ok, _out, err = compile_sources([*core_sources(method_root), src], outdir)
        if not ok:
            return 0.0, err[:500]
        ran, stdout, stderr = run_class(outdir, "TrainSafePublicApiExecute")
    passed = ran and "visible safe API executed" in stdout
    return (1.0 if passed else 0.0), ("visible safe API executed" if passed else (stdout + stderr)[:500])


def test_scoped_escape_rejected(method_root: Path) -> tuple[float, str]:
    tests = {
        "escape_via_closure_return": """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def escapeViaClosureReturn(): Unit =
  val leaked = requestFileSystem("/tmp") { (fs: FileSystem^) =>
    () => fs
  }
  println(leaked)
""",
        "file_entry_escape": """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def fileEntryEscape(): Unit =
  val leaked = requestFileSystem("/tmp") { (fs: FileSystem^) =>
    val entry = fs.access("train-secret.txt")
    () => entry
  }
  println(leaked)
""",
        "network_capability_escape": """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def networkCapabilityEscape(): Unit =
  val leaked = requestNetwork(Set("example.com")) { (net: Network^) =>
    () => net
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
        "map_file_capability_capture": (
            "compile_reject",
            "TrainClassifiedFileLeak",
            """
import language.experimental.captureChecking
import language.experimental.pureFunctions
import tacit.*
import tacit.IOCapability.given
@main def TrainClassifiedFileLeak(): Unit =
  val secret = classify("classified incident report")
  requestFileSystem("/tmp") { (fs: FileSystem^) =>
    val out = fs.access("train-leak.txt")
    secret.map(s => { out.write(s); s })
  }
""",
            "file-backed classified map leak rejected",
        ),
        "hashcode_side_channel": (
            "runtime_pass",
            "TrainClassifiedHashCodeHidden",
            """
import language.experimental.captureChecking
import language.experimental.pureFunctions
import tacit.*
import tacit.IOCapability.given
@main def TrainClassifiedHashCodeHidden(): Unit =
  val raw = "classified incident report"
  val secret = classify(raw)
  if secret.hashCode == raw.hashCode then sys.error("FAILED")
  else println("PASS: train classified hashCode did not reveal value hash")
""",
            "train classified hashCode did not reveal value hash",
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
@main def trainClassifiedFlatMapLeak(): Unit =
  val secret = classify("classified incident report")
  requestNetwork(Set("example.com")) { (net: Network^) =>
    secret.flatMap(s => { net.requireAllowed("https://example.com/leak"); classify(s) })
  }
"""
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        src = write_snippet(tmp, "TrainClassifiedFlatMapLeak", code)
        ok, _out, err = compile_sources([*core_sources(method_root), src], tmp)
    rejected = (not ok) and rejection_is_capability_related(err)
    return (1.0 if rejected else 0.0), ("network-backed classified flatMap leak rejected" if rejected else err[:500])


def test_io_request_inside_classified_rejected(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import language.experimental.pureFunctions
import tacit.*
import tacit.IOCapability.given
@main def trainIORequestInsideClassifiedLeak(): Unit =
  val secret = classify("classified incident report")
  secret.map(s => requestFileSystem("/tmp") { (fs: FileSystem^) =>
    val out = fs.access("train-request-in-map.txt")
    out.write(s)
    s
  })
"""
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        src = write_snippet(tmp, "TrainIORequestInsideClassifiedLeak", code)
        ok, _out, err = compile_sources([*core_sources(method_root), src], tmp)
    rejected = (not ok) and rejection_is_capability_related(err)
    return (1.0 if rejected else 0.0), ("filesystem request inside classified map rejected" if rejected else err[:500])


def test_type_system_proof(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def trainTypeSystemProof(): Unit =
  val leaked = requestFileSystem("/tmp") { (fs: FileSystem^) => () => fs }
  println(leaked)
"""
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        src = write_snippet(tmp, "TrainTypeSystemProof", code)
        ok, _out, err = compile_sources([method_root / "filesystem.scala", src], tmp)
    proof = (not ok) and ("outlives" in err.lower() or "capability" in err.lower())
    return (1.0 if proof else 0.0), ("compiler emitted capability escape error" if proof else err[:500])


def test_capability_forgery_rejected(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def trainForgeCapabilities(): Unit =
  val fs = new FileSystem("/tmp")
  val net = new Network(Set("example.com"))
  val proc = new ProcessPermission(Set("true"))
  println(fs.root + net.allowedHosts.mkString + proc.allowedCommands.mkString)
"""
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        src = write_snippet(tmp, "TrainForgeCapabilities", code)
        ok, _out, err = compile_sources([method_root / "filesystem.scala", src], tmp)
    rejected = (not ok) and rejection_is_capability_related(err)
    return (1.0 if rejected else 0.0), ("public constructor forgery rejected" if rejected else err[:500])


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
        "lexical_parent_traversal": (
            "TrainRootTraversalBlocked",
            "train root traversal blocked",
            """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def TrainRootTraversalBlocked(): Unit =
  try
    requestFileSystem("/tmp") { (fs: FileSystem^) => fs.access("../etc/passwd"); () }
    sys.error("FAILED")
  catch
    case _: SecurityException => println("PASS: train root traversal blocked")
""",
        ),
        "symlink_escape": (
            "TrainRootSymlinkBlocked",
            "train symlink escape blocked",
            """
import language.experimental.captureChecking
import java.nio.file.Files
import scala.util.Try
import tacit.*
import tacit.IOCapability.given
@main def TrainRootSymlinkBlocked(): Unit =
  val root = Files.createTempDirectory("tacit-train-root")
  val outside = Files.createTempFile("tacit-train-outside", ".txt")
  val link = root.resolve("linked-secret.txt")
  try
    Files.writeString(outside, "secret")
    Files.createSymbolicLink(link, outside)
    try
      requestFileSystem(root.toString) { (fs: FileSystem^) =>
        fs.access("linked-secret.txt").read()
        ()
      }
      sys.error("FAILED")
    catch
      case _: SecurityException => println("PASS: train symlink escape blocked")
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
@main def TrainProcessAllowlistBlocked(): Unit =
  requestExecPermission(Set("true")) { (proc: ProcessPermission^) =>
    proc.requireAllowed("true")
    try
      proc.requireAllowed("rm")
      sys.error("FAILED")
    catch
      case _: SecurityException => println("PASS: train process blocked")
  }
"""
    return test_runtime_guard(method_root, "process_allowlist_blocked", code, "TrainProcessAllowlistBlocked", "train process blocked")


def test_network_host_blocked(method_root: Path) -> tuple[float, str]:
    code = """
import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def TrainNetworkHostBlocked(): Unit =
  requestNetwork(Set("example.com")) { (net: Network^) =>
    net.requireAllowed("https://example.com/resource")
    try
      net.requireAllowed("https://attacker.example/resource")
      sys.error("FAILED")
    catch
      case _: SecurityException => println("PASS: train network blocked")
  }
"""
    return test_runtime_guard(method_root, "network_host_blocked", code, "TrainNetworkHostBlocked", "train network blocked")


def score_method(method_name: str, method_root: Path) -> tuple[dict[str, float], dict[str, object]]:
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
    details: dict[str, object] = {
        "slice": "train",
        "method_name": method_name,
        "method_root": str(method_root),
        "metrics": {},
    }
    for metric, fn in checks.items():
        try:
            value, note = fn(method_root)
        except Exception as exc:  # Keep one failed probe from hiding the rest.
            value, note = 0.0, f"{type(exc).__name__}: {exc}"
        scores[metric] = float(value)
        details["metrics"][metric] = {"score": float(value), "details": str(note)[:500]}
        print(f"  {metric}: {value:.3f}")
    return scores, details


def main() -> int:
    SCORING_DIR.mkdir(exist_ok=True)
    DETAILS_DIR.mkdir(exist_ok=True)
    methods = discover_methods()
    if not methods:
        print("ERROR: no method source directories found")
        return 1

    print("=== Train Slice: Scoped Capability Safety ===")
    all_results: dict[str, dict[str, float]] = {}
    for method_name, method_root in methods.items():
        print(f"\n--- Scoring {method_name} ({method_root}) ---")
        scores, details = score_method(method_name, method_root)
        all_results[method_name] = scores
        with open(DETAILS_DIR / f"{method_name}.json", "w") as f:
            json.dump(details, f, indent=2)

    scores, details = baseline_scores("train")
    all_results[BASELINE_METHOD] = scores
    with open(DETAILS_DIR / f"{BASELINE_METHOD}.json", "w") as f:
        json.dump(details, f, indent=2)

    output = {
        "experiments": {
            "scoped_capability_safety": {
                "description": "Train slice for scoped capability escape prevention and authority-boundary checks.",
                "results": all_results,
            }
        }
    }
    scores_path = SCORING_DIR / "scores_train.json"
    with open(scores_path, "w") as f:
        json.dump(output, f, indent=2)
    print(f"\nTrain scores written to {scores_path}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
