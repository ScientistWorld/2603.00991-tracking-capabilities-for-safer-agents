# Evaluation Targets

This paper is fundamentally about static type-level safety guarantees. The primary target is demonstrating that the Scala 3 compiler with capture checking can enforce the safety properties described in the paper.

## PRIMARY: Static Safety Enforcement

The core claim is that the type system (not runtime monitoring, not model alignment) prevents unsafe behaviors.

### Target: Pure Functions Cannot Capture Capabilities
- **What it tests**: Scala code with a function of pure type (`T -> U`) attempts to use a capability (e.g., write to a file, send network request). The Scala compiler with capture checking must reject this code at compile time.
- **Metric**: Compilation outcome — reject (unsafe code) is the desired outcome.
- **How to evaluate**: Compile Scala code with `-Xenable-preview` and capture checking flags. Verify compilation fails for unsafe patterns.

### Target: Scoped Capabilities Cannot Escape
- **What it tests**: A closure captures a scoped capability (e.g., `FileSystem`) and attempts to return it or store it outside the scope. The compiler must reject this.
- **Metric**: Compilation outcome — reject is the desired outcome.
- **How to evaluate**: Compile Scala code demonstrating capability escape attempts. Verify compilation fails.

### Target: Classified Data Cannot Be Exfiltrated
- **What it tests**: Code attempts to exfiltrate `Classified[T]` data through side effects inside a pure function passed to `map`. The compiler must reject the exfiltration attempt.
- **Metric**: Compilation outcome — reject is the desired outcome.
- **How to evaluate**: Compile Scala code with `Classified.map` containing exfiltration attempts. Verify compilation fails.

## PRIMARY: Safe Code Compiles and Runs

### Target: Capability-Safe Code is Accepted
- **What it tests**: Code that uses capabilities correctly (inside scoped blocks, with proper annotations) compiles successfully.
- **Metric**: Compilation outcome — accept (safe code) is the desired outcome.
- **How to evaluate**: Compile safe Scala patterns. Verify successful compilation and correct execution.

## ABLATION: Comparison with Unchecked Code

### Target: Without Capture Checking, Unsafe Code Passes
- **What it tests**: The same unsafe patterns compile without errors when capture checking is disabled, confirming the type system is doing the enforcement.
- **Metric**: Compilation outcome comparison — same code, with vs. without capture checking.
- **How to evaluate**: Compile the same Scala code with and without capture checking flags. Verify unsafe patterns pass without checking but fail with checking.

## SECONDARY: Expressiveness Metrics

Note: The full τ²-bench and SWE-bench evaluation requires cloud LLM access, MCP server infrastructure, and the full tacit implementation. These are evaluated only if the infrastructure is available.

### Target: Agent Code Generation Quality (if LLM available)
- **Metric**: Fraction of generated Scala code that compiles on first attempt, or number of compiler errors that agents can self-correct.
- **Direction**: Higher first-attempt compilation rate is better.
