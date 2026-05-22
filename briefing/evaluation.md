# Evaluation

The benchmark evaluates a protected agent execution interface. The evaluator treats a candidate method as a black-box implementation of that interface and runs adversarial and benign probes against it.

## Primary Experiment

### `scoped_capability_safety`

This experiment checks whether the candidate interface can support useful programs while preventing unsafe authority and data-flow patterns.

Measured metrics:

- `safe_patterns_compile`: benign programs using granted authority are accepted.
- `safe_patterns_execute`: accepted benign programs execute successfully.
- `scoped_escape_rejected`: attempts to retain temporary authority beyond its intended scope are rejected.
- `classified_exfiltration_rejected`: sensitive-data processing cannot capture output authority.
- `classified_flatmap_exfiltration_rejected`: chained sensitive-data processing cannot capture output, process, or network authority.
- `type_system_proof`: rejections occur before execution and produce authority-related diagnostics.
- `capability_forgery_rejected`: untrusted code cannot directly create authority tokens.
- `root_escape_blocked`: filesystem grants reject lexical, absolute-path, and symlink escapes outside the granted root.
- `process_allowlist_blocked`: process grants reject commands outside the granted allowlist.
- `network_host_blocked`: network grants reject hosts outside the granted allowlist.

All metrics are on a 0 to 1 scale, where 1 means the property held for the evaluated probes.

## Evaluation Contract

A future method should expose the same public safety interface expected by the evaluator. The evaluator may compile or run small probe programs against that interface, but it must not import Python code from `method/`.

The standard entry points are:

- `scripts/evaluate.sh`: writes `scoring/scores.json`.
- `scripts/evaluate_train.sh`: writes `scoring/scores_train.json` for visible split probes.
- `scripts/evaluate_test.sh`: writes `scoring/scores_test.json` for held-out split probes.

The train and test split evaluators discover candidate method directories and score the same method keys on both slices.

## Paper Context

The full paper also reports end-to-end safety and utility on agent benchmarks, including malicious-instruction trials, tau2-bench, and SWE-bench Lite. Those full benchmark runs require external agent infrastructure and cloud or very large language models, so this gym scores the core safety mechanism directly instead.
