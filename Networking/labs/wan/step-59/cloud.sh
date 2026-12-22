#!/bin/bash
# cloud (Step 59): the responder end of the IPsec tunnel on WAN-A, WireGuard tunnel B on WAN-B,
# and the Step 59 firewall (cloud.nft adds IKE, NAT-T and ESP). (wg-a's files are unused here.)
set -e
# 1. WireGuard tunnel B, as in base/.
ip link add wg-b type wireguard
wg setconf wg-b /lab/cloud-wg-b.conf
ip addr add 169.254.20.2/30 dev wg-b
ip link set wg-b mtu 1420 up
nft -f /lab/cloud.nft        # firewall first, so IKE (UDP 500/4500) and ESP are allowed in
# 2. The XFRM interface: packets routed into ipsec-a use the IPsec SAs tagged if_id 10.
#    MTU 1400: 1500 minus 54-57 bytes of ESP tunnel-mode overhead (AES-GCM), minus 8 for NAT-T,
#    rounded down for headroom.
ip link add ipsec-a type xfrm dev eth2 if_id 10
ip addr add 169.254.30.2/30 dev ipsec-a
ip link set ipsec-a mtu 1400 up
# 3. strongSwan: start the IKE daemon, wait for its control socket, load the connection.
STRONGSWAN_CONF=/lab/strongswan.conf /usr/lib/strongswan/charon > /dev/null 2>&1 &
for i in $(seq 30); do [ -S /var/run/charon.vici ] && break; sleep 0.5; done
STRONGSWAN_CONF=/lab/strongswan.conf swanctl --load-all --file /lab/cloud-swanctl.conf
