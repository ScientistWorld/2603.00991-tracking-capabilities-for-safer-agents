#!/bin/bash
# Iteration-11 hardening job: score reference, baseline, variants and shortcuts
# on the redesigned hidden test, then produce the final reference-only scores.
set -uo pipefail
cd /home/user
bash redteam/hardening/run_hardening.sh
