#!/usr/bin/env bash
# Checks that the OrbStack VM's kernel has every feature the Part 2 labs use.
# Run inside the OrbStack Linux machine (see labs/README.md §2):
#   sudo bash "$COURSE/labs/preflight.sh"
# It works in a throwaway network namespace and deletes it at the end,
# so it never touches the VM's own interfaces.
# Needs: iproute2, nftables (apt install iproute2 nftables).

if [ "$(id -u)" -ne 0 ]; then echo "run me with sudo"; exit 1; fi

NS="preflight$$"
ip netns add "$NS" || { echo "MISSING network namespaces (ip netns add failed)"; exit 1; }
trap 'ip netns del "$NS" 2>/dev/null' EXIT
run() { ip netns exec "$NS" "$@" >/dev/null 2>&1; }
check() { local name="$1"; shift; if run "$@"; then echo "ok       $name"; else echo "MISSING  $name"; fi; }

echo "kernel $(uname -r) on $(uname -m)"
check "veth pair"                      ip link add pa type veth peer name pb
check "Linux bridge + VLAN filtering"  ip link add br0 type bridge vlan_filtering 1 stp_state 1
check "802.1Q VLAN subinterface"       ip link add link pa name pa.10 type vlan id 10
check "bonding / LACP (802.3ad)"       ip link add bond0 type bond mode 802.3ad
check "VXLAN"                          ip link add vx100 type vxlan id 100 dstport 4789 local 192.0.2.1 nolearning
check "VRF"                            ip link add vrf-a type vrf table 10
check "macvlan (FRR VRRP)"             ip link add mv0 link pa type macvlan mode bridge
check "dummy"                          ip link add dum0 type dummy
check "GRE tunnel"                     ip link add gre1 type gre local 192.0.2.1 remote 192.0.2.2
check "WireGuard"                      ip link add wg0 type wireguard
check "IPsec XFRM (strongSwan)"        ip xfrm state list
# MPLS modules are often present but not loaded yet; load them (Step 55 does the same).
modprobe mpls_router mpls_iptunnel 2>/dev/null
check "MPLS forwarding (L3VPN)"        sysctl -w net.mpls.platform_labels=1000
check "MPLS IP tunnel (L3VPN push)"    test -e /sys/module/mpls_iptunnel
check "IPv6 enabled"                   test "$(ip netns exec "$NS" cat /proc/sys/net/ipv6/conf/all/disable_ipv6)" = 0
check "IPv4 multicast routing (PIM)"   test -e /proc/net/ip_mr_vif
check "netem (tc delay/loss)"          tc qdisc add dev pa root netem delay 10ms loss 1%
check "nftables (inet family)"         nft add table inet preflight
check "nftables base chain (hook)"    nft add chain inet preflight c '{ type filter hook prerouting priority -301; }'
echo "done. Any MISSING line: tell your teacher which one."
