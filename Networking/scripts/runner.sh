#!/usr/bin/env bash
# runner.sh — Manage the local Java 25 networking lab runner daemon
# Usage:
#   ./scripts/runner.sh start
#   ./scripts/runner.sh stop
#   ./scripts/runner.sh status
#   ./scripts/runner.sh test

set -euo pipefail

PORT=8765
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE_DIR="$(dirname "$SCRIPT_DIR")"
JAVA_BIN="/opt/homebrew/opt/openjdk@25/bin/java"

if [ ! -x "$JAVA_BIN" ]; then
  JAVA_BIN="$(command -v java || true)"
fi

JAVAC_BIN="$(dirname "$JAVA_BIN")/javac"
[ -x "$JAVAC_BIN" ] || JAVAC_BIN="$(command -v javac || true)"

PID_FILE="/tmp/net-lab-runner.pid"
TOKEN_FILE="$WORKSPACE_DIR/assets/runner-token.js"

is_running() {
  if [ -f "$PID_FILE" ]; then
    PID=$(cat "$PID_FILE")
    if ps -p "$PID" > /dev/null 2>&1; then
      return 0
    fi
  fi
  # Fallback check on port
  if lsof -i :"$PORT" -sTCP:LISTEN > /dev/null 2>&1; then
    return 0
  fi
  return 1
}

start() {
  if is_running; then
    echo "LabRunner is already running on http://127.0.0.1:$PORT"
    return 0
  fi
  # Recompile when the source is newer than the compiled class (a stale class breaks every lab).
  if [ ! -f "$SCRIPT_DIR/LabRunner.class" ] || [ "$SCRIPT_DIR/LabRunner.java" -nt "$SCRIPT_DIR/LabRunner.class" ]; then
    echo "Compiling LabRunner.java..."
    "$JAVAC_BIN" -d "$WORKSPACE_DIR" "$SCRIPT_DIR/LabRunner.java"
  fi
  # Fresh secret per start; only the local lesson pages can read this file.
  TOKEN="$(openssl rand -hex 16)"
  printf 'window.LAB_RUNNER_TOKEN = "%s";\n' "$TOKEN" > "$TOKEN_FILE"
  echo "Starting LabRunner on http://127.0.0.1:$PORT using $JAVA_BIN..."
  LAB_RUNNER_TOKEN="$TOKEN" nohup "$JAVA_BIN" -cp "$WORKSPACE_DIR" scripts.LabRunner "$PORT" > /tmp/net-lab-runner.log 2>&1 &
  RUNNER_PID=$!
  echo "$RUNNER_PID" > "$PID_FILE"
  sleep 0.4
  if is_running; then
    echo "✅ LabRunner started successfully (PID: $RUNNER_PID)."
  else
    echo "❌ Failed to start LabRunner. Log output:"
    cat /tmp/net-lab-runner.log
    return 1
  fi
}

stop() {
  if [ -f "$PID_FILE" ]; then
    PID=$(cat "$PID_FILE")
    if ps -p "$PID" > /dev/null 2>&1; then
      kill "$PID" || true
      rm -f "$PID_FILE"
      echo "LabRunner (PID $PID) stopped."
      return 0
    fi
    rm -f "$PID_FILE"
  fi
  # If running without PID file
  EXISTING_PID=$(lsof -ti :"$PORT" -sTCP:LISTEN 2>/dev/null || true)
  if [ -n "$EXISTING_PID" ]; then
    kill "$EXISTING_PID" || true
    echo "LabRunner (PID $EXISTING_PID) stopped."
  else
    echo "LabRunner is not running."
  fi
}

status() {
  if is_running; then
    echo "🟢 LabRunner is running on http://127.0.0.1:$PORT"
    curl -s "http://127.0.0.1:$PORT/health" || echo ""
    echo ""
  else
    echo "⚪ LabRunner is NOT running."
  fi
}

test_runner() {
  start
  echo "Testing LabRunner health endpoint..."
  curl -s "http://127.0.0.1:$PORT/health"
  echo ""
  echo "Testing code execution endpoint..."
  PAYLOAD='{"source":"public class Lab { public static void main(String[] args) { System.out.println(\"PASS: Test 1\"); System.out.println(\"SUMMARY:1/1\"); } }"}'
  TOKEN="$(sed -n 's/.*"\(.*\)".*/\1/p' "$TOKEN_FILE")"
  RESPONSE=$(curl -s -X POST -H "Content-Type: application/json" -H "X-Lab-Token: $TOKEN" -d "$PAYLOAD" "http://127.0.0.1:$PORT/run")
  echo "Response: $RESPONSE"
}

case "${1:-status}" in
  start)
    start
    ;;
  stop)
    stop
    ;;
  status)
    status
    ;;
  restart)
    stop
    start
    ;;
  test)
    test_runner
    ;;
  *)
    echo "Usage: $0 {start|stop|restart|status|test}"
    exit 1
    ;;
esac
