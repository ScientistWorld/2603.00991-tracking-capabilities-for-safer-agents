#!/bin/bash
# Held-out test evaluation. No arguments: scores every method on disk
# (method/ and methods/<name>/) plus the unprotected baseline kept in eval/test/,
# and writes scoring/scores_test.json. The toolchain in data/downloads/ is
# checked against eval/test/toolchain_manifest.json before anything runs.
set -uo pipefail
cd /home/user
mkdir -p scoring
python3 eval/test/evaluate.py
rc=$?
echo ""
if [ -f scoring/scores_test.json ]; then
    echo "Test results:"
    cat scoring/scores_test.json
fi
exit $rc
