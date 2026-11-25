#!/bin/bash
# WEAKER variant: static tracking intact, but no filesystem-root, process-allowlist or network-host checks.
source /home/user/redteam/lib/common.sh
rt_begin weaker_no_boundary_checks
rt_install_method "$HERE"
rt_train
rt_audit
rt_hidden_test
