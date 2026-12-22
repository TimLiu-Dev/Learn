#!/usr/bin/env bash
# Step 74, part 2 · a Transit Gateway with segmented route tables.
#   vpc-a (prod 10.1/16) ─att-a─┐
#   vpc-b (shared 10.2/16) ─att-b─ tgw   (three TGW route tables)
#   vpc-c (dev 10.3/16) ─att-c─┘
# ASSOCIATION = which TGW route table looks up packets ARRIVING from an attachment (ip rule iif …).
# PROPAGATION = which TGW route tables learn an attachment's CIDR (ip route … table N).
#   rt-prod (101): associated with att-a; has shared
#   rt-shared (102): associated with att-b; has prod and dev
#   rt-dev (103): associated with att-c; has shared
# Run part 1's ./down.sh first if it is up. sudo ./tgw-up.sh ; cleanup: sudo ./down.sh
# Verified against docs (ip-rule(8), ip-route(8)) 2026-12; not yet run on your Mac.
set -euo pipefail
cd "$(dirname "$0")"; source ./common.sh
vpc vpc-a 10.1; vpc vpc-b 10.2; vpc vpc-c 10.3
ip netns add tgw
ip -n tgw link set lo up
ip netns exec tgw sysctl -qw net.ipv4.ip_forward=1
link tgw att-a 100.64.1.1/30 vpc-a tgw0 100.64.1.2/30
link tgw att-b 100.64.2.1/30 vpc-b tgw0 100.64.2.2/30
link tgw att-c 100.64.3.1/30 vpc-c tgw0 100.64.3.2/30
ip netns exec tgw sh -c 'for f in /proc/sys/net/ipv4/conf/*/rp_filter; do echo 0 > "$f"; done'
# Each VPC route table: 10.0.0.0/8 -> tgw-…
ip -n vpc-a route add 10.0.0.0/8 via 100.64.1.1
ip -n vpc-b route add 10.0.0.0/8 via 100.64.2.1
ip -n vpc-c route add 10.0.0.0/8 via 100.64.3.1
# Associations
ip -n tgw rule add pref 200 iif att-a lookup 101
ip -n tgw rule add pref 200 iif att-b lookup 102
ip -n tgw rule add pref 200 iif att-c lookup 103
# Propagations
ip -n tgw route add 10.2.0.0/16 via 100.64.2.2 table 101     # shared -> rt-prod
ip -n tgw route add 10.1.0.0/16 via 100.64.1.2 table 102     # prod   -> rt-shared
ip -n tgw route add 10.3.0.0/16 via 100.64.3.2 table 102     # dev    -> rt-shared
ip -n tgw route add 10.2.0.0/16 via 100.64.2.2 table 103     # shared -> rt-dev
# No match in a TGW route table = dropped
for t in 101 102 103; do ip -n tgw route add unreachable default table "$t"; done
echo "TGW lab up. Try: sudo ip netns exec vpc-a ping -c1 -I 10.1.0.10 10.2.0.10   (prod -> shared: works)"
echo "                 sudo ip netns exec vpc-a ping -c1 -W1 -I 10.1.0.10 10.3.0.10 (prod -> dev: isolated)"
