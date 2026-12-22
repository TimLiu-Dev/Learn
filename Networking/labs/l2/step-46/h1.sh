#!/bin/bash
# h1: an untagged PC; the switch port decides its VLAN.
set -e
ip addr add 10.0.10.11/24 dev eth1
ip link set eth1 up
ip route replace default via 10.0.10.1 dev eth1
