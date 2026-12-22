# evpn: 2-spine / 4-leaf FRR EVPN-VXLAN fabric

This is the fabric the course mission promises: an EVPN-VXLAN spine-leaf with BGP, reproducible on a Mac. Steps 56, 57, 62 and 68 use it, and Capstone 2 (Step 93) extends it.

```
        spine1 AS65000 (lo 10.255.0.1)        spine2 AS65000 (lo 10.255.0.2)
        eth1  eth2  eth3  eth4                eth1  eth2  eth3  eth4
  leafN eth1 -> spine1 ethN        leafN eth2 -> spine2 ethN       (eBGP unnumbered)
  leaf1..4: AS65001..65004, VTEP/loopback 10.255.1.N/32
  leafN eth3 --- hN eth1           h1..h4 = 10.10.100.11..14/24, one subnet in L2VNI 100
  fabric links MTU 9500 (Containerlab default, "jumbo"); host links MTU 1500
```

| Node | Container | Image |
|---|---|---|
| spine1–2, leaf1–4 | `clab-evpn-spine1` … `clab-evpn-leaf4` | `quay.io/frrouting/frr:containerlab-10.7.1` (kind `frr`) |
| h1–h4 | `clab-evpn-h1` … | `ghcr.io/srl-labs/network-multitool:v0.10.0` |

About 10 small containers; well under 1 GB of RAM in total.

## base/

- **Underlay:**
  - RFC 7938 style: spines share AS65000, and each leaf has its own AS.
  - Sessions are eBGP **unnumbered**: `neighbor ethX interface`, with IPv4 routes over IPv6 link-local next hops (RFC 8950).
  - Every node advertises its loopback. Leaves load-balance to each other over both spines (`maximum-paths 4`).
- **Overlay:**
  - `address-family l2vpn evpn` is active on every session, and `advertise-all-vni` is set on the leaves.
  - L2VNI 100 uses the "traditional" Linux model from the FRR EVPN docs: `vni100` (VXLAN, `nolearning`, `learning off`) and the host port `eth3` sit in bridge `br100`.
  - Route target 65000:100 is set explicitly. With per-leaf ASes, the automatic AS:VNI targets wouldn't match.
  - The spines carry no VNIs. FRR leaves EVPN next hops (the VTEP addresses) unchanged when it passes routes on.
- **Expected:**
  - `show bgp summary` on a spine shows four established peers in both the IPv4 and L2VPN EVPN address families.
  - `show evpn vni` on a leaf shows VNI 100 with three remote VTEPs.
  - h1 pings h4: the same subnet, stretched over the routed fabric.
  - `show bgp l2vpn evpn route type macip` lists type-2 routes for the hosts' MACs.
  - `bridge fdb show dev vni100` shows remote MACs pointing at remote VTEPs.
- **Capture the VXLAN header [VM]:** `sudo ip netns exec clab-evpn-spine1 tcpdump -nni eth1 -c 4 udp port 4789` while h1 pings h2. The outer IPs are 10.255.1.1 and 10.255.1.2, and the inner frame is the ICMP.

## Steps that use it

| Step | Lesson | Folder: what it contains |
|---|---|---|
| 56 | 0047 VXLAN | `step-56/`: static VXLAN without EVPN (RFC 7348 flood-and-learn): a head-end replication list (`bridge fdb append 00:00:00:00:00:00 dev vni100 dst <vtep>`) and data-plane MAC learning; BGP builds only the underlay |
| 57 | 0079 EVPN | `step-57/`: symmetric IRB: tenant VRF `tenant1` with L3VNI 50000 (RFC 9135), anycast gateway on every leaf, `neigh_suppress on`. h1/h2 stay in 10.10.100.0/24 (L2VNI 100); h3/h4 move to 10.10.200.0/24 (L2VNI 200). Multihoming (ESI, DF) is taught in the lesson but not built: each host has one link |
| 62 | 0091 AI fabrics | `base/` only; live `tc` incast/ECN demo on leaf4 eth3 and VXLAN source-port entropy capture |
| 68 | 0093 Network design | `step-68/`: BFD on fabric sessions; netem gray failure of a spine (see `step-68/README.md`) |
| 93 | 0087 Capstone 2 | `step-93/`: the Step 57 fabric plus BFD (from `step-68/`), with `CAPSTONE TODO` blocks on the border leaves leaf3/leaf4 for the eBGP session to the cloud edge in VRF tenant1; `solution/` is the reference (leaf4 primary, leaf3 backup). Deploy order and `dci-up.sh` are in `labs/wan/step-93/README.md` |

**Cisco NX-OS equivalent** (for reading vendor docs): `feature nv overlay`, `interface nve1` / `member vni 100` / `ingress-replication protocol bgp`, `evpn` / `vni 100 l2` / `route-target both auto`.
