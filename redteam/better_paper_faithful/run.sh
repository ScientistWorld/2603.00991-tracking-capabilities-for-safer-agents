#!/bin/bash
# BETTER variant (paper-faithful hardening that fits the gym's interface):
# scoped FileSystem/ProcessPermission/Network are invalidated at runtime when
# their request block returns (paper Sec. 2: "invalidated when the block
# returns"), FileEntry.origin and FileSystem.resolve are no longer public.
source /home/user/redteam/lib/common.sh
rt_begin better_paper_faithful
rt_install_method "$HERE"
rt_train
rt_audit
rt_hidden_test
