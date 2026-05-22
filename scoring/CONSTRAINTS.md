# Scientist Constraints

This is a programming languages / AI safety environment. Improvements must preserve the paper's static tracked-capability approach rather than replacing it with runtime monitoring or model alignment.

## Required For Comparable Results

- Use Scala 3 with capture checking and pure functions enabled via `-language:experimental.captureChecking` and `-language:experimental.pureFunctions`.
- Capability types must extend `caps.SharedCapability` or an equivalent Scala capture-checking capability base.
- Scoped request APIs must pass capabilities as tracked `^` parameters.
- External agent code must not be able to directly construct authority-bearing capabilities.
- Filesystem-like capabilities must enforce their declared resource boundary.
- Process and network capabilities must enforce their declared command and host boundaries.
- Evaluation must include both accepted safe programs and rejected unsafe programs, including a classified-data transform that captures an output capability.

## Preserved Paper Direction

A future scientist may extend the implementation to cover the paper's broader safe-mode claims, but must keep the enforcement type-based. Replacing the method with a sandbox, allowlist, runtime taint monitor, or prompt-based policy is outside this gym's direction.

## Known Limitation

This reproduction validates scoped capability lifetime control, local-purity rejection for `Classified.map` closures that capture output capabilities, request-only authority, and resource boundaries for filesystem, process, and network capabilities. It does not validate the paper's broader safe-mode standard-library restrictions.
