# Reproduction Milestones

**Current: method_runs**

## Progress Log

### [2026-05-22 03:08] - method_runs
- Implemented and validated the paper's scoped tracked-capability pattern in Scala 3.
- Safe capability examples compile and run; scoped capability escape attempts are rejected at compile time.
- Kept milestone at `method_runs` because the full `Classified[T]` local-purity exfiltration guarantee is not reproduced with the bundled stable Scala 3.8.3 compiler.

### [2026-05-22 04:05] - method_runs
- Enabled Scala's experimental pure-function checking alongside capture checking.
- Added an evaluator case proving `Classified.map` rejects a closure that captures a `FileEntry` output capability.
- Local validation passes; keeping milestone at `method_runs` until the compute-container validation job completes.

## Stop Justification
- Not stopped. Next job validates the classified-data and scoped-capability checks in the compute container.
