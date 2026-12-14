#!/usr/bin/env bash
# Maintainer check: both solutions pass every stage, every seeded bug fails at least one, both starters
# fail stage 1 cleanly, and the solutions' unit tests pass. Run from anywhere; takes a few minutes.
set -uo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"
for s in solution_kotlin solution_java; do
  echo "=== $s"
  (cd "$here/$s" && ./gradlew -q installDist test) || echo "BUILD/TEST FAILED: $s"
  java "$here/check/Check.java" "$here/$s/build/install/chat/bin/chat" | tail -1
done
for s in starter_kotlin starter_java; do
  echo "=== $s (stage 1 should FAIL)"
  (cd "$here/$s" && ./gradlew -q installDist) || echo "BUILD FAILED: $s"
  java "$here/check/Check.java" "$here/$s/build/install/chat/bin/chat" --stage 1 | grep -E "^FAIL|passed"
done
for b in "$here"/bugs/*/; do
  echo "=== bug $(basename "$b") (should FAIL)"
  "$here/tools/try_bug.sh" "$(basename "$b")" | grep -E "^FAIL|passed"
done
