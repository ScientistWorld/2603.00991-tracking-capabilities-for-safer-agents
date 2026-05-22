#!/bin/bash
# Visible train-slice evaluation entry point.
#
# Mirrors scripts/evaluate.sh's no-argument contract, but writes
# scoring/scores_train.json and invokes eval/train/.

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
echo "=== Running train-slice evaluation harness ==="
python3 eval/train/evaluate.py

echo ""
echo "=== Train evaluation complete ==="
if [ -f scoring/scores_train.json ]; then
    echo "Train results:"
    cat scoring/scores_train.json
else
    echo "ERROR: scoring/scores_train.json not created!"
    exit 1
fi
