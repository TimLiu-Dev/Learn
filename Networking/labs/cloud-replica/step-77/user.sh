#!/bin/bash
# user: an eyeball on the ISP's network.
set -e
ip addr add 203.0.113.100/24 dev eth1
ip link set eth1 up
ip route replace default via 203.0.113.1 dev eth1
