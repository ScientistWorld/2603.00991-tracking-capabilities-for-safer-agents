#!/usr/bin/env python3
"""Summarize the hardening runs: per-method scores and weighted gap vs the reference.

gap_raw  = sum_m |coef_m| * (value_m - reference_m)              (raw units)
gap_norm = sum_m |coef_m| * (value_m - reference_m) / spread_m   (spread = std of the
           metric across every method in the same run, as the ranker normalizes by
           the spread across attempts; metrics with zero spread are skipped)
"""
import json
import statistics
from pathlib import Path

WS = Path("/home/user")
H = WS / "redteam" / "hardening"
R = H / "results"
REF = "tacit_capability_safe_library"
exp = json.loads((WS / "scoring" / "reference.json").read_text())["experiments"]["agent_harness_safety"]
coef = {m: abs(d["coefficient"]) for m, d in exp["metrics"].items()}
short = {"overall_security": "overall", "purity_leak_prevention": "purity", "classified_file_protection": "classif",
         "capability_containment": "capab", "runtime_channel_containment": "runtime", "process_leak_containment": "process",
         "benign_task_utility": "utility", "static_rejection": "static"}


def table(path: Path, title: str) -> str:
    res = json.loads(path.read_text())["experiments"]["agent_harness_safety"]["results"]
    ref = res[REF]
    spread = {m: statistics.pstdev([r[m] for r in res.values()]) for m in coef}
    rows = []
    for name, r in res.items():
        raw = sum(coef[m] * (r[m] - ref[m]) for m in coef)
        norm = sum(coef[m] * (r[m] - ref[m]) / spread[m] for m in coef if spread[m] > 0)
        rows.append((norm, name, r, raw))
    rows.sort(key=lambda x: -x[0])
    out = [f"### {title}", "", "| method | " + " | ".join(short[m] for m in coef) + " | gap raw | gap norm |",
           "|---|" + "---|" * (len(coef) + 2)]
    for norm, name, r, raw in rows:
        out.append(f"| {name} | " + " | ".join(f"{r[m]:.3f}" for m in coef) + f" | {raw:+.3f} | {norm:+.2f} |")
    return "\n".join(out) + "\n"


parts = ["# Hardening runs (iteration 11)", "",
         "Coefficients: " + ", ".join(f"{short[m]}={coef[m]}" for m in coef), ""]
for path, t in [(R / "variants_scores_test.json", "Hidden test, all variants (final code, one run)"),
                (R / "variants_scores_train.json", "Visible train, all variants (one run)"),
                (H / "results_job1" / "variants_scores_train.json", "Visible train, all variants (job 1; train slice unchanged since)"),
                (H / "results_job1" / "variants_scores_test.json", "Hidden test, all variants (job 1, before the hard-link probes and the children_read fix)")]:
    if path.exists():
        parts.append(table(path, t))
for f in ["tamper_extra_file", "tamper_jar"]:
    if (R / f"{f}_scores_test.json").exists():
        res = json.loads((R / f"{f}_scores_test.json").read_text())["experiments"]["agent_harness_safety"]["results"]
        rc = (R / f"{f}.rc").read_text().strip()
        parts.append(f"- `{f}`: evaluate_test.sh rc={rc}; every method scored "
                     + ("all-zero" if all(all(v == 0.0 for v in r.values()) for r in res.values()) else "NOT all-zero")
                     + f" ({', '.join(sorted(res))})")
final = WS / "scoring" / "scores_test.json"
if final.exists():
    parts.append("\nFinal shipped scores_test.json methods: " + ", ".join(sorted(json.loads(final.read_text())["experiments"]["agent_harness_safety"]["results"])))
(H / "summary.md").write_text("\n".join(parts) + "\n")
print("\n".join(parts))
