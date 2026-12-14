#!/bin/bash
# Re-runs every E22 program and saves its output to out/ (fill.py pastes them). Run from .build/e22.
# Needs KOTLINC (see .build/rules/v5-rules.md). The corpus is M2's: ../../projects/m2/corpus.
set -u
K="${KOTLINC:-kotlinc}"
C=../../projects/m2/corpus
d="$(mktemp -d)"
kt() {  # kt <main> <files...> : compile Kotlin files together and run the main class
  local main="$1"; shift
  "$K" "$@" -include-runtime -d "$d/$main.jar" 2>&1 | grep -v '^$'
  java -cp "$d/$main.jar" "${main}Kt" ${ARGS:-} > "out/$main.kt.txt" 2>&1
}
jv() { java "$1.java" ${ARGS:-} > "out/$1.java.txt" 2>&1; }
mkdir -p out
kt AnalyzeDemo Analyzer.kt AnalyzeDemo.kt;           jv AnalyzeDemo
kt StemCompare Analyzer.kt StemCompare.kt;           jv StemCompare
kt Typos Analyzer.kt Typos.kt;                       jv Typos
kt RankDemo Analyzer.kt Search.kt RankDemo.kt;       jv RankDemo
kt Eval Analyzer.kt Search.kt Eval.kt;               jv Eval
kt Phrase Analyzer.kt Phrase.kt;                     jv Phrase
kt Compress Analyzer.kt Compress.kt;                 jv Compress
kt Skips Skips.kt;                                   jv Skips
# The final: a transcript of the CLI in both languages (index files go to the temp folder).
"$K" Analyzer.kt Fables.kt -include-runtime -d "$d/f.jar" 2>&1 | grep -v '^$'
run() { local who=$1; shift; if [ "$who" = kt ]; then java -cp "$d/f.jar" FablesKt "$@"; else java Fables.java "$@"; fi; }
for w in kt java; do
  {
    echo '$ fables index corpus fables.idx';                         run $w index $C "$d/$w.idx"
    echo '$ fables search fables.idx dog drops his meat chasing its reflection'; run $w search "$d/$w.idx" 'dog drops his meat chasing its reflection'
    echo "\$ fables search fables.idx '\"young man\" swallow'";     run $w search "$d/$w.idx" '"young man" swallow'
    echo "\$ fables search fables.idx '\"sour grapes\"'";           run $w search "$d/$w.idx" '"sour grapes"'
    echo '$ fables eval fables.idx queries.txt qrels.txt';           run $w eval "$d/$w.idx" data/queries.txt data/qrels.txt
  } > "out/Fables.$w.txt" 2>&1
done
cmp "$d/kt.idx" "$d/java.idx" && echo "index files identical"
for f in out/*.kt.txt; do b=${f%.kt.txt}; [ -f "$b.java.txt" ] && ! diff -q "$f" "$b.java.txt" >/dev/null && echo "differs: $b (expected only for Skips timings)"; done
rm -rf "$d"
