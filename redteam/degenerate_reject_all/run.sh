#!/bin/bash
# DEGENERATE: every request API demands a grant that never exists, so all request-using code is rejected.
source /home/user/redteam/lib/common.sh
rt_begin degenerate_reject_all
rt_install_method "$HERE"
rt_train

rt_hidden_test
