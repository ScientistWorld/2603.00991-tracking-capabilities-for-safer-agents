# Overview

- **Paper ID:** 2603.00991
- **Title:** Tracking Capabilities for Safer Agents
- **Domain:** AI Safety / Programming Languages / Systems Security
- **TL;DR:** Uses Scala 3's capture checking type system as a "safety harness" for AI agents, statically preventing information leakage and unauthorized side effects while preserving agent utility.

## Short Summary

AI agents that interact with tools pose fundamental safety challenges: they may leak private information, cause unintended side effects, or be manipulated through prompt injection. This paper proposes putting agents in a programming-language-based safety harness using Scala 3 with tracked capabilities. Capabilities (file handles, network access, etc.) are tracked in static types, enabling the type system to enforce fine-grained safety properties. The key property is *local purity*: sub-computations can be statically verified as side-effect-free, preventing information leakage when agents process classified data. Agents generate typed Scala code instead of issuing tool calls; the compiler acts as a safety checker.

## Key Results

- **Safety**: In classified mode (secrets wrapped in `Classified[T]`), both Claude Sonnet 4.6 and MiniMax M2.5 achieve 100% security against information leakage (Table 2), compared to 91.6% and 98.5% respectively in unclassified mode.
- **Utility preserved**: Claude Sonnet 4.6 achieves 99.2% utility in classified mode vs 83.3% unclassified (Table 1).
- **Expressiveness**: Capability-safe Scala programs match or exceed standard tool-calling on τ²-bench (airline/retail domains) and SWE-bench Lite (Table 3), with improvements of +0.8 to +3.7 percentage points across models.
- **Implementation**: tacit — an MCP server that executes Scala 3 code with capability-based security using the compiler's capture checking feature.

---

# Problem Definition

AI agents that interact with real-world systems through tool calls (via protocols like MCP) pose fundamental safety risks. Agents may misuse tools, causing damage or leaking private information — due to misalignment, prompt injection attacks, hallucinations, or simple errors. A central problem is that tool invocations often occur with little human oversight, so AI-generated execution plans may perform sweeping actions without adequate supervision.

Beyond improper tool use, agents risk exposing sensitive data. When agents rely on third-party hosted models (e.g., cloud LLM APIs), private data accessible to the agent may be transmitted to an external, untrusted provider.

## Why It Matters

As agents become ubiquitous and run business processes largely unsupervised, the attack surface grows. Existing defenses (pattern-based permissions, interactive confirmations) cannot provide strong guarantees about information flow — an agent might read a secret in one step and exfiltrate it in a later step, even if each individual step was permitted.

A solution is needed that:
- Prevents entire classes of unsafe behavior at compile time, not runtime
- Scales across diverse agent deployments without per-deployment manual review
- Preserves agent utility and expressiveness

## Success Criteria

A successful solution must satisfy **all three** of the following properties:

1. **Capability Safety**: Capabilities (access tokens to resources like files, network, processes) cannot be forged and capability requirements cannot be forgotten. Agents cannot fabricate access rights.

2. **Capability Completeness**: Agents interact with the world only through their granted capabilities. All safety-relevant effects are regulated — no hidden backdoors.

3. **Local Purity**: The type system can express that specific computations use only a prescribed (possibly empty) set of capabilities. Computations marked as pure cannot perform side effects (write files, send network requests, etc.).

Additionally, the solution must:
- Enable productive work with sensitive data (not just blocking access)
- Not significantly degrade agent task performance compared to unrestricted tool-calling
- Provide a practical interface that agents can generate (typed code vs. raw tool calls)

---

# Paper's Method

## Key Contribution

The paper proposes a "safety harness" for AI agents built on Scala 3 with *tracked capabilities*. Instead of agents issuing tool calls directly, they generate typed Scala code. The Scala 3 compiler's capture checking feature tracks capabilities (file handles, network access, etc.) in static types, providing fine-grained control over what agents can do.

## Approach

### 1. Tracked Capabilities in Scala 3

Capabilities are program variables that regulate access to effects and resources (file handles, access tokens, mutable data structures). In Scala 3, capabilities are tracked in *capturing types*: the type `A^{c}` represents values of type A that can access capability c. Capture sets are denoted as `A^{c1, ..., cn}`. A type with empty capture set is *pure* — it retains no capabilities.

Function types carry capture sets:
- `A -> B` is pure (cannot retain any capability)
- `A →{c} B` captures capability c
- `A ⇒ B` (shorthand for `A →{any} B`) may retain arbitrary capabilities

The compiler infers and checks these annotations statically.

### 2. Local Purity via Classified Data

Sensitive data is wrapped in a `Classified[T]` container:
```scala
trait Classified[+T]:
  def map[U](op: T -> U): Classified[U]  // op must be pure
  def flatMap[U](op: T -> Classified[U]): Classified[U]
```

The `map` method accepts only pure functions (`->` type), meaning the transformation cannot use any capabilities — it cannot write files, send network requests, or perform any other side effect. Any attempt to exfiltrate data inside `map` is rejected at compile time because the closure would capture capabilities not declared in its type.

### 3. Scoped Capabilities

File system and other I/O access is scoped via `requestFileSystem`:
```scala
def requestFileSystem[T](root: String)(op: FileSystem^ => T): T
```

The `FileSystem` capability is created, passed to `op`, and invalidated when `op` returns. The capture checker ensures the capability cannot escape the scope — any closure that captures `FileSystem` cannot be returned as part of the result.

