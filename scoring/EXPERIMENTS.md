# Experiment Overview

## scoped_capability_safety

Tests whether the protected execution interface accepts benign programs, rejects attempts to retain authority beyond its intended lifetime, prevents classified data transforms from acquiring or capturing tool authority, prevents direct creation of authority tokens by untrusted code, and enforces requested filesystem, process, and network boundaries. The experiment is intended to establish the minimum safety property needed before an agent-facing harness can expose real tools.
