#!/usr/bin/env bash
# Remove every namespace created by steps 71–73 (and kill processes started in them). Safe to run twice.
for ns in inet igw natgw pub-a app-a db-a vpc-rtr; do
  pids=$(ip netns pids "$ns" 2>/dev/null || true)
  [ -n "$pids" ] && kill $pids 2>/dev/null || true
  ip netns del "$ns" 2>/dev/null || true
done
echo "Cloud replica (steps 71–73) removed."
