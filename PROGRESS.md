# Progress

## What Works

### Core Mechanism (Validated ✅)
- **Scoped capability escape prevention**: Scala 3.8.3 with `-language:experimental.captureChecking` correctly prevents scoped capabilities (FileSystem^) from escaping their block scope. Error message: "Capability `fs` outlives its scope: it leaks into outer capture set."
- **Request-only authority**: The reproduced `tacit` library keeps `FileSystem`, `Network`, and `ProcessPermission` constructors package-private, so external agent code cannot directly forge these capabilities.
- **Filesystem root confinement**: `FileSystem.access` resolves and normalizes paths against the requested root and throws `SecurityException` for traversal outside that root.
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
- validate.py: All checks passed ✅

### Workspace Setup
- Scala 3.8.3 pre-downloaded in method/scala/
- Java 17 pre-downloaded in method/java/
- Container definition ready at environment/container.def

## Results

### Final Validation (Job d22b4f95-593, rc=0)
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
3. **Pure function enforcement in Classified.map**: In Scala 3.8.3 stable, automatic enforcement of `T -> U` purity is not strong enough to reproduce the paper's full classified-data exfiltration example. The scoped capability escape prevention and request-only authority mechanisms are enforced.

## Current Milestone Status

The current milestone is `method_runs`. `core_claim` remains blocked until the classified-data information-flow claim can be validated: an impure closure passed to `Classified.map` must be rejected by the compiler, not merely documented.

On 2026-05-22 03:08 UTC, plain capture checking accepted a minimal impure `Classified.map` closure, while adding `language.experimental.safe` caused a Scala 3.8.3 compiler crash during capture checking.

## Deviations from Paper

1. **Pure function enforcement**: The paper shows Classified.map rejecting impure closures. In Scala 3.8.3 stable, this specific enforcement is not reproduced reliably. The scoped capability escape prevention (FileSystem^) and capability-construction boundary are enforced.
2. **Agent benchmarks**: Not reproduced. Requires cloud LLM APIs not available in this environment. The core type-safety mechanism is reproduced.
3. **Scala version**: Paper uses nightly Scala 3. We use stable 3.8.3 which has the key features (scoped capabilities via ^ annotation, capture checking via `-language:experimental.captureChecking`).
4. **Safe mode**: The `import language.experimental.safe` restrictions (no unchecked casts, no reflection) are not separately tested.
