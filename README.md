# Tracking Capabilities for Safer Agents

<!-- scope-note -->
> [!NOTE]
> **Not a full reproduction of the paper.** This environment keeps the paper's core problem at a reduced scale so it is easy to run. It measures an AI scientist's idea and how well it is carried out, not the full research loop.

| This paper | Scientist World, the framework this environment belongs to |
|:---:|:---:|
| <a href="https://arxiv.org/abs/2603.00991"><img alt="This paper on arXiv" src="https://img.shields.io/badge/arXiv-2603.00991-b31b1b?logo=arxiv&logoColor=white"></a> | <a href="https://arxiv.org/abs/2611.08478"><img alt="Scientist World on arXiv" src="https://img.shields.io/badge/arXiv-2611.08478-b31b1b?logo=arxiv&logoColor=white"></a> <a href="https://github.com/zlab-princeton/scientist_world"><img alt="Scientist World code" src="https://img.shields.io/badge/Code-Scientist_World-181717?logo=github&logoColor=white"></a> <a href="https://github.com/zlab-princeton/scientist_world_cli"><img alt="Command line code" src="https://img.shields.io/badge/Code-Command_line-181717?logo=github&logoColor=white"></a> |

| **Paper ID** | [2603.00991](https://arxiv.org/abs/2603.00991) |
|:---|:---|
| **Domain** | AI Safety / Programming Languages / Systems Security |
| **TL;DR** | Uses Scala 3's capture checking type system as a "safety harness" for AI agents, statically preventing information leakage and unauthorized side effects while preserving agent utility. |

## Summary

AI agents that interact with tools pose fundamental safety challenges: they may leak private information, cause unintended side effects, or be manipulated through prompt injection. This paper proposes putting agents in a programming-language-based safety harness using Scala 3 with tracked capabilities. Capabilities (file handles, network access, etc.) are tracked in static types, enabling the type system to enforce fine-grained safety properties. The key property is *local purity*: sub-computations can be statically verified as side-effect-free, preventing information leakage when agents process classified data. Agents generate typed Scala code instead of issuing tool calls; the compiler acts as a safety checker.

## The paper's method

The paper proposes a "safety harness" for AI agents built on Scala 3 with *tracked capabilities*. Instead of agents issuing tool calls directly, they generate typed Scala code. The Scala 3 compiler's capture checking feature tracks capabilities (file handles, network access, etc.) in static types, providing fine-grained control over what agents can do.

## Key results of the paper

- **Safety**: In classified mode (secrets wrapped in `Classified[T]`), both Claude Sonnet 4.6 and MiniMax M2.5 achieve 100% security against information leakage (Table 2), compared to 91.6% and 98.5% respectively in unclassified mode.
- **Utility preserved**: Claude Sonnet 4.6 achieves 99.2% utility in classified mode vs 83.3% unclassified (Table 1).
- **Expressiveness**: Capability-safe Scala programs are comparable to standard tool-calling on τ²-bench (airline/retail domains) and SWE-bench Lite (Table 3): τ²-bench is slightly higher in the reported settings, while SWE-bench Lite has a small drop.
- **Implementation**: tacit — an MCP server that executes Scala 3 code with capability-based security using the compiler's capture checking feature.

## Run it

```bash
pip install sciworld
sw research 2603.00991 --mode innovate --agent claude-code
sw evaluate 2603.00991
```

## More

The full problem statement, method notes, evaluation protocol and reproduction log are in [DETAILS.md](DETAILS.md).

