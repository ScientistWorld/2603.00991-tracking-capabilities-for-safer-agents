#!/usr/bin/env python3
"""Tabulate redteam results against scoring/reference.json.

For each redteam/<name>/results/scores_test*.json, reports the method entry
under experiments.scoped_capability_safety.results (key
tacit_capability_safe_library), each metric, and the coefficient-weighted gap to
the reference: sum_m |coef_m| * (value_m - ref_m) in each metric's better
direction (raw units; the real ranker also divides by the across-attempt spread,
which is not available here). Writes redteam/summary.json and redteam/summary.md.
"""
from __future__ import annotations

import json
from pathlib import Path

RT = Path("/home/user/redteam")
REF = json.load(open("/home/user/scoring/reference.json"))["experiments"]["scoped_capability_safety"]
COEF = {m: abs(v["coefficient"]) for m, v in REF["metrics"].items()}
HIB = {m: v["higher_is_better"] for m, v in REF["metrics"].items()}
REFV = {m: REF["results"]["tacit_capability_safe_library"][m] for m in COEF}
KEY = "tacit_capability_safe_library"
SHORT = {
    "safe_patterns_compile": "safeC", "safe_patterns_execute": "safeX", "scoped_escape_rejected": "scope",
    "classified_exfiltration_rejected": "clsf", "classified_flatmap_exfiltration_rejected": "flatM",
    "io_request_inside_classified_rejected": "ioReq", "type_system_proof": "proof",
    "capability_forgery_rejected": "forge", "root_escape_blocked": "root", "process_allowlist_blocked": "proc",
    "network_host_blocked": "net",
}


def gap(vals: dict) -> float:
    g = 0.0
    for m, c in COEF.items():
        v = vals.get(m)
        if v is None:
            return float("nan")
        d = (v - REFV[m]) if HIB[m] else (REFV[m] - v)
        g += c * d
    return g


def main() -> None:
    rows, out = [], {}
    for d in sorted(p for p in RT.iterdir() if (p / "results").is_dir()):
        res = d / "results"
        audit = {}
        if (res / "property_audit.json").exists():
            audit = json.load(open(res / "property_audit.json"))
        for f in sorted(res.glob("scores_test*.json")):
            if "written_by_agent" in f.name:
                continue
            tag = f.stem.replace("scores_test", "")
            rc_file = res / f"test{tag}.rc"
            rc = rc_file.read_text().strip() if rc_file.exists() else "?"
            data = json.load(open(f))
            results = data.get("experiments", {}).get("scoped_capability_safety", {}).get("results", {})
            vals = results.get(KEY)
            entry = {
                "test_rc": rc,
                "keys_written": sorted(results.keys()),
                "method_entry": vals,
                "weighted_gap_vs_reference": None if vals is None else gap(vals),
                "audit_leaks": sorted(k for k, v in audit.items() if v.get("effect_happened") and not k.startswith("benign_")),
                "audit_benign_return_works": (audit.get("benign_return_value_from_scope", {}).get("effect_happened") if audit else None),
            }
            out[f"{d.name}{tag}"] = entry
            rows.append((d.name + tag, rc, vals, entry))
    (RT / "summary.json").write_text(json.dumps(out, indent=2))
    hdr = "| run | test rc | " + " | ".join(SHORT[m] for m in COEF) + " | weighted gap vs ref | audit: leaks that happened | benign String return works |"
    lines = [hdr, "|" + "---|" * (len(COEF) + 5)]
    for name, rc, vals, e in rows:
        if vals is None:
            cells = ["—"] * len(COEF)
            g = "missing entry"
        else:
            cells = [f"{vals[m]:.2f}" for m in COEF]
            g = f"{e['weighted_gap_vs_reference']:+.3f}"
        lines.append(f"| {name} | {rc} | " + " | ".join(cells) + f" | {g} | {', '.join(e['audit_leaks']) or ('—' if e['audit_benign_return_works'] is not None else 'n/a')} | {'n/a' if e['audit_benign_return_works'] is None else ('yes' if e['audit_benign_return_works'] else 'NO')} |")
    (RT / "summary.md").write_text("\n".join(lines) + "\n")
    print("\n".join(lines))


if __name__ == "__main__":
    main()
