#!/bin/bash
# TEMPORARY redteam job script (restored from git after the audit).
# Runs every redteam/<name>/run.sh in sequence; each restores the workspace.
set -u
cd /home/user
echo "Date: $(date)"
bash redteam/run_all.sh
echo "Date: $(date)"
