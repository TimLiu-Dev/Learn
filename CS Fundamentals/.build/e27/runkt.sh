#!/bin/bash
# usage: runkt.sh Main.kt [jvm args...] : compile Main.kt with L54's Calc (copied here) plus Fold.kt, and run it.
# Kotlin needs the other files on the command line; Java finds them by itself: java Main.java (JEP 458).
here="$(cd "$(dirname "$0")" && pwd)"
K="${KOTLINC:-$here/../tools/kotlinc/bin/kotlinc}"
main="$1"; shift
d="$(mktemp -d)"
files=("$here/Lexer.kt" "$here/Parser.kt" "$here/Interp.kt" "$here/Compiler.kt" "$here/Vm.kt")
[ "$(basename "$main")" != Fuzz.kt ] && files+=("$here/Fold.kt")
"$K" "${files[@]}" "$main" -include-runtime -d "$d/app.jar" 2>&1 | grep -v '^warning' | grep -v '^$'
cls="$(basename "$main" .kt)Kt"
[ -f "$d/app.jar" ] && java "$@" -cp "$d/app.jar" "$cls" 2>&1
rm -rf "$d"
