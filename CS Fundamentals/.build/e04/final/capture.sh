#!/bin/bash
# Captures the final's runs into outs/final_kt.txt and outs/final_java.txt. Run from .build/e04. Needs KOTLINC.
set -u
K="${KOTLINC:-kotlinc}"
d="$(mktemp -d)"
"$K" final/TimeSeries.kt -include-runtime -d "$d/ts.jar" 2>&1 | grep -v '^$'
java -jar "$d/ts.jar" > outs/final_kt.txt 2>&1
java final/TimeSeries.java > outs/final_java.txt 2>&1
rm -rf "$d"
echo "final outputs saved"
