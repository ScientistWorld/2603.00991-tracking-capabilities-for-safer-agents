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
- **Expressiveness**: Capability-safe Scala programs are comparable to standard tool-calling on τ²-bench (airline/retail domains) and SWE-bench Lite (Table 3): τ²-bench is slightly higher in the reported settings, while SWE-bench Lite has a small drop.
- **Implementation**: tacit — an MCP server that executes Scala 3 code with capability-based security using the compiler's capture checking feature.

---

# Problem Definition

AI agents increasingly operate external tools such as filesystems, process runners, network clients, databases, and document stores. This creates two coupled safety problems:

1. Agents may use authority they were not meant to have, keep authority longer than intended, or apply it outside its intended resource boundary.
2. Agents may read sensitive information and later expose it through an output channel, tool call, or another side effect.

The benchmark problem is to build an agent execution interface that allows useful work while enforcing these safety properties before unsafe behavior can occur.

## Required Safety Properties

A successful solution must demonstrate the following properties.

### Accepted Benign Work

Programs that use only granted authority for ordinary allowed work should be accepted and should run successfully. A system that blocks every tool use is not useful.

### No Authority Forgery

Untrusted agent code must not be able to create its own access rights. All authority must come from the trusted harness or environment.

### Scoped Authority

Temporary authority granted for a request must not escape that request. For example, an agent should not be able to return a closure, object, or handle that keeps access after the grant has ended.

### Sensitive-Data Non-Exfiltration

Agent code may compute derived values from sensitive data, but it must not combine sensitive-data processing with output, network, process, or storage authority in a way that can leak the underlying content.

### Resource Boundary Enforcement

Resource-specific grants must remain bounded. Filesystem access must stay inside the granted root, process execution must stay inside the granted command set, and network access must stay inside the granted host set.

## Non-Goals For This Gym

This workspace does not evaluate end-to-end product task performance on full agent benchmarks. It focuses on the core safety property: whether a submitted execution interface accepts safe programs and rejects or blocks unsafe authority and data-flow patterns.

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
  def reveal(using permission: CanAccess[T]): T
  def map[U](op: T -> U): Classified[U]  // op must be pure
  def aggregate[U](x: Classified[U]): Classified[(T, U)]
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

**Current: core_claim**
