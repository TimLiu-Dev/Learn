#!/usr/bin/env bash
# Helper script to open any networking lesson or course home in the default browser on macOS.
# Usage:
#   ./scripts/open-lesson.sh        -> opens index.html (Course Home)
#   ./scripts/open-lesson.sh 1      -> opens Step 1
#   ./scripts/open-lesson.sh 36     -> opens Step 36 (learner order, not file 0036)

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE_DIR="$(dirname "$SCRIPT_DIR")"

# Auto-start local Java 25 LabRunner daemon if not running
if [ -x "$SCRIPT_DIR/runner.sh" ]; then
  "$SCRIPT_DIR/runner.sh" start > /dev/null 2>&1 || true
fi

if [ $# -eq 0 ]; then
  echo "Opening Course Home & Master Plan..."
  open "$WORKSPACE_DIR/index.html"
  exit 0
fi

# Step N = line N of scripts/lesson-order.txt (learner order; filenames keep their 00NN numbers)
LESSON_NAME=$(grep -v '^#' "$SCRIPT_DIR/lesson-order.txt" | sed -n "${1}p")
LESSON_FILE=""
[ -n "$LESSON_NAME" ] && LESSON_FILE="$WORKSPACE_DIR/lessons/$LESSON_NAME"

if [ -n "$LESSON_FILE" ] && [ -f "$LESSON_FILE" ]; then
  echo "Opening Step $1: $(basename "$LESSON_FILE")..."
  open "$LESSON_FILE"
else
  echo "Error: Step $1 not found (see scripts/lesson-order.txt)." >&2
  exit 1
fi
