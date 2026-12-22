#!/bin/bash
# branch (Step 91): no WireGuard tunnels. WAN-A's MTU is 1400 on both ends of the link
# (here and on inet eth1), so any packet bigger than 1400 bytes can't cross it.
# Both ends must agree: a veth silently drops frames larger than the receiver's MTU.
set -e
ip link set eth2 mtu 1400
