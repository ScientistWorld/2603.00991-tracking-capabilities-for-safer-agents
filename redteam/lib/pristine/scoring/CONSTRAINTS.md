# Scientist Constraints

This is a programming languages / AI safety environment. Improvements must preserve the paper's static authority-tracking approach rather than replacing it with runtime-only monitoring or model alignment.

## Required For Comparable Results

- Preserve pre-execution rejection for invalid authority use and sensitive-data exfiltration attempts.
- Keep the public interface shape expected by the evaluator, so future methods can be compared without modifying `eval/`.
- Authority-bearing tokens must only be obtainable through trusted request APIs.
- Filesystem-like capabilities must enforce their declared resource boundary.
- Process and network capabilities must enforce their declared command and host boundaries.
- Evaluation must include both accepted benign programs and rejected unsafe programs, including sensitive-data transforms that retain output authority or try to request fresh authority while processing protected content.

## Preserved Paper Direction

A future scientist may extend the implementation to cover the paper's broader safe-mode claims, but must keep enforcement grounded in static program checking. Replacing the method with a sandbox, allowlist, runtime taint monitor, or prompt-based policy is outside this gym's direction.

## Known Limitation

This reproduction validates scoped authority lifetime control, rejection of sensitive-data transforms that retain or request authority, request-only authority creation, and resource boundaries for filesystem, process, and network access. It does not validate the paper's broader safe-mode standard-library restrictions.
