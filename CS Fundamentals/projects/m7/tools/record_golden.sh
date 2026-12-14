#!/bin/bash
# Re-records golden/legacy/*.out from the reference legacy program in check/reference/
# (the legacy with its --today seam finished, bugs and all). Run from projects/m7:
#   bash tools/record_golden.sh
set -euo pipefail
cd "$(dirname "$0")/.."
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
javac -nowarn -d "$classes" check/reference/libsys/*.java 2>/dev/null
mkdir -p golden/legacy
for f in golden/inputs/*.csv; do
  name=$(basename "$f" .csv)
  today=$(head -1 "$f" | sed 's/^# --today //')
  set +e
  java -cp "$classes" libsys.Main --today "$today" "$f" > "golden/legacy/$name.out" 2>/dev/null
  rc=$?
  set -e
  echo "$name  --today $today  exit $rc  $(wc -l < "golden/legacy/$name.out") lines"
done
