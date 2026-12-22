#!/bin/bash
# h1: a host in its AS's public prefix.
set -e
ip addr add 198.51.100.100/24 dev eth1
ip link set eth1 up
ip route replace default via 198.51.100.1 dev eth1
