#!/usr/bin/env bash
# Step 71 · A one-AZ "VPC" built from Linux network namespaces.
#
#   pub-a  10.100.1.10  ─┐
#   app-a  10.100.10.10 ─┼─ vpc-rtr (the implicit VPC router: .1 in every subnet)
#   db-a   10.100.20.10 ─┘
#
# Each subnet is a Linux bridge inside vpc-rtr; the router owns .1 on it, exactly like AWS.
# Each subnet gets its own route table (policy routing on the ingress bridge),
# because in AWS a route table is associated with a SUBNET, not with an instance.
#
# Run inside the OrbStack Linux VM (setup: labs/README.md):
#   sudo ./vpc-up.sh      sudo ./vpc-down.sh
# Step 72 (labs/cloud-replica/step-72) adds the Internet, an IGW and a NAT gateway on top.
# Verified against docs (ip-netns(8), ip-rule(8), ip-route(8)) 2026-12; not yet run on your Mac.
set -euo pipefail

R=vpc-rtr
ip netns add "$R"
ip -n "$R" link set lo up
ip netns exec "$R" sysctl -qw net.ipv4.ip_forward=1

# subnet NAME BRIDGE ROUTER_CIDR
subnet() {
  ip -n "$R" link add "$2" type bridge
  ip -n "$R" addr add "$3" dev "$2"
  ip -n "$R" link set "$2" up
}
# host NETNS BRIDGE HOST_CIDR GATEWAY
host() {
  ip netns add "$1"
  ip link add "$1-0" type veth peer name "$1-p"
  ip link set "$1-0" netns "$1"
  ip link set "$1-p" netns "$R"
  ip -n "$1" link set "$1-0" name eth0
  ip -n "$1" addr add "$3" dev eth0
  ip -n "$1" link set lo up
  ip -n "$1" link set eth0 up
  ip -n "$1" route add default via "$4"        # every AWS instance's default gateway is subnet base + 1
  ip -n "$R" link set "$1-p" master "$2"
  ip -n "$R" link set "$1-p" up
}

subnet br-pub 10.100.1.1/24      # public subnet (AZ a)
subnet br-app 10.100.10.1/24     # private app subnet (AZ a)
subnet br-db  10.100.20.1/24     # isolated DB subnet (AZ a)
host pub-a br-pub 10.100.1.10/24  10.100.1.1
host app-a br-app 10.100.10.10/24 10.100.10.1
host db-a  br-db  10.100.20.10/24 10.100.20.1

# Route tables. Rule 100 is the VPC "local" route: anything inside 10.100.0.0/16 is delivered directly.
ip -n "$R" rule add pref 100 to 10.100.0.0/16 lookup main
# Then each subnet's own table, chosen by the bridge the packet arrived on.
ip -n "$R" rule add pref 200 iif br-pub lookup 101   # public route table
ip -n "$R" rule add pref 200 iif br-app lookup 102   # private route table
ip -n "$R" rule add pref 200 iif br-db  lookup 103   # isolated route table
# No Internet exists yet: every table ends in "unreachable". Step 72 replaces 101 and 102.
for t in 101 102 103; do ip -n "$R" route add unreachable default table "$t"; done

# Policy routing makes forwarding asymmetric-looking to rp_filter; the AWS router has no such check.
ip netns exec "$R" sh -c 'for f in /proc/sys/net/ipv4/conf/*/rp_filter; do echo 0 > "$f"; done'

echo "VPC 10.100.0.0/16 is up. Try:"
echo "  sudo ip netns exec db-a ping -c1 10.100.10.10   # local route: works"
echo "  sudo ip netns exec db-a ping -c1 198.51.100.80  # no route to the Internet"
echo "  sudo ip -n vpc-rtr rule; sudo ip -n vpc-rtr route show table 103"
