# Reproduction Milestones

**Current: core_claim_plus**

## Progress Log

### [2026-05-22 03:17] - core_claim
- Compute job `92043379-ad1` completed successfully with `scripts/reproduce.sh` and `python3 validate.py --compare`.
- Validated the reproduced core mechanism: safe programs compile and run, scoped capability escapes are rejected, `Classified.map` rejects capability-capturing exfiltration attempts, request-scoped capabilities cannot be forged, and filesystem root confinement is enforced.

### [2026-05-22 03:35] - core_claim
- Extended the resource-boundary checks to process-command and network-host capabilities.
- Preparing a CPU test submission to validate the extended evaluator in the compute container before claiming `core_claim_plus`.

### [2026-05-22 04:05] - core_claim
- Audited the reset workspace from `method_runs`; the implementation is the paper's actual Scala tracked-capability mechanism, not a surrogate.
- Fresh local `scripts/evaluate.sh`, `scripts/reproduce.sh`, and `python3 validate.py --compare` runs passed.
- Submitting a CPU test job to validate the extended process/network boundary metrics in the compute container.

### [2026-05-22 04:28] - core_claim_plus
- Compute job `f23120ab-6c7` completed successfully with `scripts/reproduce.sh` and `python3 validate.py --compare`.
- Validated the extended capability-boundary evaluator in the compute container: scoped capability escapes, classified-data exfiltration through capability-capturing closures, safe executions, private constructors, filesystem root confinement, process-command allowlists, and network-host allowlists all passed.
