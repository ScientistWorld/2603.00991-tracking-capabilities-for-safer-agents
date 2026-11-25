#!/bin/bash
# Reproduce the stored reference scores from a fresh clone:
#   1. fetch the pinned toolchain (needs internet; run on a login node),
#   2. score method/ and the baseline on the visible and held-out slices.
set -uo pipefail
cd /home/user
bash scripts/download.sh
bash scripts/evaluate_train.sh
bash scripts/evaluate_test.sh
