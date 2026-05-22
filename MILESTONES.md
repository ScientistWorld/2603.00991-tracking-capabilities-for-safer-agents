# Reproduction Milestones

**Current: core_claim**

## Progress Log

### [2026-05-22 03:08] - method_runs
- Implemented and validated the paper's scoped tracked-capability pattern in Scala 3.
- Safe capability examples compile and run; scoped capability escape attempts are rejected at compile time.
- Kept milestone at `method_runs` because the full `Classified[T]` local-purity exfiltration guarantee is not reproduced with the bundled stable Scala 3.8.3 compiler.

### [2026-05-22 03:12] - method_runs
- Enabled Scala's experimental pure-function checking alongside capture checking.
- Added an evaluator case proving `Classified.map` rejects a closure that captures a `FileEntry` output capability.
- Local validation passes; keeping milestone at `method_runs` until the compute-container validation job completes.

### [2026-05-22 03:17] - core_claim
- Compute job `92043379-ad1` completed successfully in the CPU test container.
- `scripts/reproduce.sh` ran end to end and wrote `scoring/scores.json`.
- `python3 validate.py --compare` passed.
- Core safety claim is validated: scoped capabilities cannot escape, classified-data transforms cannot capture output authority, safe programs still compile/run, authority tokens cannot be forged, and filesystem root confinement is enforced.

## Stop Justification
- Stopping at `core_claim`. The remaining paper results require AgentDojo, tau2-bench, SWE-bench, MCP server integration, and cloud LLM/API infrastructure that is outside this packaged local type-system reproduction.
