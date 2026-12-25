#!/usr/bin/env bash
# Starts PulseOrder with one seeded bug at a time and runs your API and database tests against it.
#   ./bug-hunt.sh              the 7 bugs you can see from outside
#   ./bug-hunt.sh 05 11        only these
#   ./bug-hunt.sh --solution   with the model tests
# It uses its own ports (8090 and 56419), so your own dev server can keep running.
cd "$(dirname "$0")" || exit 2
export BASE_URL=http://localhost:8090 DB_URL=jdbc:postgresql://localhost:56419/postgres
shop=../pulseorder-spring-boot
mkdir -p build
extra=(); bugs=()
for arg in "$@"; do if [ "$arg" = "--solution" ]; then extra=(-Psolution); else bugs+=("$arg"); fi; done
[ ${#bugs[@]} -eq 0 ] && bugs=(02 03 04 05 06 08 11)

stop() {
  [ -n "$server" ] || return
  kill "$server" 2>/dev/null; wait "$server" 2>/dev/null; server=
  for _ in $(seq 60); do curl -s -o /dev/null "$BASE_URL" || break; sleep 0.5; done # until the port is free again
  sleep 1 # the database closes last
}
trap stop EXIT
start() { # $1 is empty for the correct app
  curl -s -o /dev/null "$BASE_URL" && { echo "Something already runs on port 8090. Stop it first."; exit 2; }
  (cd $shop && exec env SERVER_PORT=8090 PULSEORDER_DEV_DBPORT=56419 ./gradlew dev --console=plain ${1:+-Pbug=$1}) >build/server.log 2>&1 &
  server=$!
  curl -s -f -o /dev/null --retry 90 --retry-delay 1 --retry-all-errors "$BASE_URL/api/catalog" ||
    { echo "PulseOrder did not start. See build/server.log"; exit 2; }
}
run_tests() { ./gradlew apiTest --console=plain ${extra[@]+"${extra[@]}"} >build/bug-hunt.log 2>&1; }

echo "First the correct app: all tests must pass."
start ""
run_tests || { grep -E ' FAILED$|^e: ' build/bug-hunt.log | head; echo "Fix this first. Full output: build/bug-hunt.log"; exit 2; }
stop

caught=0
for bug in "${bugs[@]}"; do
  start "$bug"
  if run_tests; then echo "MISSED  bug $bug"
  elif name=$(grep -m1 -E ' > .* FAILED$' build/bug-hunt.log); then caught=$((caught + 1)); echo "CAUGHT  bug $bug   by: ${name% FAILED}"
  else echo "Bug $bug: the build broke. Full output: build/bug-hunt.log"; exit 2; fi
  stop
done
echo "$caught of ${#bugs[@]} bugs caught"
[ "$caught" -eq ${#bugs[@]} ]
