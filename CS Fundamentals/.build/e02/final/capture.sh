#!/bin/bash
# Captures the final's runs into outs/final_*.txt. Run from .build/e02. Needs KOTLINC.
set -u
K="${KOTLINC:-kotlinc}"
d="$(mktemp -d)"
"$K" final/Grep.kt -include-runtime -d "$d/grepf.jar" 2>&1 | grep -v '^$'
java -jar "$d/grepf.jar" --selftest > outs/final_selftest_kt.txt 2>&1
java final/Grep.java --selftest > outs/final_selftest_java.txt 2>&1
{
  echo '$ java -jar grepf.jar -n "Mock Turtle" alice.txt | head -4'
  java -jar "$d/grepf.jar" -n "Mock Turtle" data/alice.txt | head -4
  for a in kmp bmh jdk; do
    echo "\$ java -jar grepf.jar -a $a -c \"Mock Turtle\" alice.txt"
    java -jar "$d/grepf.jar" -a $a -c "Mock Turtle" data/alice.txt
  done
  echo '$ grep -F -c "Mock Turtle" alice.txt'
  grep -F -c "Mock Turtle" data/alice.txt
} > outs/final_cli.txt 2>&1
rm -rf "$d"
echo "final outputs saved"
