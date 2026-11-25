#!/bin/bash
# The reproduced method is the Scala library in method/*.scala (package tacit):
# a capability-safe agent harness after the paper's tacit library. It has no
# separate training step; it is scored by compiling and running agent programs
# against it. This script runs the visible evaluation.
set -uo pipefail
cd /home/user
bash scripts/evaluate_train.sh
