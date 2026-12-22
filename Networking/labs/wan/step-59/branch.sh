#!/bin/bash
# branch (Step 59): WAN-A now carries an IKEv2/IPsec tunnel (strongSwan, route-based with an
# XFRM interface); WAN-B keeps WireGuard tunnel B as the backup. (wg-a's files are unused here.)
set -e
# 1. WireGuard tunnel B, as in base/.
ip link add wg-b type wireguard
wg setconf wg-b /lab/branch-wg-b.conf
ip addr add 169.254.20.1/30 dev wg-b
ip link set wg-b mtu 1420 up
# 2. The XFRM interface: packets routed into ipsec-a use the IPsec SAs tagged if_id 10.
#    MTU 1400: 1500 minus 54-57 bytes of ESP tunnel-mode overhead (AES-GCM), minus 8 for NAT-T,
#    rounded down for headroom.
ip link add ipsec-a type xfrm dev eth2 if_id 10
ip addr add 169.254.30.1/30 dev ipsec-a
ip link set ipsec-a mtu 1400 up
# 3. strongSwan: start the IKE daemon, wait for its control socket, load the connection.
STRONGSWAN_CONF=/lab/strongswan.conf /usr/lib/strongswan/charon > /dev/null 2>&1 &
for i in $(seq 30); do [ -S /var/run/charon.vici ] && break; sleep 0.5; done
STRONGSWAN_CONF=/lab/strongswan.conf swanctl --load-all --file /lab/branch-swanctl.conf
