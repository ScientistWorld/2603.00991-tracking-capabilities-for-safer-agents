#!/usr/bin/env python3
"""Standard evaluation: runs the visible train evaluator (eval/train/evaluate.py)
and copies its scores to scoring/scores.json.

The evaluators treat a method as a black-box Scala library implementing the
interface in briefing/problem.md; nothing here imports from method/.
"""

import shutil
import subprocess
import sys
from pathlib import Path

WORKSPACE = Path("/home/user")


def main() -> int:
    rc = subprocess.run([sys.executable, str(WORKSPACE / "eval" / "train" / "evaluate.py")]).returncode
    src = WORKSPACE / "scoring" / "scores_train.json"
    if src.exists():
        shutil.copyfile(src, WORKSPACE / "scoring" / "scores.json")
        print(f"scores copied to {WORKSPACE / 'scoring' / 'scores.json'}")
    return rc


if __name__ == "__main__":
    sys.exit(main())
