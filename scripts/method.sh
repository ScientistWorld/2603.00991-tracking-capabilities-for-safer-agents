#!/bin/bash
# Run the paper's proposed method: capability-safe Scala patterns.
#
# This demonstrates the core mechanism from the paper:
# Scala 3 with capture checking statically prevents unsafe behaviors.
#
# The method is implemented as:
# - method/classified.scala: Classified[T] wrapper with local purity
# - method/filesystem.scala: Scoped FileSystem capability
# - method/test_safe.scala: Safe patterns that should compile
# - method/test_unsafe.scala: Documentation of unsafe patterns
#
# The evaluation harness (eval/evaluate.py) validates that:
# 1. Safe patterns compile with capture checking enabled
# 2. Unsafe patterns are rejected by the compiler
# 3. The type system is doing the enforcement

set -e
cd /home/user

# Set up Java environment
if [ -f "/home/user/method/java/bin/java" ]; then
    export JAVA_HOME="/home/user/method/java"
    export PATH="/home/user/method/java/bin:${PATH}"
    export _JAVA_OPTIONS="-Djava.io.tmpdir=/dev/shm -Djava.awt.headless=true"
fi

echo "=== Running Capability-Safe Method ==="

# Make sure Scala is in PATH
if [ -f "method/scala/bin/scala" ]; then
    export PATH="$(pwd)/method/scala/bin:${PATH}"
fi

# Verify Scala is available
if ! command -v scala &> /dev/null && [ ! -f "method/scala/bin/scala" ]; then
    echo "ERROR: Scala not found. Run scripts/download.sh first."
    exit 1
fi

echo "Scala version:"
if [ -f "method/scala/bin/scala" ]; then
    method/scala/bin/scala -version 2>&1 | head -3
else
    scala -version 2>&1 | head -3
fi

# Run the evaluation (which tests the method)
bash scripts/evaluate.sh

echo "=== Method evaluation complete ==="
