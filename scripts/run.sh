#!/bin/bash
# Job script for the ResearchGym train/test scoring split.
#
# Runs inside the compute container with the workspace mounted at /home/user.
# This job performs inference/scoring only: it evaluates the existing final
# method on the visible train slice and then on the held-out test slice.

set -euo pipefail
cd /home/user

echo "=== Starting capability-safe Scala evaluation ==="
echo "Date: $(date)"
echo "Working directory: $(pwd)"

if [ ! -x "method/scala/bin/scalac" ] || [ ! -x "method/java/bin/java" ]; then
    echo "ERROR: bundled Scala or Java runtime is missing."
    echo "Run scripts/download.sh before submitting; compute nodes have no internet."
    exit 1
fi

export JAVA_HOME="/home/user/method/java"
export PATH="/home/user/method/java/bin:${PATH}"
export _JAVA_OPTIONS="-Djava.io.tmpdir=/dev/shm -Djava.awt.headless=true"

echo ""
echo "=== Toolchain ==="
java -version 2>&1 | head -3
method/scala/bin/scalac -version 2>&1 | head -3

echo ""
echo "=== Evaluating main reproduction score ==="
bash scripts/evaluate.sh

echo ""
echo "=== Evaluating visible train slice ==="
bash scripts/evaluate_train.sh

echo ""
echo "=== Evaluating held-out test slice ==="
bash scripts/evaluate_test.sh

echo ""
echo "=== Split evaluation complete ==="
echo "Train scores: scoring/scores_train.json"
echo "Test scores: scoring/scores_test.json"

echo ""
echo "=== Repository validation ==="
python3 validate.py --compare

echo "Date: $(date)"
