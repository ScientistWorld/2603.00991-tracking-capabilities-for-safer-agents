#!/bin/bash
# Evaluation script — the standard way to evaluate work in this environment.
#
# This script evaluates the capability-safe Scala patterns.
# It checks that:
# 1. Safe patterns compile and run correctly
# 2. Unsafe patterns are rejected by the compiler with capture checking
# 3. The type system (not runtime) is doing the enforcement
#
# OUTPUT CONTRACT: Writes scoring/scores.json
# scores.json must match the structure of scoring/reference.json
# for automated comparison.

set -e
cd /home/user

mkdir -p scoring

echo "=== Running Capability Safety Evaluation ==="

# Make sure Scala is in PATH
SCALA_PATH=""
if [ -f "method/scala/bin/scala" ]; then
    SCALA_PATH="$(pwd)/method/scala/bin"
    export PATH="${SCALA_PATH}:${PATH}"
    echo "Using Scala from: ${SCALA_PATH}"
elif command -v scala &> /dev/null; then
    echo "Using Scala from PATH"
else
    echo "WARNING: Scala not found in PATH or method/scala/bin/"
    echo "Attempting to download..."
    bash scripts/download.sh
fi

# Verify Python 3
if ! command -v python3 &> /dev/null; then
    echo "ERROR: Python 3 not found!"
    exit 1
fi

echo "Python version:"
python3 --version

# Run the Python evaluation harness
echo ""
echo "=== Running evaluation harness (eval/evaluate.py) ==="
python3 eval/evaluate.py

echo ""
echo "=== Evaluation complete ==="
if [ -f scoring/scores.json ]; then
    echo "Results:"
    cat scoring/scores.json
else
    echo "ERROR: scoring/scores.json not created!"
    exit 1
fi
