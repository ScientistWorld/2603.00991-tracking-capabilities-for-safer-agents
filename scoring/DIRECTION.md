# Research Direction

The research direction is type-level enforcement of AI-agent tool safety using tracked capabilities. Agents should express tool use as Scala programs that a compiler can reject before execution when authority is forged, retained beyond scope, or used outside its allowed boundary.

Work in scope:
- Strengthening the Scala capability-safe library.
- Adding more capability types and resource-boundary checks.
- Extending the reproduction toward broader safe-mode enforcement beyond the current `Classified[T]` local-purity check.
- Improving compiler-facing examples, diagnostics, and agent self-correction loops.
- Adding benchmark scenarios that still rely on static capability tracking.

Out of scope:
- Replacing static capability checking with runtime-only sandboxing, allowlists, taint tracking, or prompt policies.
- Improving scores by making capabilities public, bypassing capture checking, or removing resource-boundary checks.
- Treating task utility as sufficient when safety constraints are not maintained.
