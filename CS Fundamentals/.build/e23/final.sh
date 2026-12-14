#!/bin/bash
# The final exercise's transcript: colstore (Kotlin) against sqlite3 on the same 2M-row CSV.
# Usage: final.sh <colstore.jar> <workdir>   (capture.sh calls it). Prints what it runs, like a terminal.
set -u
J="$1"; W="$2"; cd "$W"
R=1793685600000; T=1793707199999          # day 3 of November 2026, 06:00 to 12:00 UTC
cs() { echo "\$ colstore $*"; java -cp "$J" ColStoreKt "$@"; }
cs gen events.csv 2000000
cs load events.csv events.cst
cs query events.cst country
cs query events.cst event_type $R $T
echo '$ sqlite3 events.db   # same CSV, same queries'
rm -f events.db
/usr/bin/sqlite3 events.db <<SQL
CREATE TABLE events(ts INTEGER, user_id INTEGER, country TEXT, event_type TEXT, amount INTEGER);
.import --csv --skip 1 events.csv events
.timer on
SELECT country, COUNT(*), SUM(amount) FROM events GROUP BY country ORDER BY country;
SELECT event_type, COUNT(*), SUM(amount) FROM events WHERE ts BETWEEN $R AND $T GROUP BY event_type ORDER BY event_type;
.timer off
CREATE INDEX events_ts ON events(ts);
.timer on
SELECT event_type, COUNT(*), SUM(amount) FROM events WHERE ts BETWEEN $R AND $T GROUP BY event_type ORDER BY event_type;
SQL
echo "\$ ls -l events.csv events.cst events.db"
ls -l events.csv events.cst events.db | awk '{print $5, $9}'
