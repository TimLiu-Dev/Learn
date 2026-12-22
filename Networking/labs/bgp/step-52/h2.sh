#!/bin/bash
# h2: a host in its AS's public prefix.
set -e
ip addr add 203.0.113.100/24 dev eth1
ip link set eth1 up
ip route replace default via 203.0.113.1 dev eth1
