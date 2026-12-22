#!/usr/bin/env bash
# Step 74, part 1 fix · create the direct A<->C peering and point both route tables at it.
set -euo pipefail
ip link add pcx-ac type veth peer name pcx-ca
ip link set pcx-ac netns vpc-a
ip link set pcx-ca netns vpc-c
ip -n vpc-a addr add 172.16.13.1/30 dev pcx-ac
ip -n vpc-c addr add 172.16.13.2/30 dev pcx-ca
ip -n vpc-a link set pcx-ac up
ip -n vpc-c link set pcx-ca up
ip -n vpc-a route replace 10.3.0.0/16 via 172.16.13.2
ip -n vpc-c route replace 10.1.0.0/16 via 172.16.13.1
echo "Direct peering A<->C created (2 VPCs = 1 peering; 50 VPCs = 1,225)."
