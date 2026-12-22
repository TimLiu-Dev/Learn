#!/bin/bash
# sw3 (Steps 46-47, same as base): an 802.1Q switch made from one VLAN-aware Linux bridge with kernel STP (802.1D).
# Trunks carry VLANs 10 and 20 tagged (plus VLAN 1 untagged, the native VLAN);
# access ports carry one VLAN untagged. Cisco IOS equivalents are in labs/l2/README.md.
set -e
ip link add br0 type bridge vlan_filtering 1 stp_state 1 priority 32768
for port in eth1 eth2 eth3 eth4; do
  ip link set "$port" master br0
  ip link set "$port" up
done
for port in eth1 eth2; do      # trunks
  bridge vlan add dev "$port" vid 10
  bridge vlan add dev "$port" vid 20
done
bridge vlan del dev eth3 vid 1                  # access port, VLAN 10
bridge vlan add dev eth3 vid 10 pvid untagged
bridge vlan del dev eth4 vid 1                  # access port, VLAN 20
bridge vlan add dev eth4 vid 20 pvid untagged
ip link set br0 up
