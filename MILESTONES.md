# Reproduction Milestones

**Current: method_runs**

## Progress Log

### [2026-05-22 03:08] - method_runs
- Implemented and validated the paper's scoped tracked-capability pattern in Scala 3.
- Safe capability examples compile and run; scoped capability escape attempts are rejected at compile time.
- Kept milestone at `method_runs` because the full `Classified[T]` local-purity exfiltration guarantee is not reproduced with the bundled stable Scala 3.8.3 compiler.

## Stop Justification
- Not stopped. Next job validates the implemented scoped-capability subset in the compute container.
