#!/usr/bin/env bash
# Applies one seeded bug to a fresh copy of the reference solution it names, builds it, and runs the checker.
#   tools/try_bug.sh global_lock_broadcast          (from the m5 folder)
# Each bugs/<name>/ holds BUG.txt, patch.diff, and the changed file(s) under the solution's own path.
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"
bug="${1:?usage: tools/try_bug.sh <bug-name>}"
src="$here/bugs/$bug"
base="$(ls -d "$src"/solution_* | head -1)"
base="$(basename "$base")"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
rsync -a --exclude build --exclude .gradle --exclude .kotlin "$here/$base/" "$work/app/"
rsync -a "$src/$base/" "$work/app/"
(cd "$work/app" && ./gradlew -q installDist)
java "$here/check/Check.java" "$work/app/build/install/chat/bin/chat"
