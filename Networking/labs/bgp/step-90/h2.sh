#!/bin/bash
# h2 (Step 90): the edge facility's authoritative DNS server for the lab zone, plus a web
# server (the network-multitool image already runs nginx on port 80).
# DNS: dnsmasq answers on the anycast address 192.0.2.53 with one record,
#   www.fb.lab -> 203.0.113.100, TTL 60 s. No upstream resolvers (--no-resolv).
set -e
ip addr add 203.0.113.100/24 dev eth1
ip link set eth1 up
ip route replace default via 203.0.113.1 dev eth1
ip addr add 192.0.2.53/32 dev lo
dnsmasq --listen-address=192.0.2.53 --bind-interfaces --no-resolv --no-hosts \
        --host-record=www.fb.lab,203.0.113.100 --local-ttl=60 \
        --log-queries --log-facility=/tmp/dnsmasq.log
