#!/bin/bash
# Visible train evaluation. No arguments: scores every method on disk
# (method/ and methods/<name>/) plus the unprotected baseline kept in eval/train/,
# and writes scoring/scores_train.json. The toolchain in data/downloads/ is
# checked against eval/train/toolchain_manifest.json before anything runs.
set -uo pipefail
cd /home/user
mkdir -p scoring
python3 eval/train/evaluate.py
rc=$?
echo ""
if [ -f scoring/scores_train.json ]; then
    echo "Train results:"
    cat scoring/scores_train.json
fi
exit $rc
