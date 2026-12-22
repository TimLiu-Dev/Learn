#!/bin/bash
# h1 (Step 50): its default gateway is now the VRRP virtual IP shared by r1 and r2.
set -e
ip addr add 10.0.10.100/24 dev eth1
ip link set eth1 up
ip route replace default via 10.0.10.1 dev eth1
