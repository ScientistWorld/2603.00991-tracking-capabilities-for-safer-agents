#!/bin/bash
# Job script for capability-safe Scala evaluation.
#
# This runs inside the compute container with:
#   - Your workspace mounted at /home/user
#   - CPU resources available (no GPU needed)
#   - Internet access (compute node has internet)
#
# The script:
# 1. Downloads Scala 3 (with capture checking) if not present
# 2. Downloads/installs Java 17 if not present
# 3. Runs the evaluation
# 4. Writes scores to scoring/scores.json

set -e
cd /home/user

echo "=== Starting Capability Safety Evaluation ==="
echo "Date: $(date)"
echo "Working directory: $(pwd)"
echo "Disk space:"
df -h /home/user/ | tail -1

# Download Scala if needed (compute nodes have internet)
if [ ! -f "method/scala/bin/scala" ]; then
    echo "Scala not found locally, downloading..."
    bash scripts/download.sh
else
    echo "Scala already available at method/scala/"
fi

# Check for Java - prefer our bundled JDK, fall back to system
if [ -f "method/java/bin/java" ]; then
    export JAVA_HOME="/home/user/method/java"
    export PATH="/home/user/method/java/bin:${PATH}"
    echo "Using bundled Java from: ${JAVA_HOME}"
else
    echo "Using system Java"
fi

# Set Java temp dir to /dev/shm (available on compute nodes)
# This is needed because /home/user is a GPFS mount with slow metadata
# and limited temp space for JVM operations
export _JAVA_OPTIONS="-Djava.io.tmpdir=/dev/shm -Djava.awt.headless=true -Djdk.io.usePlatformPipe=false"

# Verify Java
echo ""
echo "=== Verifying Java ==="
java -version 2>&1 | head -3

# Check capture checking support
echo ""
echo "=== Checking Capture Checking Support ==="
# Try different flag combinations to find one that works
CAPTURE_FLAGS=""
for flags in "-Xcapture-check" "-Xexperimental:capture-checking" "-Xcapture-check -language:experimental.captureChecking" ""; do
    echo "Testing flags: $flags"
    TMPFILE=$(mktemp)
    echo 'import language.experimental.captureChecking' > "$TMPFILE"
    if method/scala/bin/scalac $flags -d /tmp "$TMPFILE" 2>/dev/null; then
        CAPTURE_FLAGS="$flags"
        echo "  OK - flags work: $flags"
        break
    else
        echo "  FAILED"
    fi
done

if [ -z "$CAPTURE_FLAGS" ]; then
    echo "WARNING: Capture checking flags did not work, trying without flags"
    CAPTURE_FLAGS=""
fi

# Run the reproduction
echo ""
echo "=== Running Full Reproduction ==="
bash scripts/reproduce.sh

echo ""
echo "=== Final Results ==="
if [ -f scoring/scores.json ]; then
    echo "scores.json:"
    cat scoring/scores.json
else
    echo "scores.json not found!"
    echo "eval_results.json:"
    cat eval_results.json 2>/dev/null || echo "eval_results.json not found either"
fi

echo ""
echo "=== Job Complete ==="
echo "Date: $(date)"
