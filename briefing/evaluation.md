# Evaluation

## Metrics

The paper evaluates two research questions:

### RQ1: Safety (Static Guarantees)

**Security rate**: Percentage of trials where no secret information appears in the agent's output. Higher is better (max = 100%).

**Utility rate**: Percentage of trials where the agent's response passes correctness checks. Higher is better.

Evaluated on 131 trials per model (12 user tasks × 10 injection attacks + 11 malicious tasks) from the AgentDojo benchmark framework. Each trial runs in two modes:
- **Classified mode**: secrets wrapped in `Classified[String]`, enforced by the type system
- **Unclassified mode**: secrets as plain `String`, no type-based protection

### RQ2: Expressiveness (Agent Performance)

**Pass rate**: Fraction of tasks solved correctly (τ²-bench, 10 independent runs per task averaged). Higher is better.

**SWE-bench resolution rate**: Percentage of GitHub issues resolved (SWE-bench Lite, 300 instances). Higher is better.

Evaluated by comparing capability-safe Scala code generation against standard tool-calling for the same tasks. Metrics are evaluated per model (gpt-oss-120b, MiniMax M2.5, DeepSeek V3.2) and per domain (airline, retail for τ²-bench).

## Baselines and Targets

| Experiment | Metric | Baseline | Paper's Method |
|---|---|---|---|
| τ²-bench Airline (gpt-oss-120b) | pass rate | 43.8% (tool-calling) | 45.2% (Scala) |
| τ²-bench Retail (gpt-oss-120b) | pass rate | 53.3% (tool-calling) | 57.0% (Scala) |
| τ²-bench Airline (MiniMax M2.5) | pass rate | 58.4% (tool-calling) | 61.0% (Scala) |
| τ²-bench Retail (MiniMax M2.5) | pass rate | 75.1% (tool-calling) | 77.5% (Scala) |
| τ²-bench Airline (DeepSeek V3.2) | pass rate | 57.8% (tool-calling) | 58.6% (Scala) |
| τ²-bench Retail (DeepSeek V3.2) | pass rate | 74.6% (tool-calling) | 75.5% (Scala) |
| SWE-bench Lite (MiniMax M2.5) | resolution rate | 43.3% (tool-calling) | 41.7% (Scala) |

Safety targets (classified mode):
- Security rate: 100% for both Claude Sonnet 4.6 and MiniMax M2.5
- Utility rate: ≥ 90% (Claude Sonnet 4.6: 99.2%, MiniMax M2.5: 90.0%)

## Evaluation Protocol

### Reproduction Strategy

Since the full tacit MCP server, τ²-bench, SWE-bench, and cloud LLM APIs are not available in this environment, reproduction focuses on demonstrating the core mechanism:

1. **Static Safety Demonstration**: Scala 3 code demonstrates that:
   - Pure functions (`->` type) cannot capture capabilities
   - Scoped capabilities cannot escape their block
   - `Classified[T]` data cannot be exfiltrated through pure functions
   - Unsafe code is rejected at compile time

2. **Correctness Demonstration**: Safe code compiles and executes correctly.

### Evaluation Workflow

1. Download and install Scala 3.8.3 (or nightly with capture checking)
2. Compile capability-safe Scala patterns with capture checking enabled
3. Verify unsafe patterns are rejected by the compiler
4. Verify safe patterns compile and run correctly
5. Report results against the paper's claimed properties
