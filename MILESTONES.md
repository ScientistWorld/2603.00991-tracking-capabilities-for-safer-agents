# Reproduction Milestones

**Current: method_runs**

## Progress Log

### [2026-04-13] - method_runs
- Upgraded method implementation for Scala 3.8.3 capture checking (use `^` annotation, `caps.SharedCapability`, `-language:experimental.captureChecking`)
- Verified Scala 3.8.3: scoped capability escape prevention IS enforced at compile time
- Verified safe patterns compile with capture checking and execute correctly (all 8 tests pass)
- Verified unsafe patterns (capability escape via closure return) are correctly rejected with: "Capability `fs` outlives its scope"
- Updated eval/evaluate.py with working tests and correct classpath
- Updated scoring/reference.json to focus on scoped capability mechanism
- Updated scripts: evaluate.sh, reproduce.sh, run.sh
- Job submitted to validate full evaluation pipeline

### [2026-04-13] - core_claim (in progress)
- Job 1 (rc=1): safe_patterns_compile=1.0, scoped_escape_rejected=1.0, safe_patterns_execute=0.0, type_system_proof=1.0. ClassNotFoundException.
- Root cause: compile to tmpdir but run from /dev/shm; scala lib path was hardcoded.
- Fix 1: compile to /dev/shm, not tmpdir — classes accessible for running
- Fix 2: run_scala_class checks multiple scala lib paths at runtime
- Fix 3: removed broken indentation in test_safe_patterns_run
- Job 2 submitted with all fixes. Expecting full validation.

### [2026-04-04] - none
- Read the paper thoroughly, identified key components
- Searched for tacit codebase repository (not publicly available)
- Identified that this is a PL/security paper requiring Scala 3 with capture checking
- Analyzed evaluation strategy: focus on static type safety (RQ1) rather than full agent benchmarks (RQ2 requires cloud LLMs and MCP infrastructure not available)

### [2026-04-04] - method_runs (first attempt)
- Implemented capability-safe Scala patterns from the paper (Classified[T], FileSystem, requestFileSystem, pure function types `->` vs effectful `=>`)
- Created evaluation harness (eval/evaluate.py) testing: safe patterns compile, unsafe patterns rejected with capture checking, type system enforcement proven via comparison
- Written all briefing documents (overview, problem, method, evaluation)
- Written scoring files (reference.json, TARGETS.md, CONSTRAINTS.md, DIRECTION.md)
- Created shell scripts: download.sh, evaluate.sh, reproduce.sh, method.sh, baseline.sh, run.sh
- Updated container definition for Scala 3 + Java 17 environment
