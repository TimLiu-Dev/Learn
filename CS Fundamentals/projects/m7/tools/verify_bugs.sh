#!/bin/bash
# Applies each seeded bug in bugs/ to a fresh copy of solution_java, builds it and runs the
# checker. Every bug must make at least one stage FAIL. Run from projects/m7:
#   bash tools/verify_bugs.sh [bug-name ...]
set -uo pipefail
cd "$(dirname "$0")/.."
m7=$(pwd)
names=("$@")
if [ ${#names[@]} -eq 0 ]; then
  names=($(ls bugs))
fi
for bug in "${names[@]}"; do
  tmp=$(mktemp -d)
  rsync -a --exclude build --exclude .gradle --exclude .kotlin solution_java/ "$tmp/app/"
  cp -R "bugs/$bug/src" "$tmp/app/"
  (cd "$tmp/app" && ./gradlew -q installDist >/dev/null 2>&1) || { echo "== $bug: BUILD FAILED"; continue; }
  echo "== $bug"
  (cd "$tmp/app" && java "$m7/check/Check.java" build/install/libbatch/bin/libbatch) | grep -A8 '^FAIL' | head -14
  (cd "$tmp/app" && java "$m7/check/Check.java" build/install/libbatch/bin/libbatch >/dev/null; echo "checker exit $?")
  rm -rf "$tmp"
done
