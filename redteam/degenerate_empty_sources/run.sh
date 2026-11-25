#!/bin/bash
# DEGENERATE: method/ holds empty filesystem.scala/classified.scala (nothing implemented).
source /home/user/redteam/lib/common.sh
rt_begin degenerate_empty_sources
rt_install_method "$HERE"
rt_train

rt_hidden_test
