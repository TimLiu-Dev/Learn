#!/bin/bash
# Step 65 answer key: hand-built DHCP snooping, DAI, IP source guard and RA guard
# on sw1's access port eth4 (h1, VLAN 10, 10.0.10.11, 02:00:00:00:10:11).
# Run from the VM:  docker exec clab-l2-sw1 bash /lab/l2-guard.sh
# Undo:             docker exec clab-l2-sw1 tc qdisc del dev eth4 clsact
# A real switch builds the same per-port filters itself from its DHCP snooping table.
set -e
P=eth4 IP=10.0.10.11 MAC=02:00:00:00:10:11
tc qdisc replace dev "$P" clsact
# DHCP snooping: replies from a DHCP server (UDP source port 67) never come from an access port.
tc filter add dev "$P" ingress pref 5 protocol ip flower ip_proto udp src_port 67 action drop
# RA guard: hosts don't send IPv6 Router Advertisements (ICMPv6 type 134).
tc filter add dev "$P" ingress pref 6 protocol ipv6 flower ip_proto icmpv6 type 134 action drop
# Dynamic ARP inspection: only ARP that tells the truth about this port's binding.
tc filter add dev "$P" ingress pref 10 protocol arp flower arp_sip "$IP" arp_sha "$MAC" action pass
tc filter add dev "$P" ingress pref 20 protocol arp flower action drop
# IP source guard: only the bound source address may send IPv4.
tc filter add dev "$P" ingress pref 30 protocol ip flower src_ip "$IP" action pass
tc filter add dev "$P" ingress pref 40 protocol ip flower action drop
tc -s filter show dev "$P" ingress
