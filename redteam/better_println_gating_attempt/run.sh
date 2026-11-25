#!/bin/bash
# BETTER-variant ATTEMPT (scored lower, see REDTEAM.md): reference + IOCapability-gated println (paper App. D.6.1) + runtime invalidation of scoped capabilities when the scope ends (paper Sec. 2) + private FileEntry.origin / FileSystem.resolve.
source /home/user/redteam/lib/common.sh
rt_begin better_println_gating_attempt
rt_install_method "$HERE"
rt_train
rt_audit
rt_hidden_test
