#!/bin/bash
# ch1: a VM in the cloud VPC.
set -e
ip addr add 10.2.0.100/24 dev eth1
ip link set eth1 up
ip route replace default via 10.2.0.1 dev eth1
