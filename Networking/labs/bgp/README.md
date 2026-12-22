# bgp: four autonomous systems and an RPKI validator

```
  h1 .100 --- eth1 r1 AS65001 (198.51.100.0/24, r1 .1)
              r1 eth2 --- eth1 r2 AS65002      10.0.12.0/31
              r1 eth3 --- eth1 r3 AS65003      10.0.13.0/31
              r2 eth2 --- eth2 r3              10.0.23.0/31   (ISP-ISP peering)
              r2 eth3 --- eth1 r4 AS65004      10.0.24.0/31
              r3 eth3 --- eth2 r4              10.0.34.0/31
  h2 .100 --- eth3 r4 (203.0.113.0/24, r4 .1)
  rpki = StayRTR at 172.20.20.254:8282 (management network); loopbacks rN = 10.255.0.N/32
```

r1 is a multihomed enterprise with two transit providers (r2, r3). r4 is a multihomed content network. The prefixes come from the RFC 5737 documentation ranges, so they look like real Internet prefixes.

| Node | Container | Image / kind |
|---|---|---|
| r1 | `clab-bgp-r1` | `quay.io/frrouting/frr:containerlab-10.7.1`, kind **`linux`** (see below) |
| r2–r4 | `clab-bgp-r2` … | same image, kind `frr` |
| h1, h2 | `clab-bgp-h1`, `-h2` | `ghcr.io/srl-labs/network-multitool:v0.10.0` |
| rpki | `clab-bgp-rpki` | `rpki/stayrtr:0811b64a` (Dec 2026 commit build; the newest release tag, `v0.6.4`, is from March 2026) |

**Why r1 uses the `linux` kind.** FRR's RPKI support is a bgpd module that must be loaded at start (`bgpd_options="... -M rpki"`, FRR RPKI docs). Containerlab's `frr` kind generates the `daemons` file and doesn't expose daemon options. So r1 mounts `rpki/r1-daemons` and `rpki/vtysh.conf` itself, and its `frr.conf` is a single-file bind. Consequence: `write memory` on r1 fails with "Resource busy". Copy `show running-config` into `step-NN/r1.conf` instead.

## base/

- Plain eBGP on every link, with `no bgp ebgp-requires-policy`. FRR's traditional profile enforces RFC 8212 (no policy → no routes), and the policy steps replace this line with route-maps.
- r1 originates 198.51.100.0/24 and r4 originates 203.0.113.0/24. Every router also originates its loopback.
- r1 is connected to the validator.
  - `rpki/vrps.json` authorises 198.51.100.0/24 for AS65001 and 203.0.113.0/24 for AS65004, both with maxLength 24.
  - `show rpki prefix-table` on r1 lists both ROAs. `show bgp ipv4 unicast` marks the paths as valid.
  - No route-map drops invalids yet.
- **Expected:**
  - h1 reaches h2: `traceroute -n 203.0.113.100`.
  - r1 has two paths to 203.0.113.0/24 with equal AS-path length: via r2 `65002 65004` and via r3 `65003 65004`.
  - The best one is decided by FRR's later tie-breakers, which by default prefer the **oldest** eBGP path. Ask "why this one?" in Step 53.

## Steps that use it

| Step | Lesson | Folder: what it contains |
|---|---|---|
| 52 | 0042 BGP fundamentals | `step-52/`: r1 has addresses only and you type its BGP config (`show bgp summary`); r2–r4 as in `base/` |
| 53 | 0043 attributes and policy | `step-53/`: r1 gets real eBGP policy (RFC 8212 inbound/outbound route-maps, export filter `OWN`, maximum-prefix); you add local-preference, prepending and communities live; r4 stays policy-free |
| 54 | 0044 RPKI | `step-54/`: Step 53's policy plus the StayRTR cache (`rpki/vrps.json`) on r1; r3 is the "attacker" (`no bgp network import-check`, route-map `FORGE`); you add `match rpki invalid` drops and RFC 9234 roles |
| 55 | 0090 MPLS L3VPN/VRFs | `step-55/`: r2/r3 are PEs of AS65100 (OSPF + LDP core, iBGP VPNv4, VRFs RED and BLUE with RD/RT), r1/r4 are CEs. Needs the VM's `mpls_router` and `mpls_iptunnel` modules (`preflight.sh` loads and checks them) |
| 55 | 0090 MPLS L3VPN/VRFs | `step-55-vrflite/`: the same customers and VRFs without MPLS: one VLAN subinterface and one BGP session per VRF on the core link (needs only VRF and 802.1Q) |
| 90 | 0070 Facebook 2021 | `step-90/` (see its README) |

**Cisco IOS:** `router bgp 65001` / `neighbor 10.0.12.1 remote-as 65002` / `network 198.51.100.0 mask 255.255.255.0`; check with `show ip bgp summary` and `show ip bgp`. In FRR, `show bgp summary` and `show bgp ipv4 unicast`.