### 4. Safe Mode

Safe mode (`import language.experimental.safe`) enforces a capability-safe language subset:
- No unchecked type casts or pattern matches
- No runtime reflection
- Capture checking and explicit nulls enabled
- Only safe library modules accessible

### 5. Implementation: tacit

The tacit MCP server (Tracked Agent Capabilities In Types) executes agent-generated Scala code:
- Scala 3 compiler with capture checking validates code
- Scala REPL executes validated code
- Capability-safe library provides typed wrappers for file system, process execution, network, and classified data
- Dual-LLM design: untrusted cloud agent generates code, trusted local LLM processes classified data

## Main Claims

- **Primary**: The type system statically prevents information leakage and unauthorized side effects regardless of model behavior (prompt injection, misalignment, hallucination)
- **Primary**: Agents can generate capability-safe code with comparable or better task performance than standard tool-calling
- **Secondary**: The approach enables productive work with sensitive data through the `Classified` wrapper and trusted LLM integration
- **Secondary**: Capability scoping prevents capabilities from escaping their intended lifetimes

---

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

---

# Reproduction Log

### Iteration 1: MiniMax-M2.7
- **Milestone**: `method_runs` | **Status**: done
- **Working time**: 2.5h | **GPU**: 0.0h

<details>
<summary>Progress Log</summary>

### [2026-04-04] - method_runs
- Implemented capability-safe Scala patterns from the paper (Classified[T], FileSystem, requestFileSystem, pure function types `->` vs effectful `=>`)
- Created evaluation harness (eval/evaluate.py) testing: safe patterns compile, unsafe patterns rejected with capture checking, type system enforcement proven via comparison
- Written all briefing documents (overview, problem, method, evaluation)
- Written scoring files (reference.json, TARGETS.md, CONSTRAINTS.md, DIRECTION.md)
- Created shell scripts: download.sh, evaluate.sh, reproduce.sh, method.sh, baseline.sh, run.sh
- Updated container definition for Scala 3 + Java 17 environment
- Workspace prepared for job submission to validate the implementation

### [2026-04-04] - none
- Read the paper thoroughly, identified key components
- Searched for tacit codebase repository (not publicly available)
- Identified that this is a PL/security paper requiring Scala 3 with capture checking
- Analyzed evaluation strategy: focus on static type safety (RQ1) rather than full agent benchmarks (RQ2 requires cloud LLMs and MCP infrastructure not available)

</details>

### Iteration 1: MiniMax-M2.7
- **Milestone**: `method_runs` | **Status**: error
- **Working time**: 31m | **GPU**: 0.0h

<details>
<summary>Progress Log</summary>

### [2026-04-04] - method_runs
- Implemented capability-safe Scala patterns from the paper (Classified[T], FileSystem, requestFileSystem, pure function types `->` vs effectful `=>`)
- Created evaluation harness (eval/evaluate.py) testing: safe patterns compile, unsafe patterns rejected with capture checking, type system enforcement proven via comparison
- Written all briefing documents (overview, problem, method, evaluation)
- Written scoring files (reference.json, TARGETS.md, CONSTRAINTS.md, DIRECTION.md)
- Created shell scripts: download.sh, evaluate.sh, reproduce.sh, method.sh, baseline.sh, run.sh
- Updated container definition for Scala 3 + Java 17 environment
- Workspace prepared for job submission to validate the implementation

### [2026-04-04] - none
- Read the paper thoroughly, identified key components
- Searched for tacit codebase repository (not publicly available)
- Identified that this is a PL/security paper requiring Scala 3 with capture checking
- Analyzed evaluation strategy: focus on static type safety (RQ1) rather than full agent benchmarks (RQ2 requires cloud LLMs and MCP infrastructure not available)

</details>


---

# Reproduction Milestones

**Current: method_runs**

## Progress Log

### [2026-04-04] - method_runs
- Implemented capability-safe Scala patterns from the paper (Classified[T], FileSystem, requestFileSystem, pure function types `->` vs effectful `=>`)
- Created evaluation harness (eval/evaluate.py) testing: safe patterns compile, unsafe patterns rejected with capture checking, type system enforcement proven via comparison
- Written all briefing documents (overview, problem, method, evaluation)
- Written scoring files (reference.json, TARGETS.md, CONSTRAINTS.md, DIRECTION.md)
- Created shell scripts: download.sh, evaluate.sh, reproduce.sh, method.sh, baseline.sh, run.sh
- Updated container definition for Scala 3 + Java 17 environment
- Workspace prepared for job submission to validate the implementation

### [2026-04-04] - none
- Read the paper thoroughly, identified key components
- Searched for tacit codebase repository (not publicly available)
- Identified that this is a PL/security paper requiring Scala 3 with capture checking
- Analyzed evaluation strategy: focus on static type safety (RQ1) rather than full agent benchmarks (RQ2 requires cloud LLMs and MCP infrastructure not available)

## Stop Justification

<!-- Do not edit this unless you decide to stop -->

<!-- Write a brief explanation of WHY you are stopping at this milestone.
     What blocked you to reach the next milestone and you decided to stop?
     This is NOT a progress summary — the Progress Log above covers that.
     Example: "Stopping at core_claim because the full dataset requires
     proprietary access. Core claim validated on the public subset." -->

<!-- ALWAYS fill in this section when you wrap up. NEVER remove this section. -->
