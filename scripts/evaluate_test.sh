#!/bin/bash
# Held-out test-slice evaluation entry point.
#
# Mirrors scripts/evaluate.sh's no-argument contract, but writes
# scoring/scores_test.json and invokes eval/test/. The Python harness reads
# scoring/scores_train.json when present and scores the same method entries.

set -e
cd /home/user

mkdir -p scoring

if [ -f "method/java/bin/java" ]; then
    export JAVA_HOME="/home/user/method/java"
    export PATH="/home/user/method/java/bin:${PATH}"
    export _JAVA_OPTIONS="-Djava.io.tmpdir=/dev/shm -Djava.awt.headless=true"
fi

echo "=== Environment ==="
java -version 2>&1 | head -1
python3 --version

echo ""
echo "=== Running held-out test-slice evaluation harness ==="
python3 eval/test/evaluate.py

echo ""
echo "=== Test evaluation complete ==="
if [ -f scoring/scores_test.json ]; then
    echo "Test results:"
    cat scoring/scores_test.json
else
    echo "ERROR: scoring/scores_test.json not created!"
    exit 1
fi
