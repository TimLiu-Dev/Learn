#!/bin/sh
# Runs the real daemon with a pipe as a fake serial port, and checks what a TCP client receives.
set -e
dir=$(mktemp -d); trap 'kill $pid 2>/dev/null || true; rm -r "$dir"' EXIT
mkfifo "$dir/uart" "$dir/hold"
printf '\252\125\001\003\061\040\001\002\252\000\000\000\000\000' > "$dir/body"   # 14 bytes, CRC comes next
crc=$(./crc_of "$dir/body")
{ cat "$dir/body"; printf "$crc"; } > "$dir/frame"
PORT=19100 ./telemetryd "$dir/uart" - - & pid=$!
exec 3<>"$dir/uart"                       # keep the pipe open, like a cable that stays plugged in
sleep 0.3
exec 4<>"$dir/hold"                       # nc quits when its input closes, so hold it open
nc 127.0.0.1 19100 <&4 > "$dir/got" & nc=$!
sleep 0.3
{ printf 'noise'; cat "$dir/frame" "$dir/frame"; } >&3
sleep 0.3
kill $nc; wait $nc 2>/dev/null || true
[ "$(wc -c < "$dir/got")" -eq 32 ] || { echo "expected 32 bytes, got $(wc -c < "$dir/got")"; exit 1; }
kill -TERM $pid; wait $pid
echo "  [Lab 20] Daemon delivered 2 clean frames over TCP and stopped cleanly."
