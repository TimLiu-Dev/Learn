#!/bin/bash
# bh1: a PC in the branch office.
set -e
ip addr add 10.1.0.100/24 dev eth1
ip link set eth1 up
ip route replace default via 10.1.0.1 dev eth1
