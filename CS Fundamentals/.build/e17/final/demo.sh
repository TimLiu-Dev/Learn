#!/bin/bash
# usage: ./demo.sh java -cp orch.jar OrchKt      (or: ./demo.sh java -cp out Orch)
# Runs the orchestrator, puts load on it, kill -9s a replica, then rolls out v2.
set -euo pipefail
printf 'replicas=3\nversion=v1\n' > desired.properties
"$@" run desired.properties 18080 > orch.log 2>&1 &
orch=$!
sleep 3                                              # three replicas start and warm up
"$@" load http://127.0.0.1:18080/ 12 > load.log 2>&1 &
load=$!
sleep 3
victim=$(pgrep -f "replica v1" | head -n 1)
echo "demo: kill -9 $victim, about 6 s after the orchestrator started"
kill -9 "$victim"
sleep 3
echo "demo: desired version is now v2"
printf 'replicas=3\nversion=v2\n' > desired.properties   # declare the new version; the loop does the rest
wait "$load"
printf 'replicas=0\nversion=v2\n' > desired.properties   # scale to zero: the orchestrator then exits
wait "$orch"
cat orch.log load.log
