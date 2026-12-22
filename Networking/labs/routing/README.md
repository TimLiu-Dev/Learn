# routing: 4 FRR routers, one LAN switch, two hosts

The learner's first Containerlab lab (Step 43) and the canvas for the IGP and first-hop-redundancy steps.

```
  h1 .100 --- sw1 ---+--- eth1 r1 .2         LAN-A 10.0.10.0/24
                     +--- eth1 r2 .3         (VIP 10.0.10.1 is kept free for VRRP)
  r1 eth2 --- eth1 r3    10.0.13.0/31       r1 eth3 --- eth1 r4    10.0.14.0/31
  r2 eth2 --- eth2 r3    10.0.23.0/31       r2 eth3 --- eth2 r4    10.0.24.0/31
  r3 eth3 --- eth3 r4    10.0.34.0/31
  r4 eth4 .1 --- h2 .100                    LAN-B 10.0.20.0/24
  loopbacks rN = 10.255.0.N/32; all links MTU 1500; mgmt on eth0 (172.20.20.0/24)
```

| Node | Container | Image | Role |
|---|---|---|---|
| r1, r2 | `clab-routing-r1`, `-r2` | `quay.io/frrouting/frr:containerlab-10.7.1` (kind `frr`) | LAN-A gateways (FHRP pair) |
| r3, r4 | `clab-routing-r3`, `-r4` | same | core; r4 also serves LAN-B |
| sw1 | `clab-routing-sw1` | `ghcr.io/srl-labs/network-multitool:v0.10.0` (kind `linux`) | Linux bridge `br0` joining h1, r1, r2 |
| h1, h2 | `clab-routing-h1`, `-h2` | same | test hosts |

## base/ (what you get with no STEP)

- Every interface is addressed, and OSPFv2 runs in area 0 on all of them: `ip ospf area 0` per interface, cost 10, point-to-point on the /31s, passive on LAN-B.
- Hello and dead timers are 1 s and 4 s, so a failure shows up within about 4 s. FRR's defaults are 10 s and 40 s.
- h1's gateway is r1 (10.0.10.2); h2's is r4 (10.0.20.1).
- Expected results:
  - h1 → h2: `traceroute -n 10.0.20.100` goes 10.0.10.2 → r4 → 10.0.20.100. r4 prints as 10.0.14.1 or 10.0.24.1: it answers from its interface toward h1, and it has two equal-cost routes back.
  - r4 and r3 reach LAN-A over **two equal-cost paths** (via r1 and via r2): `show ip route 10.0.10.0/24` lists two next hops (ECMP).
  - r1 and r2 elect a DR/BDR on LAN-A, because it's a broadcast segment.
- All FRR daemons are enabled (no `daemons:` list), so later steps can add IS-IS, BFD, VRRP or PIM without touching the topology.

## Steps that use it

| Step | Lesson | Folder: what it contains |
|---|---|---|
| 43 | 0076 Containerlab | `base/` only (deploy, inspect, vtysh, netem a link, destroy) |
| 49 | 0041 OSPF | `step-49/`: addresses only; you add OSPF yourself and then put LAN-B (r4 eth4) in area 1, making r4 an ABR (`base/` is one finished area-0 answer) |
| 50 | 0077 FHRP | `step-50/`: base OSPF plus VRRPv3 group 10 on LAN-A (VIP 10.0.10.1, r1 priority 110); `r1.sh`/`r2.sh` create the macvlan `vrrp4-eth1` with MAC `00:00:5e:00:01:0a`; h1's gateway is the VIP |
| 51 | 0078 IS-IS/BFD/ECMP | `step-51/`: IS-IS (level 2 only) instead of OSPF, BFD profile `fast` (100 ms × 3) on the /31 core links; the lesson adds netem loss |
| 67 | 0081 Multicast | `step-67/`: PIM-SM on every router interface, IGMPv3 on LAN-A, static RP r3 (10.255.0.3); sw1 bridge with IGMP snooping (querier off); hosts join and send with `mcjoin` |
| 69 | 0050 Mixed review | `step-69/`: break-fix: three hidden faults (see lesson) |

## Useful commands [VM]

```sh
clab deploy -t routing.clab.yml
docker exec -it clab-routing-r4 vtysh -c 'show ip ospf neighbor' -c 'show ip route 10.0.10.0/24'
docker exec clab-routing-h1 traceroute -n 10.0.20.100
sudo ip netns exec clab-routing-r1 tcpdump -nni eth3 ip proto 89      # OSPF hellos, 1/s
clab tools netem set -t routing.clab.yml -n r1 -i eth3 --loss 100     # cut r1-r4 one way
clab tools netem set -t routing.clab.yml -n r4 -i eth1 --loss 100     # …and the other way
clab tools netem set -t routing.clab.yml -n r1 -i eth3 --loss 0       # restore (both ends)
clab destroy -t routing.clab.yml --cleanup
```
