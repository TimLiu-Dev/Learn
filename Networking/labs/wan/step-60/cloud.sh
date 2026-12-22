#!/bin/bash
# cloud: WireGuard tunnels A and B (wg(8): "ip link add ... type wireguard" + "wg setconf").
# MTU 1420 = 1500 - 80 bytes of worst-case WireGuard overhead (outer IPv6 + UDP + WG header).
set -e
for t in a b; do
  ip link add wg-$t type wireguard
  wg setconf wg-$t /lab/cloud-wg-$t.conf
done
ip addr add 169.254.10.2/30 dev wg-a
ip addr add 169.254.20.2/30 dev wg-b
ip link set wg-a mtu 1420 up
ip link set wg-b mtu 1420 up
nft -f /lab/cloud.nft                       # stateful firewall (see cloud.nft)
# Step 60: steering makes paths asymmetric (branch->cloud on B, cloud->branch on A).
# Loose reverse-path filtering accepts a packet if ANY route leads back to its source.
sysctl -w net.ipv4.conf.all.rp_filter=2 net.ipv4.conf.default.rp_filter=2 > /dev/null
