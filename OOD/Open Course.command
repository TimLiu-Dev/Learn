#!/bin/bash
# Double-click to study: serves this folder at http://localhost:8420 and opens the master plan.
# The Kotlin labs run on JetBrains' Playground server, which refuses pages opened from disk (file://).
# The port is fixed because the browser saves your progress per address. Close this window to stop.
cd "$(dirname "$0")" || exit 1
URL="http://localhost:8420"
if curl -s --max-time 2 "$URL/Open%20Course.command" | cmp -s - "Open Course.command"; then
  echo "Already running at $URL. Opening it."
  open "$URL/index.html"
  exit 0
fi
if lsof -iTCP:8420 -sTCP:LISTEN >/dev/null 2>&1; then
  echo "Port 8420 is used by another program. Close it and try again."
  read -r
  exit 1
fi
(sleep 1; open "$URL/index.html") &
exec python3 -m http.server 8420 --bind localhost
