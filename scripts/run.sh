#!/bin/bash
# Job script for capability-safe Scala evaluation.
#
# This runs inside the compute container with:
#   - Your workspace mounted at /home/user (pre-bundled Scala + Java included)
#   - CPU resources available (no GPU needed)
#   - No internet needed (Scala + Java pre-bundled in workspace)
#
# The script:
# 1. Verifies Scala and Java are available
# 2. Runs the evaluation (compile-time capture checking, authority checks, and execution tests)
# 3. Writes scores to scoring/scores.json

set -e
cd /home/user

echo "=== Starting Capability Safety Evaluation ==="
echo "Date: $(date)"
echo "Working directory: $(pwd)"

# Scala and Java are pre-bundled in the workspace
if [ ! -f "method/scala/bin/scala" ] || [ ! -f "method/java/bin/java" ]; then
    echo "Scala or Java not found, downloading..."
    bash scripts/download.sh
else
    echo "Scala and Java already available in workspace"
fi

# Set up Java environment
if [ -f "method/java/bin/java" ]; then
    export JAVA_HOME="/home/user/method/java"
    export PATH="/home/user/method/java/bin:${PATH}"
    export _JAVA_OPTIONS="-Djava.io.tmpdir=/dev/shm -Djava.awt.headless=true"
    echo "Using bundled Java from: ${JAVA_HOME}"
fi

# Verify Java
echo ""
echo "=== Verifying Java ==="
java -version 2>&1 | head -3

# Verify Scala
if [ -f "method/scala/bin/scala" ]; then
    echo ""
    echo "=== Verifying Scala ==="
    method/scala/bin/scala -version 2>&1 | head -3
    method/scala/bin/scalac -version 2>&1 | head -3
fi

# Run the reproduction
echo ""
echo "=== Running Full Reproduction ==="
bash scripts/reproduce.sh

echo ""
echo "=== Validating Scoring Contract ==="
python3 validate.py --compare

echo ""
echo "=== Final Results ==="
if [ -f scoring/scores.json ]; then
    echo "scores.json:"
    cat scoring/scores.json
else
    echo "scores.json not found!"
fi

echo ""
echo "=== Job Complete ==="
echo "Date: $(date)"
