#!/bin/bash
# branch (Step 60): base WireGuard tunnels A and B, plus a toy SD-WAN policy:
# nftables marks realtime traffic (branch-sdwan.nft), an ip rule sends marked packets to
# routing table 100, and /lab/sla-steer.sh keeps table 100 on the tunnel that meets the SLA.
# MTU 1420 = 1500 - 80 bytes of worst-case WireGuard overhead (outer IPv6 + UDP + WG header).
set -e
for t in a b; do
  ip link add wg-$t type wireguard
  wg setconf wg-$t /lab/branch-wg-$t.conf
done
ip addr add 169.254.10.1/30 dev wg-a
ip addr add 169.254.20.1/30 dev wg-b
ip link set wg-a mtu 1420 up
ip link set wg-b mtu 1420 up
nft -f /lab/branch-sdwan.nft
ip route replace default via 169.254.10.2 dev wg-a onlink table 100   # realtime starts on A
ip rule add fwmark 0x1 lookup 100 priority 100
