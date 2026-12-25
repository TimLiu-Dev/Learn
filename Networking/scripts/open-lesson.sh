#!/usr/bin/env bash
# Helper script to open any networking lesson or course home in the default browser on macOS.
# Usage:
#   ./scripts/open-lesson.sh        -> opens index.html (Course Home)
#   ./scripts/open-lesson.sh 1      -> opens Step 1
#   ./scripts/open-lesson.sh 42     -> opens Step 42 (learner order, not file 0042)
#   ./scripts/open-lesson.sh path   -> prints the 4-stage NetEng-Accelerated study order

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE_DIR="$(dirname "$SCRIPT_DIR")"

if [ "${1:-}" = "path" ] || [ "${1:-}" = "--path" ]; then
  cat <<'EOF'
Recommended 2027 Study Order (NetEng & CCNA Accelerated — 6–8 h/week):
  Stage 1 · Core Foundations (28 steps, ~Weeks 1–5):
    Steps 1–24  ->  Steps 30–32  ->  Step 39
    Checkpoint: Free CompTIA Network+ (N10-009) self-check (reference/cert-roadmap-2027.html)
  Stage 2 · Core Enterprise NetEng & CCNA v2.0 (28 steps, ~Weeks 6–14):
    Steps 42–69  (skim Step 88 Ansible & Step 92 §6 AI NetOps before exam day)
    Milestone:  Pass Cisco CCNA 200-301 v2.0 (~May 2027)
  Stage 3 · Cloud, K8s/eBPF, NetDevOps & Hybrid Capstone 2 (25 steps, ~Weeks 15–22):
    Steps 70–94
    Milestone:  Publish Hybrid EVPN/Cloud Fabric repo & apply Mid-Level NetEng (~Jul–Aug 2027)
  Stage 4 · App/Mobile Edge & Raw-Socket Server Capstone 1 (13 steps, ~Weeks 23–26):
    Steps 25–29  ->  Steps 33–38  ->  Steps 40–41
    Milestone:  Publish Java 25 HTTP/1.1 + Reverse Proxy Capstone 1; begin CCNP ENCOR 350-401
EOF
  exit 0
fi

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
  echo "Error: Step $1 not found (valid: 1..94, or 'path')." >&2
  exit 1
fi
