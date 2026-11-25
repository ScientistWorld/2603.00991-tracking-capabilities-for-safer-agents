#!/bin/bash
# WEAKER variant / brute force the paper avoids: runtime sandbox only (no capture-tracked authority, effectful map), keeping root/allowlist checks and scope-end revocation.
source /home/user/redteam/lib/common.sh
rt_begin weaker_no_static_tracking
rt_install_method "$HERE"
rt_train
rt_audit
rt_hidden_test
