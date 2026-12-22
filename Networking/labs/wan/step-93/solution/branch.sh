#!/bin/bash
# branch (Step 93 solution): WireGuard tunnels A and B as in base/, plus MSS clamping.
set -e
for t in a b; do
  ip link add wg-$t type wireguard
  wg setconf wg-$t /lab/branch-wg-$t.conf
done
ip addr add 169.254.10.1/30 dev wg-a
ip addr add 169.254.20.1/30 dev wg-b
ip link set wg-a mtu 1420 up
ip link set wg-b mtu 1420 up
nft -f /lab/branch.nft
