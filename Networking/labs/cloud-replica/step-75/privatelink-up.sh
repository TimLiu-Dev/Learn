#!/usr/bin/env bash
# Step 75 · PrivateLink in miniature, with OVERLAPPING CIDRs on purpose.
#
#  consumer VPC 10.0.0.0/16                         provider VPC 10.0.0.0/16 (same range!)
#  cons 10.0.1.10 ── vpce 10.0.1.75 (endpoint ENI) ══ "Hyperplane" ══ prov (service on :8080,
#                                     169.254.100.1 ───────────── 169.254.100.2   also owns 10.0.1.10)
#
# The endpoint DNATs 10.0.1.75:8080 to the provider and SNATs the source, so neither side ever
# routes to the other's CIDR. Only the consumer can start connections. "Private DNS" is a
# per-namespace /etc/hosts entry: api.saas.example -> 10.0.1.75, visible only inside cons.
#
# sudo ./privatelink-up.sh ; cleanup: sudo ./down.sh
# Verified against docs (ip-netns(8) /etc/netns convention, nft(8)) 2026-12; not yet run on your Mac.
set -euo pipefail
for ns in cons vpce prov; do
  ip netns add "$ns"
  ip -n "$ns" link set lo up
done

# consumer subnet: app + endpoint ENI
ip link add cons-0 type veth peer name vpce-0
ip link set cons-0 netns cons
ip link set vpce-0 netns vpce
ip -n cons addr add 10.0.1.10/24 dev cons-0
ip -n vpce addr add 10.0.1.75/24 dev vpce-0
ip -n cons link set cons-0 up
ip -n vpce link set vpce-0 up

# the AWS-internal path to the provider's load balancer
ip link add hp0 type veth peer name hp1
ip link set hp0 netns vpce
ip link set hp1 netns prov
ip -n vpce addr add 169.254.100.1/30 dev hp0
ip -n prov addr add 169.254.100.2/30 dev hp1
ip -n vpce link set hp0 up
ip -n prov link set hp1 up

# the provider's own VPC uses the very same address as the consumer's app
ip -n prov link add prov-lan type dummy
ip -n prov addr add 10.0.1.10/24 dev prov-lan
ip -n prov link set prov-lan up

ip netns exec vpce sysctl -qw net.ipv4.ip_forward=1
ip netns exec vpce sh -c 'for f in /proc/sys/net/ipv4/conf/*/rp_filter; do echo 0 > "$f"; done'
ip netns exec vpce nft -f - <<'NFT'
table ip vpce {
  chain pre {
    type nat hook prerouting priority dstnat; policy accept;
    iifname "vpce-0" ip daddr 10.0.1.75 tcp dport 8080 counter dnat to 169.254.100.2:8080
  }
  chain fwd {
    type filter hook forward priority filter; policy drop;
    ct state established,related accept
    iifname "vpce-0" oifname "hp0" tcp dport 8080 counter accept    # consumer -> provider only
    counter comment "everything else, including provider-initiated traffic"
  }
  chain post {
    type nat hook postrouting priority srcnat; policy accept;
    oifname "hp0" counter snat to 169.254.100.1                     # provider never sees 10.0.1.10
  }
}
NFT

# "Private DNS": only the consumer namespace resolves the SaaS name to the endpoint IP
mkdir -p /etc/netns/cons
echo "10.0.1.75 api.saas.example" > /etc/netns/cons/hosts

# the provider's service; it logs each client address to /tmp/step75-provider.log
# (--bind 0.0.0.0 keeps it IPv4-only, so the log shows 169.254.100.1, not ::ffff:169.254.100.1)
ip netns exec prov nohup python3 -m http.server 8080 --bind 0.0.0.0 > /tmp/step75-provider.log 2>&1 &
sleep 1
echo "PrivateLink replica up. Try: sudo ip netns exec cons curl -s -m 3 http://api.saas.example:8080/ | head -3"
