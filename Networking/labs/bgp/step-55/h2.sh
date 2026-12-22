#!/bin/bash
# h2: customer RED, site B (behind CE r4).
set -e
ip addr add 192.168.20.100/24 dev eth1
ip link set eth1 up
ip route replace default via 192.168.20.1 dev eth1
