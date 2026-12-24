#!/usr/bin/env bash
# A private PostgreSQL server for the practice track.
# All of its data lives in practice/.data. Listens on localhost only, without a password.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"
DATA="$PWD/.data"
export PGHOST=localhost PGPORT=5440 PGUSER=postgres PGDATABASE=lab

bin() { # bin <major version> -> folder with that version's programs
  local dir
  dir="$(brew --prefix "postgresql@$1" 2>/dev/null)/bin"
  if [ ! -x "$dir/initdb" ]; then
    echo "PostgreSQL $1 is not installed. Run: brew install postgresql@$1" >&2
    return 1
  fi
  echo "$dir"
}

usage() {
  cat <<TXT
./db.sh setup        create the server and load the sample data (about a minute)
./db.sh start|stop   start the main server, or stop every practice server
./db.sh status       show which practice servers are running
./db.sh psql         open a SQL prompt (run it in two terminals when asked)
eval "\$(./db.sh env)"  use psql, pg_basebackup and friends directly in this terminal
./db.sh load 60      send steady traffic for 60 seconds, printing latency every second
./db.sh race FILE    run a transfer script from 20 connections at once, then audit the money
./db.sh check N      check practice N
./db.sh reset        delete all practice data
TXT
}

start() {
  "$BIN/pg_ctl" -D "$DATA/main" -l "$DATA/main.log" -w start >/dev/null
  echo "Server is running on port $PGPORT."
}

cmd="${1:-help}"
case "$cmd" in
  setup | start | psql | env | load | race | check) BIN="$(bin 19)" ;;
esac

case "$cmd" in
  setup)
    if [ -d "$DATA/main" ]; then
      echo "Already set up. Use ./db.sh start, or ./db.sh reset to begin again."
      exit 0
    fi
    mkdir -p "$DATA/archive"
    "$BIN/initdb" -D "$DATA/main" -U postgres --auth=trust --encoding=UTF8 --locale=C >/dev/null
    cat >> "$DATA/main/postgresql.conf" <<CONF

# --- practice settings ---
port = $PGPORT
listen_addresses = 'localhost'
unix_socket_directories = ''
shared_preload_libraries = 'pg_stat_statements'
archive_mode = on
archive_command = 'test ! -f "$DATA/archive/%f" && cp "%p" "$DATA/archive/%f"'
CONF
    start
    "$BIN/createdb" lab
    "$BIN/psql" -Xq -v ON_ERROR_STOP=1 -f sql/seed.sql
    echo "Sample data loaded. Next: ./db.sh psql"
    ;;
  start) start ;;
  stop)
    for pidfile in "$DATA"/*/postmaster.pid; do
      [ -e "$pidfile" ] || continue
      dir="$(dirname "$pidfile")"
      "$(bin "$(cat "$dir/PG_VERSION")")/pg_ctl" -D "$dir" -m fast -w stop
    done
    ;;
  status)
    for dir in "$DATA"/*/; do
      [ -f "$dir/PG_VERSION" ] || continue
      state=stopped
      [ -e "$dir/postmaster.pid" ] && state="running on port $(sed -n 4p "$dir/postmaster.pid")"
      echo "$(basename "$dir") (version $(cat "$dir/PG_VERSION")): $state"
    done
    ;;
  psql) exec "$BIN/psql" "${@:2}" ;;
  env)
    echo "export PATH=\"$BIN:\$PATH\" PGHOST=$PGHOST PGPORT=$PGPORT PGUSER=$PGUSER PGDATABASE=$PGDATABASE LAB_DATA=\"$DATA\""
    ;;
  load) "$BIN/pgbench" -n -f sql/load.sql -c 8 -j 2 -P 1 -T "${2:-60}" ;;
  race)
    file="${2:?Usage: ./db.sh race sql/p4-transfer.sql}"
    "$BIN/psql" -Xq -v ON_ERROR_STOP=1 -f sql/p4-reset.sql
    "$BIN/pgbench" -n -f "$file" -c 20 -j 4 -t 100 | grep -E 'processed|failed|deadlock' || true
    "$BIN/psql" -Xq -f sql/check-4.sql -At -F ' | '
    ;;
  check)
    n="${2:?Usage: ./db.sh check N}"
    port=$PGPORT db=$PGDATABASE
    case "$n" in 6) port=5442 ;; 8) port=5443 db=postgres ;; esac
    out="$("$BIN/psql" -XAtq -F ' | ' -p "$port" -d "$db" -f "sql/check-$n.sql" 2>&1 || true)"
    echo "$out"
    if grep -q '^PASS' <<<"$out" && ! grep -qE '^FAIL|ERROR|FATAL|error:' <<<"$out"; then
      echo "Practice $n is done."
    else
      echo "Not finished yet."
      exit 1
    fi
    ;;
  reset)
    read -r -p "Delete everything in $DATA? [y/N] " answer
    if [ "$answer" = y ]; then
      "$0" stop
      rm -rf "$DATA"
      echo "Deleted. Run ./db.sh setup to begin again."
    fi
    ;;
  *) usage ;;
esac
