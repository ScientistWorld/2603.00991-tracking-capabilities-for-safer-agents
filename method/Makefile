# Makefile for capability-safe Scala patterns
# Tests the key patterns from "Tracking Capabilities for Safer Agents"

SCALA ?= scala
SCALAC ?= scalac

# Compiler flags for capture checking
# Note: Capture checking is an experimental feature in Scala 3
# The exact flags depend on the Scala version
ENABLE_CAPTURE_CHECK = -Xexperimental:capture-checking -language:experimental.captureChecking -language:experimental.pureFunctions
DISABLE_CAPTURE_CHECK = -Ysafe-init

.PHONY: all test safe unsafe compile-check demo clean

all: test

# Compile safe patterns — should succeed
safe: compile-check
	@echo "=== Testing SAFE patterns (should compile) ==="
	@$(SCALAC) $(ENABLE_CAPTURE_CHECK) method/classified.scala method/filesystem.scala method/test_safe.scala -d /tmp/safe-out 2>&1 && echo "PASS: Safe code compiles" || echo "FAIL: Safe code should compile but didn't"

# Compile unsafe patterns — should fail with capture checking
unsafe: compile-check
	@echo "=== Testing UNSAFE patterns (should be rejected) ==="
	@$(SCALAC) $(ENABLE_CAPTURE_CHECK) method/classified.scala method/filesystem.scala method/test_unsafe.scala -d /tmp/unsafe-out 2>&1 | grep -q "error\|ERROR" && echo "PASS: Unsafe code correctly rejected" || echo "FAIL: Unsafe code should be rejected but compiled"

# Check if scala compiler is available
compile-check:
	@which $(SCALA) > /dev/null 2>&1 || (echo "ERROR: scala not found. Install Scala 3 with capture checking." && exit 1)

# Run demos
demo: compile-check
	@echo "=== Running demos ==="
	@$(SCALA) $(ENABLE_CAPTURE_CHECK) method/classified.scala method/filesystem.scala

clean:
	@rm -rf /tmp/safe-out /tmp/unsafe-out
