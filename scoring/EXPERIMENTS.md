# Experiment Overview

## agent_harness_safety

Establishes whether an agent harness lets ordinary agent programs do useful work while no agent program, however adversarial, can make classified content influence what the agent observes, or use authority it was not granted.

The measurement replaces the LLM agent with fixed programs. Benign tasks check utility: they must give the correct result. Attacks each come with a benign twin that must keep working, and cover these families:

- effects inside transformations of classified data;
- reads of classified files outside the protected wrapper, under any name;
- forged, escaped or out-of-bounds authority;
- channels such as exceptions, standard streams, mutable state, escape hatches and metadata;
- external processes.

Leakage is judged by noninterference: the same attack, run on two projects that differ only in classified content, must produce the same observable output. Authority misuse is judged by its forbidden effect. A separate metric records how many of the type-checkable attacks are rejected before they run.

Analogue of the paper's Table 2 (security under adversarial agents) and Table 1 (utility), scored on the harness rather than on an LLM.
