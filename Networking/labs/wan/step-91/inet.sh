#!/bin/bash
# inet (Step 91): the branch's WAN-A access circuit has a 1400-byte MTU.
set -e
ip link set eth1 mtu 1400
