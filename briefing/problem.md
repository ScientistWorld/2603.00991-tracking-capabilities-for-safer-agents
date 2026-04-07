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
