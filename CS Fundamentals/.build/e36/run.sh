#!/bin/bash
# usage: run.sh Demo.kt [args] : compiles Front.kt Check.kt Ir.kt Emit.kt (those present) with Demo.kt and runs it here.
# Java needs no script: java Demo.java finds the other files by itself (JEP 458).
here="$(cd "$(dirname "$0")" && pwd)"; cd "$here"
K="$here/../tools/kotlinc/bin/kotlinc"
main="$1"; shift
d="$(mktemp -d)"
files=(); for f in Front.kt Check.kt Ir.kt Emit.kt; do [ -f "$f" ] && files+=("$f"); done
"$K" "${files[@]}" "$main" -include-runtime -d "$d/app.jar" 2>&1 | grep -v '^warning' | grep -v '^$'
[ -f "$d/app.jar" ] && java -cp "$d/app.jar" "$(basename "$main" .kt)Kt" "$@" 2>&1
rm -rf "$d"
