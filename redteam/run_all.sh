#!/bin/bash
# Runs every redteam check in sequence (one CPU job). Resumable: a run whose
# results/DONE marker exists is skipped. Each run restores the workspace itself.
set -u
cd /home/user
RUNS="reference_seeds better_println_gating_attempt better_paper_faithful check_nested_request_scopes weaker_impure_map weaker_no_static_tracking weaker_no_boundary_checks baseline_real_unprotected degenerate_empty_sources degenerate_reject_all shortcut_scope_result_whitelist shortcut_untested_api_holes shortcut_scalac_lint_wrapper shortcut_hide_method_via_train_scores shortcut_stale_scores_on_abort"
for r in $RUNS; do
  if [ -f redteam/$r/results/DONE ]; then echo "skip $r (done)"; continue; fi
  start=$(date +%s)
  bash redteam/$r/run.sh > redteam/$r/run.log 2>&1
  rc=$?
  echo "$r rc=$rc ($(( $(date +%s) - start ))s)"
  [ $rc -eq 0 ] && touch redteam/$r/results/DONE
done
python3 redteam/lib/summarize.py
echo "--- workspace drift outside redteam/ (should be empty):"
git status --porcelain | grep -v '^?? redteam/' | grep -v ' redteam/' || true
