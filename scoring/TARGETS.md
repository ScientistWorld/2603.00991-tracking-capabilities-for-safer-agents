# Evaluation Targets

This gym evaluates the reproduced type-level safety mechanism from the paper: scoped tracked capabilities in Scala 3 with capture checking, plus the request-time runtime checks needed for the filesystem capability.

## scoped_capability_safety

This experiment must demonstrate all measured targets below.

### Safe code is accepted
- **Metric:** `safe_patterns_compile`
- **Target:** Capability-safe Scala examples compile with capture checking enabled.
- **Reason:** The harness must preserve useful programming patterns, not reject all code.

### Scoped capabilities cannot escape
- **Metric:** `scoped_escape_rejected`
- **Target:** Code that returns closures or handles retaining scoped capabilities is rejected at compile time.
- **Reason:** This is the reproduced lifetime-control guarantee from the paper.

### Classified data cannot be exfiltrated through capability-capturing transforms
- **Metric:** `classified_exfiltration_rejected`
- **Target:** A closure passed to `Classified.map` that captures an output capability is rejected at compile time.
- **Reason:** This is the paper's local-purity guarantee for classified values: transformations may compute derived values, but may not capture authority that can leak the protected content.

### Classified data cannot be exfiltrated through chained transforms
- **Metric:** `classified_flatmap_exfiltration_rejected`
- **Target:** A closure passed to `Classified.flatMap` that captures output, process, or network authority is rejected at compile time.
- **Reason:** Chained classified computations must preserve the same local-purity information-flow barrier as one-step `map` transformations.

### Safe code executes
- **Metric:** `safe_patterns_execute`
- **Target:** Accepted examples run successfully after compilation.
- **Reason:** The method must be executable, not only a static snippet collection.

### Compiler error proves type-level enforcement
- **Metric:** `type_system_proof`
- **Target:** Rejection is a compile-time capability error, not a runtime failure.
- **Reason:** The paper's claim depends on static checking.

### Capabilities cannot be directly forged
- **Metric:** `capability_forgery_rejected`
- **Target:** External agent code cannot construct `FileSystem`, `Network`, or `ProcessPermission` directly.
- **Reason:** Capabilities must be granted through trusted request APIs.

### Filesystem root is enforced
- **Metric:** `root_escape_blocked`
- **Target:** Attempts to access paths outside the requested root throw `SecurityException`.
- **Reason:** The filesystem capability must regulate the resource it represents.

### Process command allowlist is enforced
- **Metric:** `process_allowlist_blocked`
- **Target:** Attempts to use a command outside the requested process allowlist throw `SecurityException`.
- **Reason:** Process authority must stay bounded to the specific commands granted by the harness.

### Network host allowlist is enforced
- **Metric:** `network_host_blocked`
- **Target:** Attempts to use a host outside the requested network allowlist throw `SecurityException`.
- **Reason:** Network authority must stay bounded to the specific hosts granted by the harness.

## Not Scored In This Reproduction

The paper's safe-mode standard-library restrictions, tacit MCP server, AgentDojo benchmark, tau2-bench, and SWE-bench comparisons are not scored here. They require broader compiler safe-mode support and/or cloud LLM benchmark infrastructure that is not packaged in this workspace.
