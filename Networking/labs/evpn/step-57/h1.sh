#!/bin/bash
# h1: server on leaf1, subnet 10.10.100.0/24 (L2VNI 100); gateway = anycast 10.10.100.1.
set -e
ip addr add 10.10.100.11/24 dev eth1
ip link set eth1 up
ip route replace default via 10.10.100.1 dev eth1
