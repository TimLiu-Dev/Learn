#!/bin/bash
# r1 (Step 50): the macvlan that FRR's vrrpd uses for VRID 10 on eth1 (docs.frrouting.org/en/latest/vrrp.html).
# - mode bridge (private mode does not work), MAC 00:00:5e:00:01:<VRID in hex>
# - the virtual IP lives on the macvlan, never on the parent eth1 (which keeps its own 10.0.10.2)
# vrrpd keeps the macvlan protodown while this router is Backup, so only the Master answers for 10.0.10.1.
set -e
ip link add vrrp4-eth1 link eth1 addrgenmode random type macvlan mode bridge
ip link set dev vrrp4-eth1 address 00:00:5e:00:01:0a
ip addr add 10.0.10.1/24 dev vrrp4-eth1
ip link set dev vrrp4-eth1 up
# Kernel settings (lab safety):
# - eth1 must not answer ARP for the virtual IP with its own MAC (arp_ignore=1: answer only
#   for addresses on the receiving interface); the macvlan answers with the virtual MAC.
# - ignore the connected route of a protodown (Backup) macvlan (FRR VRRP docs, troubleshooting).
# - packets from h1 arrive on the macvlan, so loose/no reverse-path filtering.
sysctl -qw net.ipv4.conf.eth1.arp_ignore=1 net.ipv4.conf.eth1.arp_announce=2   net.ipv4.conf.all.ignore_routes_with_linkdown=1   net.ipv4.conf.all.rp_filter=0 net.ipv4.conf.vrrp4-eth1.rp_filter=0 || true
# FRR may have read its config before this macvlan existed: wait for vrrpd, then restart VRID 10.
for i in $(seq 1 30); do vtysh -c 'show vrrp' >/dev/null 2>&1 && break; sleep 1; done
vtysh -c 'configure terminal' -c 'interface eth1' -c 'vrrp 10 shutdown' -c 'no vrrp 10 shutdown' || true
