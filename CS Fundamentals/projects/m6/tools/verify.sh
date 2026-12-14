#!/usr/bin/env bash
# Builds both reference solutions, every seeded bug and both starters in a temp folder, runs the
# checker against each, and prints the results. Usage: tools/verify.sh [work-dir]
set -euo pipefail
M="$(cd "$(dirname "$0")/.." && pwd)"
WORK="${1:-$(mktemp -d)}"
echo "work dir: $WORK"

build() {   # build <source-dir> <dest-dir> [overlay-dir]
    rm -rf "$2"; mkdir -p "$2"
    rsync -a --exclude build --exclude .gradle --exclude .kotlin "$1/" "$2/"
    if [ -n "${3:-}" ]; then cp -R "$3/app" "$2/"; fi
    (cd "$2" && ./gradlew -q installDist)
}

for sol in solution_java solution_kotlin; do
    echo "== $sol"
    build "$M/$sol" "$WORK/$sol"
    java "$M/check/Check.java" "$WORK/$sol/app/build/install/ledger/bin/ledger" | tail -2 | head -1 || true
done

for bug in "$M"/bugs/*/; do
    name="$(basename "$bug")"
    sol="$(sed -n 's/^Applies to: \([a-z_]*\)\/.*/\1/p' "$bug/BUG.txt")"
    echo "== bug $name (on $sol)"
    build "$M/$sol" "$WORK/bug_$name" "$bug"
    java "$M/check/Check.java" "$WORK/bug_$name/app/build/install/ledger/bin/ledger" | grep -A6 '^FAIL' | head -14 || true
done

for st in starter_java starter_kotlin; do
    echo "== $st"
    build "$M/$st" "$WORK/$st"
    java "$M/check/Check.java" "$WORK/$st/app/build/install/ledger/bin/ledger" --stage 1 | head -12 || true
done
