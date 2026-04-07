# Research Direction

## Research Problem

This paper addresses the fundamental challenge of making AI agent tool-use provably safe. Current approaches rely on model alignment, runtime monitoring, or user confirmation — all of which are unreliable (vary across models, can be bypassed). The paper proposes a language-based solution: instead of agents issuing tool calls, they generate typed programs. The type system (Scala 3 with tracked capabilities) statically enforces that agents cannot forge access rights, cannot exceed their capability budgets, and cannot leak information from pure sub-computations.

## Core Contribution

The paper's novelty is using *statically tracked capabilities in types* to enforce agent safety. Specifically:
- Capture checking tracks what capabilities (file handles, network tokens, etc.) values can access
- Function types distinguish pure (`->`) from effectful (`=>`) computations
- The `Classified[T]` wrapper ensures sensitive data can only be processed by pure functions
- Scoped capabilities prevent lifetime escape via closure capture

The scientist must work on improving this kind of contribution: **type-level enforcement of agent safety properties**, not runtime monitoring, not model alignment.

## Approach Scope

The scientist may work on:
- Improving the expressiveness of the capability type system (more ergonomic annotations, better inference)
- Extending the approach to new capability types (database access, API keys, etc.)
- Improving the safe library design
- Adding new safety wrappers (beyond `Classified[T]`)
- Improving compiler error messages for better agent self-correction
- Benchmarking on additional agent scenarios
- Multi-agent capability delegation

## Out of Bounds

- Replacing static type checking with runtime monitoring, sandboxing, or process isolation. The paper's thesis is that *compile-time* enforcement is superior. Runtime approaches miss the fundamental advantage.
- Replacing capability tracking with simple allowlists/denylists. The paper specifically argues these are too coarse-grained for context-sensitive policies.
- Swapping Scala 3 for a language without type-level capability tracking. The contribution depends on the type system.
- Relying primarily on model alignment (RLHF, safety training) instead of language enforcement. The paper shows alignment-based safety varies across models — the type system provides model-independent guarantees.
- Building a solution that only prevents direct exfiltration but not indirect leakage through timing, cache timing, or other covert channels.

## What Is Open

The scientist has full freedom on:
- Specific Scala syntax and API design
- How to handle control effects (exceptions, async)
- Multi-agent orchestration patterns
- Integration with existing agent frameworks (MCP, LangChain, etc.)
- Benchmark scenarios and evaluation methodology
- How to make the approach more practical for deployment
