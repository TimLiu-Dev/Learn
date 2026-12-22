#!/bin/bash
# h2: server on leaf2, subnet 10.10.100.0/24 (L2VNI 100); gateway = anycast 10.10.100.1.
set -e
ip addr add 10.10.100.12/24 dev eth1
ip link set eth1 up
ip route replace default via 10.10.100.1 dev eth1
