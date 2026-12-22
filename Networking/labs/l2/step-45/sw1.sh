#!/bin/bash
# sw1 (Step 45): a plain learning switch. One Linux bridge, NO VLANs yet (vlan_filtering 0),
# so every port is in the same broadcast domain. Kernel STP (802.1D) stays on because the
# three switches form a loop; sw1 has priority 4096 so it becomes the root bridge.
# MAC ageing is the 300 s default (ip -d link show br0 prints it in centiseconds: ageing_time 30000).
set -e
ip link add br0 type bridge stp_state 1 priority 4096
for port in eth1 eth2 eth3 eth4 eth5; do
  ip link set "$port" master br0
  ip link set "$port" up
done
ip link set br0 up
