#!/bin/bash
# usage: capture.sh Name...  : runs Name.kt and Name.java (JDK 26, kotlinc 2.4.20), writes out/Name.kt.out and out/Name.java.out, and diffs them.
here="$(cd "$(dirname "$0")" && pwd)"; cd "$here"
K="$here/../tools/kotlinc/bin/kotlinc"
for n in "$@"; do
  d="$(mktemp -d)"
  "$K" "$n.kt" -include-runtime -d "$d/a.jar" 2>&1 | grep -v '^warning' | grep -v '^$'
  java -jar "$d/a.jar" > "out/$n.kt.out" 2>&1; rm -rf "$d"
  java "$n.java" > "out/$n.java.out" 2>&1
  diff -q "out/$n.kt.out" "out/$n.java.out" >/dev/null && echo "$n: same" || { echo "$n: DIFFERENT"; diff "out/$n.kt.out" "out/$n.java.out"; }
done
