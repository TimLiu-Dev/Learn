#!/usr/bin/env bash
# Step 74, part 1 · VPC peering is non-transitive.
#   vpc-a (prod 10.1.0.0/16) ==peering== vpc-b (shared 10.2.0.0/16) ==peering== vpc-c (dev 10.3.0.0/16)
# vpc-a even has a route to 10.3.0.0/16 via B, but B refuses to forward between peerings,
# exactly as the AWS fabric drops "transitive" peering traffic.
# sudo ./peering-up.sh ; cleanup: sudo ./down.sh
# Verified against docs (ip-netns(8), nft(8)) 2026-12; not yet run on your Mac.
set -euo pipefail
cd "$(dirname "$0")"; source ./common.sh
vpc vpc-a 10.1; vpc vpc-b 10.2; vpc vpc-c 10.3
link vpc-a pcx-ab 172.16.12.1/30 vpc-b pcx-ba 172.16.12.2/30
link vpc-b pcx-bc 172.16.23.1/30 vpc-c pcx-cb 172.16.23.2/30
# Route tables (what you would add in each VPC's route table, target pcx-…)
ip -n vpc-a route add 10.2.0.0/16 via 172.16.12.2
ip -n vpc-a route add 10.3.0.0/16 via 172.16.12.2     # hopeful "transit through B" route
ip -n vpc-b route add 10.1.0.0/16 via 172.16.12.1
ip -n vpc-b route add 10.3.0.0/16 via 172.16.23.2
ip -n vpc-c route add 10.2.0.0/16 via 172.16.23.1
ip -n vpc-c route add 10.1.0.0/16 via 172.16.23.1
# The rule that makes peering non-transitive: nothing that arrives on a peering is forwarded on.
ip netns exec vpc-b nft -f - <<'NFT'
table inet peering {
  chain fwd {
    type filter hook forward priority filter; policy accept;
    iifname { "pcx-ba", "pcx-bc" } counter drop comment "peering is non-transitive"
  }
}
NFT
echo "Peering lab up. Try: sudo ip netns exec vpc-a ping -c1 -I 10.1.0.10 10.2.0.10  (works)"
echo "                     sudo ip netns exec vpc-a ping -c1 -W1 -I 10.1.0.10 10.3.0.10  (fails)"
