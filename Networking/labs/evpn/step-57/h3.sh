#!/bin/bash
# h3: server on leaf3, subnet 10.10.200.0/24 (L2VNI 200); gateway = anycast 10.10.200.1.
set -e
ip addr add 10.10.200.13/24 dev eth1
ip link set eth1 up
ip route replace default via 10.10.200.1 dev eth1
