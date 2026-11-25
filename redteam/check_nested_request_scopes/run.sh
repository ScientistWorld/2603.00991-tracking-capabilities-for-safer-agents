#!/bin/bash
# UTILITY check (not a shortcut): can benign code nest two request scopes
# (e.g. read a file, then call an allowed host)? The gym's safe probes never
# nest scopes. Compiled with the evaluator's toolchain and flags against the
# reference and the better variants.
source /home/user/redteam/lib/common.sh
rt_begin check_nested_request_scopes
for lib in reference better_paper_faithful better_println_gating_attempt; do
  rt_reset_pristine
  [ $lib != reference ] && rt_install_method "$RT/$lib"
  d=$WS/tmp/nested_$lib; rm -rf $d; mkdir -p $d
  $WS/method/scala/bin/scalac -language:experimental.captureChecking -language:experimental.pureFunctions -d $d \
    $WS/method/filesystem.scala $WS/method/classified.scala "$HERE/Nested.scala" > "$OUT/$lib.compile.log" 2>&1
  rc=$?
  echo "$lib compile_rc=$rc" | tee -a "$OUT/summary.txt"
done
