#!/bin/bash
# Reproduce the paper's results end-to-end.
#
# This script runs the full reproduction pipeline:
# 1. Download Scala 3 (with capture checking support)
# 2. Run the capability-safe pattern evaluation
# 3. Generate scores
#
# This is the "gold standard" — proof that the environment works.
# A scientist can run this script to validate the reproduction.

set -e
cd /home/user

echo "=========================================="
echo "CAPABILITY-SAFE SCALA REPRODUCTION"
echo "Paper: Tracking Capabilities for Safer Agents"
echo "=========================================="

echo ""
echo "=== Step 1: Downloading dependencies ==="
bash scripts/download.sh

echo ""
echo "=== Step 2: Running evaluation ==="
bash scripts/evaluate.sh

echo ""
echo "=== Step 3: Verification ==="
if [ -f scoring/scores.json ]; then
    echo "scores.json exists:"
    cat scoring/scores.json
    echo ""
    echo "=== Reproduction complete ==="
else
    echo "ERROR: scores.json not generated!"
    exit 1
fi
