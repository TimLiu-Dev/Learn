#!/usr/bin/env bash
# Step 75 · remove the PrivateLink replica. Safe to run twice.
for ns in cons vpce prov; do
  pids=$(ip netns pids "$ns" 2>/dev/null || true)
  [ -n "$pids" ] && kill $pids 2>/dev/null || true
  ip netns del "$ns" 2>/dev/null || true
done
rm -rf /etc/netns/cons
echo "Step 75 lab removed."
