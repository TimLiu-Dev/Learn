#!/bin/bash
# leaf1: VTEP plumbing for L2VNI 100, "traditional" model from the FRR EVPN docs:
# one VXLAN device per VNI, enslaved to a bridge together with the host-facing port.
# learning off: remote MACs come from BGP EVPN (type-2 routes), not from flooding.
# (ARP suppression, neigh_suppress on, needs SVIs on the bridge; that's the EVPN step.)
set -e
ip link add br100 type bridge
ip link add vni100 type vxlan id 100 local 10.255.1.1 dstport 4789 nolearning
ip link set vni100 master br100 addrgenmode none
ip link set vni100 type bridge_slave learning off
ip link set eth3 master br100
ip link set eth3 up
ip link set vni100 up
ip link set br100 up
