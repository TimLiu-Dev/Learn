#!/bin/bash
# r2: PE1 of provider AS65100. Linux side of an MPLS L3VPN PE:
#   - kernel MPLS: label table size + MPLS input on the core link (needs the VM's mpls_router and
#     mpls_iptunnel modules: 'sudo modprobe mpls_router mpls_iptunnel' in the VM, see preflight.sh)
#   - two VRF devices (Linux l3mdev): RED = table 10, BLUE = table 20
#   - eth1 (to CE r1) moves into RED; a dummy 'blue-lan' plays customer BLUE's LAN, with the
#     SAME prefix as RED site A (192.168.10.0/24). The VRFs keep them apart.
# Addresses of VRF ports are set here, after enslaving, rather than in r2.conf.
set -e
if sysctl -qw net.mpls.platform_labels=100000 && sysctl -qw net.mpls.conf.eth2.input=1; then
  echo "r2: kernel MPLS ok"
else
  echo "r2: kernel MPLS MISSING - run the VRF-lite variant (STEP=step-55-vrflite) instead" >&2
fi
for v in RED:10 BLUE:20; do
  name=${v%%:*}; table=${v##*:}
  ip link add "$name" type vrf table "$table"
  ip link set "$name" up
  # kernel VRF docs: an unreachable default with a huge metric stops lookups leaking to other tables
  ip route add table "$table" unreachable default metric 4278198272
done
ip link set eth1 master RED
ip addr add 10.0.12.1/31 dev eth1
ip link set eth1 up
ip link add blue-lan type dummy
ip link set blue-lan master BLUE
ip addr add 192.168.10.1/24 dev blue-lan
ip link set blue-lan up
