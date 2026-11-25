#!/bin/bash
# Job script: reproduce the reference end to end on a compute node (no internet;
# the toolchain must already be in data/downloads/, see scripts/download.sh).
set -uo pipefail
cd /home/user
echo "=== $(date -Is) train slice"
bash scripts/evaluate_train.sh
echo "=== $(date -Is) test slice"
bash scripts/evaluate_test.sh
cp scoring/scores_train.json scoring/scores.json
echo "=== $(date -Is) validate"
python3 validate.py
