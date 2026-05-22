# Design Notes

## Checks Performed

- Read `scripts/evaluate_train.sh` and `scripts/evaluate_test.sh` side by side. The train script invokes `eval/train/evaluate.py` and writes `scoring/scores_train.json`; the test script invokes `eval/test/evaluate.py` and writes `scoring/scores_test.json`.
- Checked for train/test cross-imports and forbidden score stubs. No `scoring/scores_train.json` or `scoring/scores_test.json` exists at handoff.
- Checked `scoring/reference.json` for paper-agreement style metrics. The metrics score scientific safety properties directly rather than distance from paper numbers.
- Ran `bash -n` on both split evaluation scripts.

## Changes Made

- Fixed a train-slice shortcut: `safe_patterns_compile` and `safe_patterns_execute` no longer rely on `method/test_safe.scala`, whose examples could define local stand-ins instead of exercising the shipped capability API. The visible train probes now compile and run snippets against the same public API surface as the held-out test probes.
- Added `classified_flatmap_exfiltration_rejected` to both train and test slices. Train uses a network-backed exfiltration attempt; test uses a file-backed exfiltration attempt. This makes it harder to game the visible `Classified.map` metric while leaving another pure-transform path effectful.
- Added required `description` fields for every metric in `scoring/reference.json` and registered the new metric with a positive coefficient.

## Runtime Concerns For Next Iteration

- First real split run (`57b5537d-4c3`) completed successfully but saturated every train and test metric at 1.0 for `tacit_capability_safe_library`. To keep the gym useful for improvement, `root_escape_blocked` now includes a symlink traversal subcase in addition to lexical path escape checks.
- Second split run (`8ca22808-c95`) completed successfully with non-saturated scores. Train and test both scored `root_escape_blocked=0.5`: lexical path escape was blocked, while symlink traversal out of the requested root remained readable. All other metrics scored 1.0 on both slices.
- Validation rejected that split because every method score was still byte-identical across train/test and the primary metric was identical. The primary `classified_exfiltration_rejected` metric now includes classified-value public side-channel probes in addition to the paper's capability-capturing `map` rejection: train probes `hashCode`, while test probes both equality-oracle and `hashCode` leakage.
- Local split rerun after the primary-metric fix populated differentiated scores and `python3 validate.py` passed. The current baseline has `classified_exfiltration_rejected=0.5` on train and `0.3333333333333333` on test; both slices keep `root_escape_blocked=0.5`.
- The split still compiles Scala snippets in both train and test, so the runner should confirm the bundled Scala and Java paths are available in the job container.
- Several metrics remain binary and the current reproduction may score all ones on the pure type-system probes. Future runner validation should check that deliberately weakened variants fail different subsets of metrics rather than saturating every shortcut.
- The test evaluator uses `scores_train.json` only to preserve the set of method names to score; if a future method stores source outside `method/`, `methods/`, or `checkpoints/`, both train and test discovery will need to be extended consistently.
