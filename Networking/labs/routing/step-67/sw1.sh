#!/bin/bash
# sw1 (Step 67): the LAN-A Linux bridge with IGMP snooping on and its own querier off,
# so r1 (lowest IP on LAN-A) is the IGMP querier and the bridge only listens.
# Cisco IOS: 'ip igmp snooping' (on by default), 'show ip igmp snooping groups'.
set -e
ip link add br0 type bridge mcast_snooping 1 mcast_querier 0
for port in eth1 eth2 eth3; do
  ip link set "$port" master br0
  ip link set "$port" up
done
ip link set br0 up
