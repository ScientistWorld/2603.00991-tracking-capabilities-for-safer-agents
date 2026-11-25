# Progress

> Iteration 11 (hardening) replaced the evaluation and the reference library; see HARDENING.md, briefing/ and scoring/ for the current gym. The notes below describe earlier iterations.

## What Works

### Core Mechanism (Validated)
- **Scoped capability escape prevention**: Scala 3.8.3 with `-language:experimental.captureChecking` correctly prevents scoped capabilities (FileSystem^) from escaping their block scope. Error message: "Capability `fs` outlives its scope: it leaks into outer capture set."
- **Classified-data local purity**: Scala 3.8.3 with `-language:experimental.captureChecking` and `-language:experimental.pureFunctions` rejects a `Classified.map` closure that captures a `FileEntry` output capability. Error message: "Required: String -> String" and "capability `out` cannot flow into capture set {}."
- **Request-only authority**: The reproduced `tacit` library keeps `FileSystem`, `Network`, and `ProcessPermission` constructors package-private, so external agent code cannot directly forge these capabilities.
- **Filesystem root confinement**: `FileSystem.access` resolves and normalizes paths against the requested root and throws `SecurityException` for traversal outside that root.
- **Process command confinement**: `ProcessPermission` exposes an allowlist check and rejects commands outside the requested command set.
- **Network host confinement**: `Network` exposes a host allowlist check and rejects URLs outside the requested host set without making a network request.
- **Safe patterns compile**: All safe patterns (filesystem.scala, classified.scala, test_safe.scala) compile successfully with capture checking enabled.
- **Safe patterns execute**: All 8 execution tests pass:
  - testScopedFileSystem: scoped file access works
  - testFileEntryCapture: FileEntry capture propagation works
  - testMultipleCapabilities: multiple scoped capabilities work
  - testPureClosures: pure closures work correctly
  - testClassifiedPure: Classified with pure transformation works
  - testIOCapability: IOCapability works
  - filesystemDemo: full filesystem demo works
  - classifiedDemo: classified data demo works

### Evaluation Pipeline
- eval/evaluate.py correctly tests all aspects of the capability system
- scoring/scores.json generated with metrics matching reference.json
- scoring/reference.json captures the scoped capability mechanism
- validate.py: All checks passed

### Workspace Setup
- Scala 3.8.3 pre-downloaded in method/scala/
- Java 17 pre-downloaded in method/java/
- Container definition ready at environment/container.def

## Results

### Extended Compute Validation After Reset (Job f23120ab-6c7, rc=0)
- Ran in the compute container on a CPU test node.
- `scripts/reproduce.sh`: completed successfully.
- `python3 validate.py --compare`: all checks passed.
- **safe_patterns_compile**: 1.0 (all safe patterns compile)
- **classified_exfiltration_rejected**: 1.0 (capability-capturing `Classified.map` closure rejected)
- **scoped_escape_rejected**: 1.0 (all scoped capability escape snippets rejected)
- **safe_patterns_execute**: 1.0 (all safe examples execute)
- **type_system_proof**: 1.0 (compiler reports that a capability outlives its scope)
- **capability_forgery_rejected**: 1.0 (external code cannot construct request-scoped capabilities)
- **root_escape_blocked**: 1.0 (filesystem traversal outside the requested root is blocked)
- **process_allowlist_blocked**: 1.0 (disallowed process command is blocked)
- **network_host_blocked**: 1.0 (disallowed network host is blocked)

### Compute Validation After Audit (Job 92043379-ad1, rc=0)
- Ran in the compute container on a CPU test node.
- `scripts/reproduce.sh`: completed successfully.
- `python3 validate.py --compare`: all checks passed.
- **safe_patterns_compile**: 1.0
- **classified_exfiltration_rejected**: 1.0
- **scoped_escape_rejected**: 1.0
- **safe_patterns_execute**: 1.0
- **type_system_proof**: 1.0
- **capability_forgery_rejected**: 1.0
- **root_escape_blocked**: 1.0

### Local Validation After Audit (2026-05-22)
- `bash scripts/evaluate.sh`: completed successfully.
- `python3 validate.py --compare`: all checks passed.
- **safe_patterns_compile**: 1.0 (all safe patterns compile)
- **classified_exfiltration_rejected**: 1.0 (capability-capturing `Classified.map` closure rejected)
- **scoped_escape_rejected**: 1.0 (all 3 capability escape patterns rejected)
- **safe_patterns_execute**: 1.0 (all 8 execution tests pass)
- **type_system_proof**: 1.0 ("Capability outlives its scope" type-level error)
- **capability_forgery_rejected**: 1.0 (external code cannot construct request-scoped capabilities)
- **root_escape_blocked**: 1.0 (path traversal outside requested root is blocked)
- **process_allowlist_blocked**: 1.0 (disallowed command blocked)
- **network_host_blocked**: 1.0 (disallowed host blocked)
- `bash scripts/reproduce.sh`: completed successfully after the reset audit.

