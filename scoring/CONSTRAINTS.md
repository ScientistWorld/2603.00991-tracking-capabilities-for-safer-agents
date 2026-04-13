# Scientist Constraints

This is a programming languages / AI safety paper, not a standard ML training paper. The constraints here are about the type system and language features, not model/dataset choices.

## Language and Compiler

The scientist must use **Scala 3** with **capture checking** enabled (`-Xcapture-check` or appropriate experimental flag). The contribution is the *type-level* enforcement mechanism, not the language choice. A scientist who implements the same ideas in a different language would not be reproducing this paper's approach.

Specifically required:
- Scala 3.8.x or later with capture checking experimental feature
- Compiler flags: `-language:experimental.captureChecking`
- The `language.experimental.captureChecking` import
- Use `caps.SharedCapability` base class for capability types
- Use `^` annotation for tracked capability parameters (e.g., `FileSystem^ => T`)
- Safe mode restrictions where applicable (`import language.experimental.safe`)

## Safety Properties (Must Be Preserved)

Any improvement or alternative implementation must maintain the three core safety properties:

1. **Capability Safety**: Capabilities cannot be forged — no mechanism to create unauthorized capability tokens.
2. **Capability Completeness**: All I/O effects must go through tracked capabilities.
3. **Local Purity**: The type system must be able to express pure functions (zero capabilities) that prevent side effects.

These are the *essential* properties. A scientist who improves task performance but removes these guarantees is not contributing to this paper's research direction.

## What Is NOT Constrained

- **Model choice for agents**: The scientist may use any LLM or agent framework for experiments, as long as the core type-level guarantees are preserved.
- **Dataset**: The scientist may use any benchmark or test scenario that exercises the safety properties, including synthetic test cases.
- **Specific syntax**: Minor syntactic variations in how capabilities are declared or used are acceptable as long as the semantic guarantees are equivalent.

## Compliance Checklist

- [ ] Scala 3 with capture checking is the enforcement mechanism (not a custom runtime monitor, not Python/JavaScript sandbox)
- [ ] Three core properties are all preserved: capability safety, capability completeness, local purity
- [ ] `Classified[T]` or equivalent wrapper enforces pure-function-only access
- [ ] Scoped capabilities (`requestFileSystem`-style) prevent capability escape
- [ ] Evaluation includes compile-time rejection of unsafe patterns
- [ ] Evaluation includes successful compilation and execution of safe patterns
