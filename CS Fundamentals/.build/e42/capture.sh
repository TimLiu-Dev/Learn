#!/bin/bash
# Run each Kotlin/Java pair, check both print the same, and save the output to out/Name.txt.
# usage: ./capture.sh Name1 Name2 ...   (run from .build/eNN)
export KOTLINC="${KOTLINC:-/Users/tl/Documents/Learns/CS Fundamentals/.build/tools/kotlinc/bin/kotlinc}"
mkdir -p out
for n in "$@"; do
  ../bin/run.sh "$n.kt" | tail -n +2 > "out/$n.kt.txt"
  ../bin/run.sh "$n.java" | tail -n +2 > "out/$n.txt"
  if cmp -s "out/$n.kt.txt" "out/$n.txt"; then echo "$n: same ($(wc -l < out/$n.txt) lines)"; rm "out/$n.kt.txt"
  else echo "$n: DIFFERENT"; diff "out/$n.kt.txt" "out/$n.txt" | head; fi
done
