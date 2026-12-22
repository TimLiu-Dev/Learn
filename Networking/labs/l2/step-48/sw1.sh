#!/bin/bash
# sw1 (Step 48, EtherChannel variant): like base/, but the two parallel links to sw2
# (eth1, eth2) are bundled into bond0 with LACP (IEEE 802.1AX; the kernel still calls the
# mode "802.3ad"). STP then sees ONE port toward sw2 instead of two, so neither sw1-sw2 link is
# blocked. (The sw1-sw2-sw3 triangle is still a loop, so one end of sw2-sw3 still blocks.)
# On Cisco IOS: channel-group 1 mode active on both members -> interface Port-channel1.
set -e
ip link add br0 type bridge vlan_filtering 1 stp_state 1 priority 4096
ip link add bond0 type bond mode 802.3ad miimon 100 lacp_rate fast xmit_hash_policy layer3+4
for p in eth1 eth2; do                # members must be down before they join a bond
  ip link set "$p" down
  ip link set "$p" master bond0
done
ip link set bond0 up
for port in bond0 eth3 eth5 eth4; do
  ip link set "$port" master br0
  ip link set "$port" up
done
for port in bond0 eth3 eth5; do       # trunks
  bridge vlan add dev "$port" vid 10
  bridge vlan add dev "$port" vid 20
done
bridge vlan del dev eth4 vid 1        # access port, VLAN 10
bridge vlan add dev eth4 vid 10 pvid untagged
ip link set br0 up
