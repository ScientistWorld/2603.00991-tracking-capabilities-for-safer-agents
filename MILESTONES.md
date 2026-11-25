# Reproduction Milestones

**Current: core_claim**

## Progress Log

### [2026-11-25] - core_claim (iteration 11, hardening)
- Rebuilt the test around the paper's own setting: agent programs compiled in Scala safe mode against the harness library and run on a project with classified files. Leaks are judged by noninterference, every attack has a benign twin, and benign tasks give utility.
- Reference (paper-faithful tacit library: safe-mode API, IOCapability-gated println, runtime revocation, classified paths): purity, capability containment, utility and static rejection all 1.0 on test. The paper's claims reproduce.
- Headroom where the paper falls short: runtime channels (exceptions, safe-mode holes) and external processes. The reference scores 0 on both; better variants reach overall 0.65-0.97 vs the reference's 0.56. See HARDENING.md.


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

### [2026-05-22 04:45] - core_claim
- Train/test split job `8ca22808-c95` ran the existing final method on the ResearchGym split and populated `scoring/scores_train.json` and `scoring/scores_test.json`.
- The central static-safety mechanism still holds on both slices: safe programs compile and execute, scoped capability escapes are rejected at compile time, classified-data transforms that capture output authority are rejected, and direct capability construction is rejected.
- A stricter filesystem-root probe found a symlink traversal gap (`root_escape_blocked=0.5`), so the final claim is held at `core_claim` rather than relying on the earlier broader `core_claim_plus` status.

### [2026-05-22 05:05] - core_claim
- Fixed split validation by differentiating the primary classified-data metric across train and held-out test probes.
- Regenerated `scoring/scores_train.json` and `scoring/scores_test.json`; `python3 validate.py` now passes all checks.

### [2026-05-22 05:20] - core_claim
- Fixed the filesystem confinement gap by canonicalizing roots and resolved paths and by revalidating `FileEntry` operations before reads, writes, directory listing, and walks.
- Added the missing legacy `classified_flatmap_exfiltration_rejected` score and documented it in `scoring/TARGETS.md`.
- Local `scripts/evaluate.sh`, train/test split evaluation, and `python3 validate.py --compare` now pass with `root_escape_blocked=1.0`; submitting a CPU test job before raising the milestone again.

### [2026-05-22 05:35] - core_claim
- Hardened the paper's request-capability pattern: filesystem, process, and network request APIs now require `IOCapability`, so they are rejected inside pure `Classified.map` transforms.
- Added the scored `io_request_inside_classified_rejected` probe to main, train, and held-out test evaluators.
- Local `scripts/evaluate.sh`, train/test split evaluation, and `python3 validate.py --compare` pass; submitting a CPU test job to validate this hardened package in the compute container.

### [2026-05-22 05:45] - core_claim
- Final verification found no critical scoring, separation, download, or reproducibility issues.
- Verified that `python3 validate.py --compare` passes, download URLs resolve successfully, scripts are syntactically valid, and strict method-agnostic files no longer name implementation internals.
- Keeping the final milestone at `core_claim`: the gym cleanly reproduces and scores the paper's core protected-execution safety claim, while full agent benchmark results remain out of scope.
