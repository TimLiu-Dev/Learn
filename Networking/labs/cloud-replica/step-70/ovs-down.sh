#!/usr/bin/env bash
# Step 70 · remove the OVS lab. Safe to run twice.
ovs-vsctl --if-exists del-br br0
ip netns del h1 2>/dev/null || true
ip netns del h2 2>/dev/null || true
echo "Step 70 lab removed."
