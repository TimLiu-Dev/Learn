# wan: branch ↔ cloud over the Internet (WireGuard, nftables, netem)

```
  bh1 .100 --- eth1 branch                    branch LAN 10.1.0.0/24
               branch eth2 --- eth1 inet       WAN-A 198.51.100.0/30  (branch .1, inet .2)
               branch eth3 --- eth2 inet       WAN-B 198.51.100.4/30  (branch .5, inet .6)
               cloud  eth2 --- eth3 inet       WAN-A 203.0.113.0/30   (cloud .1, inet .2)
               cloud  eth3 --- eth4 inet       WAN-B 203.0.113.4/30   (cloud .5, inet .6)
  ch1 .100 --- eth1 cloud                     cloud VPC 10.2.0.0/24
  tunnels  wg-a 169.254.10.0/30 (over WAN-A)   wg-b 169.254.20.0/30 (over WAN-B)   branch .1 / cloud .2
  all links MTU 1500; tunnel MTU 1420
```

| Node | Container | Image |
|---|---|---|
| branch, cloud | `clab-wan-branch`, `clab-wan-cloud` | `neteng/frr-edge:10.7.1`, **built locally** from `image/Dockerfile` (FRR `containerlab-10.7.1` + wireguard-tools, nftables, strongswan 5.9, tcpdump, iperf3, iproute2, conntrack-tools from Alpine 3.22) |
| inet | `clab-wan-inet` | `quay.io/frrouting/frr:containerlab-10.7.1` |
| bh1, ch1 | `clab-wan-bh1`, `clab-wan-ch1` | `ghcr.io/srl-labs/network-multitool:v0.10.0` |

Build the edge image once, before the first deploy [VM]: `docker build -t neteng/frr-edge:10.7.1 "$COURSE/labs/wan/image"`. Containerlab uses a local image when one exists and doesn't try to pull it.

Kernel needs (`preflight.sh`): WireGuard, nftables, netem, and XFRM for strongSwan.

## base/

- **Underlay:** static routes send each tunnel's outer UDP packets out of its own WAN link.
- **Tunnels:** two WireGuard tunnels, A and B, configured with `wg setconf` from `base/*-wg-*.conf`.
  - These keys are lab-only and public. Never reuse them.
  - `AllowedIPs = 0.0.0.0/0` with one peer per interface, so routing decides what enters each tunnel.
- **Overlay:** a static route to the other site's LAN prefers tunnel A. Tunnel B is a floating static (distance 200).
  - WireGuard interfaces have no carrier, so a dead tunnel A never withdraws its route. That is the motivation for BGP + BFD over the tunnels in later steps.
- **Firewall:** the cloud edge loads `cloud.nft`.
  - Default-deny on input and forward; established/related replies are allowed by conntrack.
  - WireGuard UDP 51820–51821 is allowed in.
  - Forwarding is allowed only between the tunnels and the VPC.
  - The branch has no firewall in base.
- **Expected:**
  - `docker exec clab-wan-bh1 ping -c3 10.2.0.100` works.
  - `docker exec clab-wan-branch wg show` shows a recent handshake on both tunnels.
  - `docker exec clab-wan-inet tcpdump -nni eth1 -c3` shows only UDP 51820: the ICMP is encrypted inside it.
  - `docker exec clab-wan-cloud nft list ruleset` shows the counters.

## Impairment [VM]

```sh
clab tools netem set -t wan.clab.yml -n inet -i eth3 --delay 40ms --jitter 5ms --loss 1   # WAN-A towards cloud
clab tools netem set -t wan.clab.yml -n inet -i eth3 --loss 100                            # "ISP A is down" (one way)
clab tools netem set -t wan.clab.yml -n inet -i eth3                                       # all defaults = clear
docker exec clab-wan-bh1 ping -M do -s 1400 -c2 10.2.0.100   # DF ping bigger than the 1420 tunnel MTU allows
```

netem on a single interface impairs one direction only (that interface's egress). To impair both directions, set it on `inet` eth1 and eth3 (path A).

## Steps that use it

| Step | Lesson | Change |
|---|---|---|
| 58 | 0045 firewalls | **step-58/** (files written, not yet run): stateful `branch.nft` (egress filtering, SYN-only NEW, reject inside, trace chain) and `branch-stateless.nft` for comparison; ch1 runs an iperf3 server; `conntrack -L` on branch |
| 59 | 0046 VPNs | **step-59/** (files written, not yet run): IKEv2/IPsec on WAN-A with strongSwan 5.9 (`charon` from `/usr/lib/strongswan/charon`, `strongswan.conf` via `STRONGSWAN_CONF`, route-based XFRM interface `ipsec-a` if_id 10, 169.254.30.0/30, MTU 1400, PSK, PFS, DPD 10 s); WireGuard B stays the floating backup; `cloud.nft` admits UDP 500/4500 and ESP. Not yet run on the OrbStack kernel. |
| 60 | 0089 NGFW/SD-WAN | **step-60/** (files written, not yet run): nftables marks realtime traffic (`branch-sdwan.nft`), `ip rule fwmark 0x1 lookup 100`, `sla-steer.sh` probes both tunnels and points table 100 at the one meeting the SLA; cloud uses loose rp_filter. `local.rules` is for the Suricata pcap exercise |
| 61 | 0048 QoS | **step-61/** (files written, not yet run): trust-boundary DSCP marking in `branch-qos.nft`; `qos-off.sh`, `qos-bloat.sh`, `qos-llq.sh` (HTB + EF priority class on wg-a), `qos-fqcodel.sh`; ch1 runs an iperf3 server |
| 91 | 0071 MTU black holes | **step-91/** (files written, not yet run): no tunnels, a 1400-byte hop on WAN-A, and a `cloud.nft` that drops ICMP "fragmentation needed", so downloads to bh1 stall; three fixes: `cloud-fixed.nft` (let ICMP errors through), `branch-mss.nft` (MSS clamping, `tcp option maxseg size set rt mtu`), `net.ipv4.tcp_mtu_probing=1` on ch1 (PLPMTUD) |
| 93 | 0087 Capstone 2 | **step-93/** (files written, not yet run): skeleton with TODO blocks in `branch.conf`, `cloud.conf` and `cloud.nft`; `dci-up.sh` (interconnect veths to the `evpn` lab's leaf3/leaf4, run after every deploy), `acceptance.sh` (20 checks, `SUMMARY:x/20`), `chaos.sh` (netem tests `tunnel-a`, `dci4`, `spine1`, `gray-a`, `flap-a`, `clear`), `solution/` (reference, `STEP=step-93/solution`), `RUNBOOK-TEMPLATE.md` (the written deliverable); pairs with `labs/evpn/step-93/` |

**Cisco IOS equivalents:** a floating static is `ip route 10.2.0.0 255.255.255.0 169.254.20.2 200`. IOS has no WireGuard; its counterpart is an IPsec VTI, `interface Tunnel0` / `tunnel mode ipsec ipv4`.
