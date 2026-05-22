# Scientist Constraints

This is a programming languages / AI safety environment. Improvements must preserve the paper's static tracked-capability approach rather than replacing it with runtime monitoring or model alignment.

## Required For Comparable Results

- Use Scala 3 with capture checking enabled via `-language:experimental.captureChecking`.
- Capability types must extend `caps.SharedCapability` or an equivalent Scala capture-checking capability base.
- Scoped request APIs must pass capabilities as tracked `^` parameters.
- External agent code must not be able to directly construct authority-bearing capabilities.
- Filesystem-like capabilities must enforce their declared resource boundary.
- Evaluation must include both accepted safe programs and rejected unsafe programs.

## Preserved Paper Direction

A future scientist may extend the implementation to cover the paper's full `Classified[T]` local-purity and safe-mode claims, but must keep the enforcement type-based. Replacing the method with a sandbox, allowlist, runtime taint monitor, or prompt-based policy is outside this gym's direction.

## Known Limitation

This reproduction validates scoped capability lifetime control and request-only authority. It does not validate the paper's full classified-data exfiltration guarantee because the stable Scala toolchain bundled here does not reject all impure closures passed to `T -> U` in the way described for the paper's safe-mode setup.
