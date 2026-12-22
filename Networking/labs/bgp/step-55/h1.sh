#!/bin/bash
# h1: customer RED, site A (behind CE r1). Private addressing: overlaps customer BLUE on purpose.
set -e
ip addr add 192.168.10.100/24 dev eth1
ip link set eth1 up
ip route replace default via 192.168.10.1 dev eth1
