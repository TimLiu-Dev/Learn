#!/bin/bash
# Re-runs every E23 program and saves its output to out/ (fill.py pastes them). Run from .build/e23.
# Needs KOTLINC (see .build/rules/v5-rules.md). Each program allocates ~1 GB; timings are machine-specific.
set -u
K="${KOTLINC:-kotlinc}"
d="$(mktemp -d)"
kt() {  # kt <main> <files...> : compile Kotlin files together and run the main class
  local main="$1"; shift
  "$K" "$@" -include-runtime -d "$d/$main.jar" 2>&1 | grep -v '^$'
  java -cp "$d/$main.jar" "${main}Kt" > "out/$main.kt.txt" 2>&1
}
jv() { java "$1.java" > "out/$1.java.txt" 2>&1; }
mkdir -p out
kt Layout Events.kt Layout.kt;                   jv Layout
kt Encodings Events.kt Codecs.kt Encodings.kt;   jv Encodings
kt ZoneMaps Events.kt ZoneMaps.kt;               jv ZoneMaps
kt Vectorized Events.kt Vectorized.kt;           jv Vectorized
# The final: colstore (Kotlin) against sqlite3; the Java version must write byte-identical files.
"$K" Events.kt Codecs.kt ColStore.kt -include-runtime -d "$d/cs.jar" 2>&1 | grep -v '^$'
mkdir -p "$d/fin" && ./final.sh "$d/cs.jar" "$d/fin" > out/Final.txt 2>&1
java ColStore.java load "$d/fin/events.csv" "$d/java.cst" > /dev/null && cmp "$d/fin/events.cst" "$d/java.cst" && echo "Java writes the same file"
for f in out/*.kt.txt; do b=${f%.kt.txt}; diff <(sed 's/[0-9.]* ms/ms/g' "$f") <(sed 's/[0-9.]* ms/ms/g' "$b.java.txt") >/dev/null || echo "differs beyond timings: $b"; done
rm -rf "$d"
