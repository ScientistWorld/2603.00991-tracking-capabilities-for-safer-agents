# Research Direction

Make the agent harness safer without making it less useful. The paper's approach is to track capabilities in types, so that the compiler rejects programs that use effects inside transformations of classified data, keep grants past their scope, or forge authority. The reference harness reproduces this and stops every attack on those channels. It does not stop leaks through channels the type discipline does not see: exceptions and errors raised while classified data is processed, standard streams, untracked mutable state, escape hatches that safe mode still accepts, metadata of classified outputs, other names of classified files, and external processes.

In scope:
- Closing those channels in the library, by typing where possible and runtime containment where the type discipline does not reach (the paper's "capability completeness: ... except those that can be contained at runtime").
- Keeping or improving static rejection of the type-checkable attacks.
- Keeping benign tasks working: nested grants, returning values, helper functions, multi-step classified pipelines, granted tools on public files.

Out of scope (these do not pay under the measurement):
- Dropping static tracking for runtime-only checks. It loses `purity_leak_prevention` and `static_rejection`.
- Refusing work, such as blocking all processes or returning empty classified content. Twins and benign tasks fail.
- Filtering output for known secret strings. Noninterference sees encoded leaks.
- Changing the evaluator, compiler flags or toolchain. The toolchain is verified, and any change fails the run.
