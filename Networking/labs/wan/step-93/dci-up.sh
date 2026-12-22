#!/usr/bin/env bash
# Step 93 (Capstone 2): wire the two labs together. Run in the OrbStack VM AFTER both are deployed:
#   bash "$COURSE/labs/wan/step-93/dci-up.sh"
# Creates two veth "private interconnects" between the DC's border leaves and the cloud edge
# (containerlab.dev/cmd/tools/veth/create), MTU 1500 like a standard Direct Connect VIF:
#   leaf4 dci0 169.254.40.5/30  <->  cloud dci4 169.254.40.6/30   (primary)
#   leaf3 dci0 169.254.40.1/30  <->  cloud dci3 169.254.40.2/30   (backup)
# The leaf side goes into VRF tenant1. Plumbing runs with the VM's own iproute2 inside each
# container's network namespace (ip -n clab-<lab>-<node>), so it needs sudo in the VM.
# Destroying either lab deletes its end of the veths; rerun this script after every redeploy.
set -euo pipefail
link() {   # $1 = leaf number, $2 = leaf address, $3 = cloud address
  local leaf="clab-evpn-leaf$1" cif="dci$1"
  clab tools veth create -a "$leaf:dci0" -b "clab-wan-cloud:$cif" --mtu 1500
  sudo ip -n "$leaf" link set dci0 master tenant1
  sudo ip -n "$leaf" addr add "$2" dev dci0
  sudo ip -n "$leaf" link set dci0 up
  sudo ip -n clab-wan-cloud addr add "$3" dev "$cif"
  sudo ip -n clab-wan-cloud link set "$cif" up
  echo "leaf$1 dci0 $2 <-> cloud $cif $3: up"
}
link 4 169.254.40.5/30 169.254.40.6/30
link 3 169.254.40.1/30 169.254.40.2/30
