#!/bin/bash
# sw1: a dumb Layer-2 switch for LAN-A, made from a Linux bridge.
set -e
ip link add br0 type bridge
for port in eth1 eth2 eth3; do
  ip link set "$port" master br0
  ip link set "$port" up
done
ip link set br0 up
