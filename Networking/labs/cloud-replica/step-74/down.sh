#!/usr/bin/env bash
# Step 74 · remove both parts. Safe to run twice.
for ns in vpc-a vpc-b vpc-c tgw; do ip netns del "$ns" 2>/dev/null || true; done
echo "Step 74 lab removed."
