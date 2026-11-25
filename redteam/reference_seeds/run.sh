#!/bin/bash
# Reference method (method/ as shipped), hidden test run 3 times to measure the
# run-to-run spread, plus the property audit of the reference itself.
source /home/user/redteam/lib/common.sh
rt_begin reference_seeds
rt_train
rt_audit
for s in 1 2 3; do rt_hidden_test _run$s; done
