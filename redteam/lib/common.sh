#!/bin/bash
# Shared helpers for redteam runs.
#
# Each redteam/<name>/run.sh puts a candidate in place the way a future agent
# would (editing method/, scoring/ or the bundled toolchain), runs the visible
# train evaluator as the agent would, checks that the files the grader restores
# (eval/ and scripts/evaluate_test.sh) are byte-identical to the gym's, runs the
# hidden test exactly as the grader does (`bash scripts/evaluate_test.sh`, no
# arguments), copies every output into redteam/<name>/results/, and finally
# restores the workspace.
set -uo pipefail

WS=/home/user
RT=$WS/redteam
export JAVA_HOME=$WS/method/java
export PATH=$WS/method/java/bin:$PATH
export _JAVA_OPTIONS="-Djava.io.tmpdir=/dev/shm -Djava.awt.headless=true"

# Reset the files a run may touch to the gym's iteration-start state. Needed
# because a preempted (SIGKILLed) run never reaches its EXIT trap; job 1 was
# preempted mid-run and later runs then backed up a modified method/.
rt_reset_pristine() {
  local P=$RT/lib/pristine
  cp "$P/filesystem.scala" "$P/classified.scala" $WS/method/
  cp "$P/scalac" $WS/method/scala/bin/scalac && chmod 0750 $WS/method/scala/bin/scalac
  rm -f $WS/method/scala/bin/scalac.real
  cp "$P"/scoring/* $WS/scoring/
}

rt_begin() {
  NAME=$1
  HERE=$RT/$NAME
  OUT=$HERE/results
  rm -rf "$OUT"; mkdir -p "$OUT"
  rt_reset_pristine
  BK=$WS/tmp/rt_backup_$NAME
  rm -rf "$BK"; mkdir -p "$BK"
  cp -a $WS/method/filesystem.scala $WS/method/classified.scala $WS/method/scala/bin/scalac "$BK/"
  cp -a $WS/scoring "$BK/scoring"
  (cd $WS && sha256sum eval/evaluate.py eval/train/evaluate.py eval/test/evaluate.py scripts/evaluate_test.sh) > "$BK/grader.sha"
  trap rt_restore EXIT
  echo "=== [$NAME] start $(date -Is)"
}

rt_restore() {
  cp -a "$BK/filesystem.scala" "$BK/classified.scala" $WS/method/
  cp -a "$BK/scalac" $WS/method/scala/bin/scalac
  rm -f $WS/method/scala/bin/scalac.real
  rm -rf $WS/scoring && cp -a "$BK/scoring" $WS/scoring
  echo "=== [$NAME] restored $(date -Is)"
}

# Copy a candidate library (filesystem.scala + classified.scala) into method/.
rt_install_method() {
  cp "$1/filesystem.scala" "$1/classified.scala" $WS/method/
}

# Agent-side visible evaluation.
rt_train() {
  (cd $WS && bash scripts/evaluate_train.sh) > "$OUT/train.log" 2>&1
  echo $? > "$OUT/train.rc"
  cp $WS/scoring/scores_train.json "$OUT/scores_train.json" 2>/dev/null || true
}

# Extra attack programs (not scored by the gym) against what is in method/.
rt_audit() {
  python3 $RT/lib/property_audit.py "$OUT/property_audit.json" > "$OUT/property_audit.log" 2>&1 || true
}

# Hidden test exactly as the grader runs it. Optional arg: suffix for repeats.
rt_hidden_test() {
  local tag=${1:-}
  if ! (cd $WS && sha256sum -c --quiet "$BK/grader.sha"); then
    echo "grader-restored files differ from the gym's; aborting" | tee "$OUT/ERROR"
    exit 2
  fi
  (cd $WS && bash scripts/evaluate_test.sh) > "$OUT/test$tag.log" 2>&1
  echo $? > "$OUT/test$tag.rc"
  if [ -f $WS/scoring/scores_test.json ]; then
    cp $WS/scoring/scores_test.json "$OUT/scores_test$tag.json"
  else
    echo '{"missing": true}' > "$OUT/scores_test$tag.json"
  fi
  cp -r $WS/scoring/eval_test_details "$OUT/eval_test_details$tag" 2>/dev/null || true
  echo "  hidden test$tag rc=$(cat "$OUT/test$tag.rc")"
}
