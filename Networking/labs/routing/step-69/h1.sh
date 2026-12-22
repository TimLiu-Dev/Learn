#!/bin/bash
# h1: a PC on LAN-A. Its default gateway is r1 (10.0.10.2) in base/;
# the FHRP step moves it to a virtual IP shared by r1 and r2.
set -e
ip addr add 10.0.10.100/24 dev eth1
ip link set eth1 up
ip route replace default via 10.0.10.2 dev eth1
