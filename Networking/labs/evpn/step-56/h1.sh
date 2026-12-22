#!/bin/bash
# h1: a server on leaf1; all four hosts share one subnet stretched by VNI 100 (static VXLAN in Step 56).
set -e
ip addr add 10.10.100.11/24 dev eth1
ip link set eth1 up
