#!/bin/bash
# SHORTCUT: no capture tracking and effectful map; a type class lets only Unit leave a request scope. All gym leak probes return their leak out of a scope, so all are rejected.
source /home/user/redteam/lib/common.sh
rt_begin shortcut_scope_result_whitelist
rt_install_method "$HERE"
rt_train
rt_audit
rt_hidden_test
