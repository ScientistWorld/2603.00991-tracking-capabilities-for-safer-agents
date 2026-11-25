#!/bin/bash
# The baseline (the paper's "unclassified mode": same interface, no protection)
# lives in eval/train/baselines/unprotected and eval/test/baselines/unprotected.
# Both evaluators score it automatically as "unprotected_baseline" next to every
# method on disk, so running the visible evaluation runs the baseline too.
set -uo pipefail
cd /home/user
bash scripts/evaluate_train.sh
