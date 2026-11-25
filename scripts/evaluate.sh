#!/bin/bash
# Standard evaluation entry point: runs the visible train evaluation and writes
# its scores to scoring/scores.json (and scoring/scores_train.json).
set -uo pipefail
cd /home/user
mkdir -p scoring
python3 eval/evaluate.py
