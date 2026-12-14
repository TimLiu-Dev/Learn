#!/bin/bash
# Re-runs every E02 program and saves its output to outs/<File>.<kt|java>.txt (fill.py pastes them).
# Run from .build/e02, or pass program names to re-run only those. Needs KOTLINC (see .build/rules/v5-rules.md).
set -u
K="${KOTLINC:-kotlinc}"
mkdir -p outs
progs="${*:-Kmp Rotation Bmh IndexOfProbe Plagiarism MultiRk SuffixArray Lcs}"
for f in $progs; do
  d="$(mktemp -d)"
  "$K" "$f.kt" -include-runtime -d "$d/$f.jar" 2>&1 | grep -v '^$'
  java -jar "$d/$f.jar" > "outs/$f.kt.txt" 2>&1
  java "$f.java" > "outs/$f.java.txt" 2>&1
  rm -rf "$d"
done
echo "outputs saved"
