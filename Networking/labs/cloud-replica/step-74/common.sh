# Shared helpers for Step 74 (sourced, not run).
# vpc NS CIDR_PREFIX : a "VPC" namespace whose workload lives on loopback as 10.X.0.10/32
vpc() {
  ip netns add "$1"
  ip -n "$1" link set lo up
  ip -n "$1" addr add "$2.0.10/32" dev lo
  ip netns exec "$1" sysctl -qw net.ipv4.ip_forward=1
  ip netns exec "$1" sh -c 'for f in /proc/sys/net/ipv4/conf/*/rp_filter; do echo 0 > "$f"; done'
}
# link NS1 IF1 ADDR1/30 NS2 IF2 ADDR2/30
link() {
  ip link add "$2" type veth peer name "$5"
  ip link set "$2" netns "$1"
  ip link set "$5" netns "$4"
  ip -n "$1" addr add "$3" dev "$2"
  ip -n "$4" addr add "$6" dev "$5"
  ip -n "$1" link set "$2" up
  ip -n "$4" link set "$5" up
}
