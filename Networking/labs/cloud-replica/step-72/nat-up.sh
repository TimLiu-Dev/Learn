#!/usr/bin/env bash
# Step 72 · Add "the Internet", an Internet Gateway (IGW) and a NAT gateway to the Step 71 VPC.
# Run labs/cloud-replica/step-71/vpc-up.sh first.
#
#  inet (203.0.113.1, website 198.51.100.80)
#    │ 203.0.113.0/24
#  igw  — 1:1 NAT: 10.100.1.10 <-> EIP 203.0.113.10 (pub-a), 10.100.1.20 <-> EIP 203.0.113.20 (natgw)
#    │ 100.64.0.0/30
#  vpc-rtr ── br-pub: pub-a 10.100.1.10, natgw 10.100.1.20
#          ── br-app: app-a 10.100.10.10   (route table 102: 0.0.0.0/0 -> natgw)
#          ── br-db : db-a  10.100.20.10   (route table 103: no default route)
#
# This mirrors how AWS really does it: an instance never holds its public IPv4; the IGW translates
# private <-> public 1:1. A NAT gateway SNATs many private hosts to ITS private IP (PAT),
# and the IGW then maps that to the NAT gateway's Elastic IP.
#
# sudo ./nat-up.sh     (cleanup: sudo ../step-71/vpc-down.sh)
# Verified against docs (nft(8), wiki.nftables.org NAT pages, ip-netns(8)) 2026-12; not yet run on your Mac.
set -euo pipefail
R=vpc-rtr
noredirect_norpf() {  # NS: a router that forwards back out the same interface must not send ICMP redirects
  ip netns exec "$1" sh -c '
    for f in /proc/sys/net/ipv4/conf/*/rp_filter;     do echo 0 > "$f"; done
    for f in /proc/sys/net/ipv4/conf/*/send_redirects; do echo 0 > "$f"; done'
}

# --- The Internet: one router-ish namespace with a "website" on loopback ---
ip netns add inet
ip -n inet link set lo up
ip -n inet addr add 198.51.100.80/32 dev lo

# --- Internet Gateway ---
ip netns add igw
ip -n igw link set lo up
ip netns exec igw sysctl -qw net.ipv4.ip_forward=1
ip link add igw-out type veth peer name inet0
ip link set igw-out netns igw
ip link set inet0 netns inet
ip -n inet addr add 203.0.113.1/24 dev inet0
ip -n inet link set inet0 up
ip -n igw addr add 203.0.113.2/24 dev igw-out
ip -n igw addr add 203.0.113.10/24 dev igw-out    # EIP of pub-a   (lets igw answer ARP for it)
ip -n igw addr add 203.0.113.20/24 dev igw-out    # EIP of the NAT gateway
ip -n igw link set igw-out up
ip -n igw route add default via 203.0.113.1

ip link add igw-in type veth peer name r-igw
ip link set igw-in netns igw
ip link set r-igw netns "$R"
ip -n igw addr add 100.64.0.1/30 dev igw-in
ip -n igw link set igw-in up
ip -n "$R" addr add 100.64.0.2/30 dev r-igw
ip -n "$R" link set r-igw up
ip -n igw route add 10.100.0.0/16 via 100.64.0.2

ip netns exec igw nft -f - <<'EOF'
table ip igw {
  chain pre {
    type nat hook prerouting priority dstnat; policy accept;
    ip daddr 203.0.113.10 counter dnat to 10.100.1.10
    ip daddr 203.0.113.20 counter dnat to 10.100.1.20
  }
  chain fwd {
    type filter hook forward priority filter; policy accept;
    # A private IP with no public IP mapping cannot use the IGW (AWS drops it too).
    iifname "igw-in" ip saddr != { 10.100.1.10, 10.100.1.20 } counter drop
  }
  chain post {
    type nat hook postrouting priority srcnat; policy accept;
    ip saddr 10.100.1.10 counter snat to 203.0.113.10
    ip saddr 10.100.1.20 counter snat to 203.0.113.20
  }
}
EOF

# --- NAT gateway: a host in the PUBLIC subnet that masquerades for the private subnets ---
ip netns add natgw
ip link add natgw-0 type veth peer name natgw-p
ip link set natgw-0 netns natgw
ip link set natgw-p netns "$R"
ip -n natgw link set natgw-0 name eth0
ip -n natgw addr add 10.100.1.20/24 dev eth0
ip -n natgw link set lo up
ip -n natgw link set eth0 up
ip -n natgw route add default via 10.100.1.1
ip -n "$R" link set natgw-p master br-pub
ip -n "$R" link set natgw-p up
ip netns exec natgw sysctl -qw net.ipv4.ip_forward=1
ip netns exec natgw nft -f - <<'EOF'
table ip natgw {
  chain post {
    type nat hook postrouting priority srcnat; policy accept;
    # PAT: every private source becomes 10.100.1.20 with a fresh source port
    oifname "eth0" ip saddr 10.100.0.0/16 ip saddr != 10.100.1.20 counter masquerade
  }
  chain in {
    type filter hook input priority filter; policy accept;
    # A NAT gateway never accepts connections that start on the Internet side.
    ip saddr != 10.100.0.0/16 ct state new counter drop
  }
}
EOF

# --- Route tables: public -> IGW, private -> NAT gateway, isolated unchanged ---
ip -n "$R" route replace default via 100.64.0.1 dev r-igw table 101
ip -n "$R" route replace default via 10.100.1.20 dev br-pub table 102

for ns in "$R" igw natgw; do noredirect_norpf "$ns"; done

echo "Internet, IGW and NAT gateway are up. Try (see the Step 72 lesson for expected output):"
echo "  sudo ip netns exec pub-a ping -c1 198.51.100.80   # via IGW, seen as 203.0.113.10"
echo "  sudo ip netns exec app-a ping -c1 198.51.100.80   # via NAT GW, seen as 203.0.113.20"
echo "  sudo ip netns exec db-a  ping -c1 198.51.100.80   # isolated: Destination Net Unreachable"
