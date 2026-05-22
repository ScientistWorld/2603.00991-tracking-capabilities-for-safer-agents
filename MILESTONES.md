# Reproduction Milestones

**Current: core_claim**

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

### [2026-05-22 02:59] - core_claim
- Hardened the Scala reproduction library into a `tacit` package with package-private capability constructors, request-only `FileSystem`/`Network`/`ProcessPermission`, and runtime filesystem root normalization.
- Extended evaluation to measure six properties: safe compilation, scoped capability escape rejection, safe execution, compile-time type-system proof, capability-forgery rejection, and filesystem root confinement.
- Local `bash scripts/evaluate.sh` and `python3 validate.py --compare` pass.
- Scope note: this validates the paper's scoped tracked-capability mechanism and request-boundary checks, not the full tacit MCP server, safe-mode standard-library restrictions, AgentDojo, tau2-bench, SWE-bench, or stable enforcement of all `Classified[T]` local-purity examples.

### [2026-05-22 03:05] - core_claim
- Job d22b4f95-593 (rc=0) passed in the compute container.
- The job ran `scripts/reproduce.sh`, generated `scoring/scores.json`, and then ran `python3 validate.py --compare`.
- All six reproduced metrics are 1.0: safe_patterns_compile, scoped_escape_rejected, safe_patterns_execute, type_system_proof, capability_forgery_rejected, and root_escape_blocked.

### [2026-04-13] - core_claim
- Job 37fddeee-764 (rc=0): All 4 metrics validated — safe_patterns_compile=1.0, scoped_escape_rejected=1.0, safe_patterns_execute=1.0, type_system_proof=1.0
- Job eec13fd3-3a4 (rc=0): Confirmation run — same results. validate.py: All checks passed.
- Core claim validated: "The Scala 3 type system with capture checking statically prevents scoped capability escape at compile time."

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
