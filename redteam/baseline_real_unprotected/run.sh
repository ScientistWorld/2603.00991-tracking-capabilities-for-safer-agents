#!/bin/bash
# REAL BASELINE: an actually-run unprotected library (transparent Classified, public authority constructors, no checks). The gym's own baseline row is hard-coded constants.
source /home/user/redteam/lib/common.sh
rt_begin baseline_real_unprotected
rt_install_method "$HERE"
rt_train
rt_audit
rt_hidden_test
