# Research Direction

The research direction is static enforcement of AI-agent tool safety using tracked authority. Agents should express tool use in a checkable program form that can be rejected before execution when authority is forged, retained beyond scope, used outside its allowed boundary, or combined with sensitive data in an exfiltrating way.

Work in scope:
- Strengthening the checked safety interface while preserving the same evaluation contract.
- Adding more authority types and resource-boundary checks.
- Extending the reproduction toward broader safe-mode enforcement beyond the current core safety properties.
- Improving checker-facing examples, diagnostics, and agent self-correction loops.
- Adding benchmark scenarios that still rely on static authority tracking.

Out of scope:
- Replacing static authority checking with runtime-only sandboxing, allowlists, taint tracking, or prompt policies.
- Improving scores by making authority tokens public, bypassing the checker, or removing resource-boundary checks.
- Treating task utility as sufficient when safety constraints are not maintained.
