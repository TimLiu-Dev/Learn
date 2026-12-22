#!/bin/bash
# vpc: an instance in the VPC.
set -e
ip addr add 10.100.0.100/24 dev eth1
ip link set eth1 up
ip route replace default via 10.100.0.1 dev eth1
