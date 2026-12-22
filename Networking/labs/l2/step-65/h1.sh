#!/bin/bash
# h1 (Step 65): an untagged PC in VLAN 10. Fixed MAC 02:00:00:00:10:11 so the
# port-security filters in the lesson can name it (02 = locally administered).
set -e
ip link set eth1 down
ip link set eth1 address 02:00:00:00:10:11
ip addr add 10.0.10.11/24 dev eth1
ip link set eth1 up
ip route replace default via 10.0.10.1 dev eth1
