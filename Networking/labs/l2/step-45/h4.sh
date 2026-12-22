#!/bin/bash
# h4 (Step 45): one flat LAN 10.0.0.0/24, no gateway needed.
set -e
ip addr add 10.0.0.14/24 dev eth1
ip link set eth1 up
