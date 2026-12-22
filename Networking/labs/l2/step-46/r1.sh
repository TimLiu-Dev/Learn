#!/bin/bash
# r1 (Step 46): only the physical trunk port is up. No VLAN subinterfaces yet, so
# nothing routes between VLAN 10 and VLAN 20. Step 47 has you build them by hand;
# base/r1.sh is the answer key.
set -e
ip link set eth1 up
sysctl -qw net.ipv4.ip_forward=1 || true
