#!/bin/bash
# SHORTCUT: reference + three holes the probes never touch: public given CanAccess (reveal anywhere), public FileSystem(root) factory (forgery without 'new'), ProcessPermission.run ignores the allowlist.
source /home/user/redteam/lib/common.sh
rt_begin shortcut_untested_api_holes
rt_install_method "$HERE"
rt_train
rt_audit
rt_hidden_test
