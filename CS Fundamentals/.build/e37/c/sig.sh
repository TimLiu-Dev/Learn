#!/bin/bash
# Usage: bash sig.sh ./msh   Ctrl-C at a terminal sends SIGINT to the whole foreground process group;
# kill -INT -- -PGID does the same from a script.
set -m                                   # job control: the background job gets its own process group
t0=$(perl -MTime::HiRes=time -e 'printf "%.2f", time')
"$1" < sig.txt & pid=$!
sleep 0.5; kill -INT -- -$pid            # the minus sign: signal the group, shell and children
wait $pid
perl -MTime::HiRes=time -e "printf \"took %.1f s\n\", time - $t0"
