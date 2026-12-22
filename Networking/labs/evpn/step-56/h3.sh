#!/bin/bash
# h3: a server on leaf3; all four hosts share one subnet stretched by VNI 100 (static VXLAN in Step 56).
set -e
ip addr add 10.10.100.13/24 dev eth1
ip link set eth1 up
