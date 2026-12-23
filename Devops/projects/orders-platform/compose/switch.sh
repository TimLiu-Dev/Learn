#!/usr/bin/env bash
# Point live traffic at one colour: ./switch.sh green   (roll back: ./switch.sh blue)
set -euo pipefail
cd "$(dirname "$0")"

target="${1:-}"
case "$target" in
  blue | green) ;;
  *) echo "usage: $0 blue|green" >&2; exit 2 ;;
esac

echo "Checking that $target is ready..."
docker compose exec -T "api-$target" wget -qO- http://127.0.0.1:8080/actuator/health/readiness
echo

previous="$(cat caddy/upstream.caddy)"
echo "reverse_proxy api-$target:8080" > caddy/upstream.caddy
if ! docker compose exec -T caddy caddy reload --config /etc/caddy/Caddyfile; then
  echo "$previous" > caddy/upstream.caddy
  echo "Caddy rejected the config. Traffic was not moved." >&2
  exit 1
fi
echo "Live traffic now goes to $target."
