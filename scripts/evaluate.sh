#!/bin/bash
# Evaluation script — the standard way to evaluate work in this environment.
#
# This script evaluates the capability-safe Scala patterns.
# It checks that:
# 1. Safe patterns compile with capture checking enabled
# 2. Unsafe patterns are rejected by the compiler (capability escape prevention)
# 3. Safe patterns execute correctly
# 4. The type system (not runtime) does the enforcement
#
# OUTPUT CONTRACT: Writes scoring/scores.json

set -e
cd /home/user

mkdir -p scoring

# Set up Java environment
if [ -f "method/java/bin/java" ]; then
    export JAVA_HOME="/home/user/method/java"
    export PATH="/home/user/method/java/bin:${PATH}"
    export _JAVA_OPTIONS="-Djava.io.tmpdir=/dev/shm -Djava.awt.headless=true"
fi

echo "=== Environment ==="
java -version 2>&1 | head -1
python3 --version

# Run the Python evaluation harness
echo ""
echo "=== Running evaluation harness ==="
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
