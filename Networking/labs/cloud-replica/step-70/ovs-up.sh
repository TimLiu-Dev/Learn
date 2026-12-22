#!/usr/bin/env bash
# Step 70 · SDN: be the controller. Two hosts (network namespaces) on one Open vSwitch bridge.
# Run inside the OrbStack Linux VM (setup: labs/README.md).
#   sudo apt-get install -y openvswitch-switch iproute2
#   sudo ./ovs-up.sh        # build
#   sudo ./ovs-down.sh      # tear down
# Verified against docs (openvswitch.org ovs-vsctl/ovs-ofctl man pages) 2026-12; not yet run on your Mac.
set -euo pipefail

ip netns add h1
ip netns add h2
ip link add h1-eth0 type veth peer name h1-br
ip link add h2-eth0 type veth peer name h2-br
ip link set h1-eth0 netns h1
ip link set h2-eth0 netns h2
ip -n h1 addr add 10.0.0.1/24 dev h1-eth0
ip -n h2 addr add 10.0.0.2/24 dev h2-eth0
for h in h1 h2; do
  ip -n "$h" link set lo up
  ip -n "$h" link set "$h-eth0" up
done
ip link set h1-br up
ip link set h2-br up

# Kernel datapath if the VM kernel has the openvswitch module; otherwise OVS's userspace datapath.
if [ -d /sys/module/openvswitch ] || modprobe openvswitch 2>/dev/null; then
  ovs-vsctl add-br br0
else
  echo "No openvswitch kernel module: using the userspace datapath (datapath_type=netdev)."
  # Ubuntu's ovs-vswitchd.service gives up when `modprobe openvswitch` fails; start the daemon by hand.
  if ! ovs-appctl -t ovs-vswitchd version >/dev/null 2>&1; then
    echo "ovs-vswitchd is not running: starting it without the kernel module."
    ovs-vswitchd --pidfile --detach --log-file
  fi
  ovs-vsctl add-br br0 -- set bridge br0 datapath_type=netdev
fi
ovs-vsctl add-port br0 h1-br
ovs-vsctl add-port br0 h2-br

echo "OpenFlow port numbers: h1-br=$(ovs-vsctl get Interface h1-br ofport) h2-br=$(ovs-vsctl get Interface h2-br ofport)"
ovs-vsctl show
ovs-ofctl dump-flows br0
