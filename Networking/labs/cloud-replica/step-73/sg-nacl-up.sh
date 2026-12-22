#!/usr/bin/env bash
# Step 73 · load the SG on app-a and the NACL on the app subnet, start two web servers.
# Needs steps 71 and 72 running. Cleanup: sudo ../step-71/vpc-down.sh (kills the namespaces).
# Verified against docs (nft(8), wiki.nftables.org) 2026-12; not yet run on your Mac.
set -euo pipefail
cd "$(dirname "$0")"
ip netns exec app-a nft -f sg.nft
ip netns exec vpc-rtr nft -f nacl.nft
# A service in the app subnet, and a "website" on the Internet.
ip netns exec app-a nohup python3 -m http.server 8080 >/dev/null 2>&1 &
ip netns exec inet  nohup python3 -m http.server 80 --bind 198.51.100.80 >/dev/null 2>&1 &
sleep 1
echo "SG on app-a and NACL on br-app loaded; web servers on 10.100.10.10:8080 and 198.51.100.80:80."
