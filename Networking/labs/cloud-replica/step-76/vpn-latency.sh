#!/usr/bin/env bash
# Step 76 · make the VPN path visibly slower (20 ms each way = ~40 ms RTT). Run in the VM, in this folder.
set -euo pipefail
clab tools netem set -t dxvpn.clab.yml -n onprem -i eth2 --delay 20ms
clab tools netem set -t dxvpn.clab.yml -n aws -i eth2 --delay 20ms
echo "VPN path now ~40 ms RTT; DX path stays well under 1 ms."
