#!/bin/bash
# leaf4, Step 57: symmetric IRB, "traditional" device model from the FRR EVPN docs.
# Needs the kernel's VRF and VXLAN support (labs/preflight.sh checks both).
set -e
# 1. Tenant VRF, a Linux routing table of its own.
ip link add tenant1 type vrf table 1000
ip link set tenant1 up
# 2. L3VNI 50000: a bridge with only the VXLAN device in it. Its MAC is this leaf's
#    unique "router MAC" (RMAC), sent in EVPN routes; no IP address on it.
ip link add br50000 type bridge
ip link set br50000 master tenant1 addrgenmode none
ip link set br50000 addr aa:bb:cc:50:00:04
ip link add vni50000 type vxlan id 50000 local 10.255.1.4 dstport 4789 nolearning
ip link set vni50000 master br50000 addrgenmode none
ip link set vni50000 type bridge_slave neigh_suppress on learning off
# 3. L2VNI 200 with its SVI (br200) in the VRF. The SVI is the anycast gateway:
#    the same IP (10.10.200.1) and the same MAC on every leaf that has this subnet.
ip link add br200 type bridge
ip link set br200 master tenant1
ip link set br200 addr 00:00:5e:00:01:01
ip addr add 10.10.200.1/24 dev br200
ip link add vni200 type vxlan id 200 local 10.255.1.4 dstport 4789 nolearning
ip link set vni200 master br200 addrgenmode none
ip link set vni200 type bridge_slave neigh_suppress on learning off
ip link set eth3 master br200
ip link set eth3 up
ip link set vni200 up
ip link set br200 up
ip link set vni50000 up
ip link set br50000 up
