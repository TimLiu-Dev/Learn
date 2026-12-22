#!/bin/bash
# r3: PE2, VRF-lite variant (no MPLS needed, only the kernel's VRF and 802.1Q support).
# Each VRF gets its own VLAN subinterface on the core link to r2 and its own BGP session:
#   RED  = table 10: eth3 (to CE r4) + eth2.10   BLUE = table 20: blue-lan + eth2.20
# Both subinterfaces use 10.0.23.1/31 on purpose: overlapping addresses are fine in separate VRFs.
set -e
for v in RED:10 BLUE:20; do
  name=${v%%:*}; table=${v##*:}
  ip link add "$name" type vrf table "$table"
  ip link set "$name" up
  ip route add table "$table" unreachable default metric 4278198272
  ip link add link eth2 name "eth2.$table" type vlan id "$table"
  ip link set "eth2.$table" master "$name"
  ip addr add 10.0.23.1/31 dev "eth2.$table"
  ip link set "eth2.$table" up
done
ip link set eth2 up
ip link set eth3 master RED
ip addr add 10.0.34.0/31 dev eth3
ip link set eth3 up
ip link add blue-lan type dummy
ip link set blue-lan master BLUE
ip addr add 192.168.20.1/24 dev blue-lan
ip link set blue-lan up
