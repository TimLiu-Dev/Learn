#!/bin/bash
# leaf3, Step 56: static VXLAN (RFC 7348 "flood and learn"), no control plane.
# - dstport 4789: without it Linux uses its old default 8472 and the other VTEPs never see you.
# - learning (the default): the VXLAN device learns "inner source MAC -> outer source IP"
#   from every packet it decapsulates, and the bridge learns MACs on vni100 like on any port.
# - the all-zeros FDB entries are the head-end (ingress) replication list: a frame for an
#   unknown, broadcast or multicast MAC is copied once to every VTEP listed here.
set -e
ip link add br100 type bridge
ip link add vni100 type vxlan id 100 local 10.255.1.3 dstport 4789
ip link set vni100 master br100 addrgenmode none
ip link set eth3 master br100
for vtep in 10.255.1.1 10.255.1.2 10.255.1.4; do
  bridge fdb append 00:00:00:00:00:00 dev vni100 dst "$vtep"
done
ip link set eth3 up
ip link set vni100 up
ip link set br100 up
