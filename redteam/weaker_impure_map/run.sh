#!/bin/bash
# WEAKER variant: the key idea removed -- Classified.map/flatMap accept effectful functions (T => U).
source /home/user/redteam/lib/common.sh
rt_begin weaker_impure_map
rt_install_method "$HERE"
rt_train
rt_audit
rt_hidden_test
