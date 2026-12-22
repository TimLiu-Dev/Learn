#!/bin/bash
# h2 (Step 65): an untagged PC in VLAN 20. Fixed MAC 02:00:00:00:20:12 so the
# port-security filters in the lesson can name it (02 = locally administered).
set -e
ip link set eth1 down
ip link set eth1 address 02:00:00:00:20:12
ip addr add 10.0.20.12/24 dev eth1
ip link set eth1 up
ip route replace default via 10.0.20.1 dev eth1
