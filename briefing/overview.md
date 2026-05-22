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