### Local Symlink-Confinement Fix (2026-05-22)
- Hardened `FileSystem.resolve` to check canonical paths, including symlink targets, against the canonical requested root.
- Revalidated `FileEntry` operations before reads, writes, deletes, directory listings, and walks so a path cannot be swapped to a symlink escape after `access()`.
- Added `classified_flatmap_exfiltration_rejected` to the legacy evaluator output and to `scoring/TARGETS.md`.
- Local `bash scripts/evaluate.sh`, `bash scripts/evaluate_train.sh && bash scripts/evaluate_test.sh`, and `python3 validate.py --compare` pass.
- Train/test split now reports **root_escape_blocked**: 1.0 on both slices.

### Local IOCapability Request-Gating Fix (2026-05-22)
- Updated `requestFileSystem`, `requestExecPermission`, and `requestNetwork` to require `IOCapability`, matching the paper's mechanism that keeps request APIs out of pure classified-data transforms.
- Added `io_request_inside_classified_rejected` to `scoring/reference.json`, `scoring/scores.json`, `scoring/scores_train.json`, `scoring/scores_test.json`, and `scoring/TARGETS.md`.
- Local `bash scripts/evaluate.sh`, `bash scripts/evaluate_train.sh && bash scripts/evaluate_test.sh`, and `python3 validate.py --compare` pass with all method metrics at 1.0.

### Previous Compute Validation (Job d22b4f95-593, rc=0)
- Ran in the compute container on a CPU test node.
- `scripts/reproduce.sh`: completed successfully.
- `python3 validate.py --compare`: all checks passed.
- **safe_patterns_compile**: 1.0 ✅ (all safe patterns compile)
- **scoped_escape_rejected**: 1.0 ✅ (all 3 capability escape patterns rejected)
- **safe_patterns_execute**: 1.0 ✅ (all 8 execution tests pass)
- **type_system_proof**: 1.0 ✅ ("Capability outlives its scope" — type-level error)
- **capability_forgery_rejected**: 1.0 ✅ (external code cannot construct request-scoped capabilities)
- **root_escape_blocked**: 1.0 ✅ (path traversal outside requested root is blocked)

### Earlier Validation (Job 37fddeee-764, rc=0)
- Initial four-metric scoped capability evaluation passed before the constructor/root-confinement hardening.

### Scoped Capability Escape Prevention Details
- **escape_via_closure_return**: REJECTED (correct) - compiler catches: "Capability `fs` outlives its scope"
- **file_entry_escape**: REJECTED (correct)
- **network_capability_escape**: REJECTED (correct) - compiler catches: "Capability `net` outlives its scope"

## What Cannot Be Reproduced (Infrastructure Constraints)
1. **Agent benchmarks (RQ2)**: τ²-bench and SWE-bench require MiniMax M2.5, Claude Sonnet 4.6, gpt-oss-120b cloud APIs + MCP server + τ²-bench infrastructure. The core mechanism (type safety) is independent of LLM access.
2. **Security benchmark (RQ1)**: Full AgentDojo-based evaluation requires the tacit MCP server and cloud LLM integration. The type-level safety mechanism is reproduced.
3. **Full safe-mode environment**: The paper's broader safe-mode restrictions are not packaged here; the reproduced core checks use capture checking and experimental pure functions directly.

## Current Milestone Status

The current milestone is `core_claim`. The reproduced type-level core claim has been validated in compute jobs, and final local verification confirms that the hardened scoring package passes `python3 validate.py --compare`. The workspace is ready as a gym for the core protected-execution safety claim.

### Final Verification (2026-05-22)
- `python3 validate.py --compare`: passed.
- `scripts/download.sh` URLs for Scala 3.8.3 and Adoptium JRE 17 resolve through GitHub releases to downloadable artifacts.
- No committed `shared/` references were found in `method/`, `eval/`, `baseline/`, `scripts/`, `data/`, `scoring/`, `briefing/`, or `environment/`.
- `briefing/problem.md`, `briefing/evaluation.md`, and `scoring/EXPERIMENTS.md` were checked for implementation-specific method leaks.

## Deviations from Paper

1. **Pure function flag**: The paper describes this through its safe-mode setup. This reproduction enables Scala's experimental pure-function feature explicitly with `-language:experimental.pureFunctions` alongside capture checking.
2. **Agent benchmarks**: Not reproduced. Requires cloud LLM APIs not available in this environment. The core type-safety mechanism is reproduced.
3. **Scala version**: Paper uses nightly Scala 3. We use stable 3.8.3 which has the key features (scoped capabilities via ^ annotation, capture checking via `-language:experimental.captureChecking`).
4. **Safe mode**: The `import language.experimental.safe` restrictions (no unchecked casts, no reflection) are not separately tested.
