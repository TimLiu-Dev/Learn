#!/bin/bash
# h2: a PC on LAN-B behind r4.
set -e
ip addr add 10.0.20.100/24 dev eth1
ip link set eth1 up
ip route replace default via 10.0.20.1 dev eth1
