# Independent review: Part 2, Steps 42–50

Reviewer: independent pass (brief: `audit/REVIEW2-BRIEF.md`). Date: 2026-12-22.
Scope:
- Lessons 0075 (42), 0076 (43), 0036 (44), 0037 (45), 0038 (46), 0039 (47), 0040 (48), 0041 (49) and 0077 (50).
- Labs: `labs/README.md`, `labs/preflight.sh`, `labs/routing/` (base, step-49, step-50) and `labs/l2/` (base, step-45 to step-48).
- There is no `labs/routing/step-43/`. Step 43 uses `base/`, as `labs/routing/README.md` says, so `base/` was reviewed for it.

## Summary

| Step | Lesson | Verdict | P1 | P2 | P3 |
|---|---|---|---|---|---|
| 42 | 0075 Linux networking | Ready (minor fixes) | 0 | 0 | 4 |
| 43 | 0076 Containerlab | Needs fixes | 0 | 1 | 0 |
| 44 | 0036 Physical media & optics | Ready (minor fixes) | 0 | 0 | 2 |
| 45 | 0037 Enterprise switching | Ready (minor fixes) | 0 | 0 | 1 |
| 46 | 0038 VLANs & 802.1Q | Ready (minor fixes) | 0 | 0 | 1 |
| 47 | 0039 Inter-VLAN routing | Ready | 0 | 0 | 0 |
| 48 | 0040 Spanning Tree | Needs fixes | 0 | 1 | 2 |
| 49 | 0041 OSPF | Needs fixes | 0 | 1 | 0 |
| 50 | 0077 FHRP | Ready | 0 | 0 | 0 |
| — | labs (shared) | Needs fixes (one README line; it is part of F-02) | — | — | — |

**Totals: P1 = 0, P2 = 3, P3 = 10. Uncertain: 3.**

No P1 found. Every graded Java lab compiles and passes against its solution: `python3 scripts/validate_labs.py` gives 9/9 for this range. Every Java code example runs, and its printed output matches the comments in the lesson (run with OpenJDK 25 on scratch copies). `scripts/audit_course.py` reports no quiz problems. Every quiz `data-answer` in the range was hand-checked and points at the one defensible answer.

## Findings

| ID | Sev | Step/file:line | Problem | Evidence | Suggested fix |
|---|---|---|---|---|---|
| F-01 | P2 | Step 49 · `lessons/0041-ospf-routing.html:219` | After `ip ospf cost 500` on r1 eth3, the lesson says "via r3 costs 100 + 100 + 100 = 300. The traceroute shows the extra hop through r3 (10.0.13.1)". But the path r1 → LAN-A → r2 → r4 → LAN-B also costs 100 + 100 + 100 = 300. r1 therefore has two equal-cost next hops (10.0.13.1 and 10.0.10.3), and the traceroute can show r2 instead of r3. Later hops can also print either interface address, because r3 and r4 each have equal-cost return paths to LAN-A. Step 43 of the same lab states this ECMP correctly ("via r3, or via r2 over LAN-A", 0076:162). | Cost check against the step-49 topology after hands-on step 7: every interface costs 1,000,000 ÷ 10,000 = 100 (veth reports `SPEED_10000`; `drivers/net/veth.c` line 132). LAN-A is a non-passive OSPF transit network between r1 and r2 (r1 eth1 and r2 eth1 are both in `network 10.0.0.0/8`). | Say "two equal-cost paths now exist (via r3, or via r2 across LAN-A); traceroute shows one of them". Or, to force a single path, also raise r1 eth1's cost in that step. |
| F-02 | P2 | Step 43 · `lessons/0076-network-lab-emulation-containerlab.html:153` and `labs/routing/README.md:28` | The expected traceroute "10.0.10.2 (r1) → 10.0.14.1 (r4) → 10.0.20.100" is not guaranteed. The packet does go r1 → r4. But r4 sources its ICMP Time Exceeded from the interface on its route *back* to h1, and r4 has an ECMP route to 10.0.10.0/24 via r1 (eth1, 10.0.14.1) and via r2 (eth2, 10.0.24.1). Depending on the hash, hop 2 can print 10.0.24.1. The lesson tells learners to report any difference, so this produces false "it doesn't match" reports. | Linux `icmp_send()` sets the source address to 0 when the route isn't local (`net/ipv4/icmp.c`; `icmp_errors_use_inbound_ifaddr` defaults to 0). The source then comes from the chosen multipath nexthop toward h1. The lesson itself (0076:149) shows r4 with two next hops for 10.0.10.0/24. | Expect "10.0.10.2, then r4 (10.0.14.1, or 10.0.24.1 because r4 answers from its interface toward h1), then 10.0.20.100". Fix the README line the same way. |
| F-03 | P2 | Step 48 · `lessons/0040-spanning-tree-protocol.html:22` (win) and `:201` (Part B heading "EtherChannel: nothing left to block") | Bundling sw1–sw2 removes only the *parallel*-link block. sw1, sw2 and sw3 are still a triangle, so in `step-48/` one end of the sw2–sw3 link still blocks (sw3 eth2: its path via sw2 costs bond + 2, more than its direct cost of 2). The win line says "so STP has nothing left to block", which teaches a false generalisation. Line 208 ("no parallel link to block") is correct. | `labs/l2/step-48/sw3.sh` is unchanged from base, and the sw2 eth3 ↔ sw3 eth2 link remains (`labs/l2/l2.clab.yml`). With the bond, sw2's root path cost is 1 (Linux `port_cost()` returns 1 above 10G; `net/bridge/br_if.c`). sw3's root path cost via eth1 is 2, so sw3's eth2 is the alternate (blocking) port. | Say "so STP no longer blocks either sw1–sw2 link". Add a check: `bridge link show` on sw3 still shows eth2 (or sw2 eth3) blocking, because the triangle is still a loop. |
| F-04 | P3 | Step 48 · `0040:188` | "sw2's best path is now its direct link to sw3, but that port was blocking". Which end of the sw2–sw3 link blocked depends on which of sw2 and sw3 has the lower MAC, as the lesson says itself at :182. If sw3's end was the blocked one, sw3 eth2 is the port that goes through listening and learning. The ~30 s outage is right either way. | Same lesson, line 182. 802.1D designated-port tie-break on bridge ID. | Say "but one end of that link was blocking (whichever you found in step 3), so it must pass through listening and learning first". |
| F-05 | P3 | Step 48 · `0040:91` and `:268` | "Linux's kernel bridge still uses the short values" and the Java comment "still the default … in Linux" are not quite right. Linux uses its own table: 1 Gb/s = **5** (802.1D-1998 says 4), 2.5G = 4, 5G = 3, and **1** for anything faster than 10G. The lab's 10G veths do get 2, as stated. The step-48 bond (20G) will show cost 1, which the lesson doesn't prepare the learner for. | `net/bridge/br_if.c` `port_cost()`: `case SPEED_1000: return 5;` … `if (ecmd.base.speed > SPEED_10000) return 1;` (torvalds/linux master). | Say "Linux uses its own short-style table (10G = 2, faster than 10G = 1)". Mention that `bond0` shows cost 1 in Part B. |
| F-06 | P3 | Step 44 · `lessons/0036-physical-media-and-optics.html:183` | "The member ports are still down when they join … bringing `bond0` up opens them." Bonding opens each slave *when it is enslaved*, not when the bond comes up. The "must be down" part is correct. | `drivers/net/bonding/bond_main.c`: `if (slave_dev->flags & IFF_UP) … "Device can not be enslaved while up"`, then later `/* open the slave since the application closed it */ res = dev_open(slave_dev, extack);` | "…which is what bonding requires; enslaving brings each member up." |
| F-07 | P3 | Step 44 · `0036:139` | "The standards-based way, EVPN multihoming with an ESI". IEEE 802.1AX also defines DRNI (Distributed Resilient Network Interconnect), a standards-based multi-chassis LAG, even though few vendors ship it. | IEEE 802.1AX-2020 includes DRNI (introduced in 802.1AX-2014). | "The standards-based option that is widely deployed is EVPN multihoming…", optionally with a note on DRNI. |
| F-08 | P3 | Step 42 · `lessons/0075-linux-networking-and-iproute2.html:227` (and Kotlin :259) | The code example says a listener is "FULL" when `queued >= backlog`. The kernel counts the queue as full only when it is strictly greater (`>`), so 128/128 is not yet dropping. Real overflow shows as backlog + 1, like the sample's 129/128. | `include/net/sock.h`: `return READ_ONCE(sk->sk_ack_backlog) > READ_ONCE(sk->sk_max_ack_backlog);` | Use `queued > backlog` for FULL, or label `==` as "at limit". |
| F-09 | P3 | Step 42 · `0075:22` | The win says you'll "redirect it with a policy-routing rule". Hands-on step 8 sends h1's traffic into a **blackhole** table; nothing is redirected. | `0075:177-183` | "…and divert it with a policy-routing rule (into a blackhole table)". |
| F-10 | P3 | Step 42 · `0075:26-33` | The warm-up is labelled "from earlier steps" and asks the learner to recall network namespaces. No Part 1 step teaches netns: the only mention is one passing line in Step 40 (0066:122). | `grep -i 'network namespace\|netns'` over the Part 1 lessons (Steps 1–41) finds only 0066:122 and a nav link in 0069. | Change it to a prediction question ("Guess: how could…?"), or use a warm-up that recalls real Part 1 content (sockets/ports from the Capstone). |
| F-11 | P3 | Step 42 · `0075:351-391` (graded lab) | The tests never exercise the "break ties with the lowest metric" rule in the spec. A solution that ignores `metric` passes 4/4. | In the harness, no two routes in one table share a prefix length and also match the same destination. | Add a test with two equal-prefix routes in one table, where the lower metric must win. |
| F-12 | P3 | Step 45 · `lessons/0037-enterprise-switching.html:310-358` (graded lab) | The lesson teaches filtering (destination on the ingress port → drop, :77), but the harness doesn't test it. The solution handles it; the starter spec doesn't mention it. | Harness tests 1–3 only. | Add "destination learned on ingress port → empty list" to the spec and as test 4. |
| F-13 | P3 | Step 46 · `lessons/0038-vlans-and-8021q.html:317-355` (graded lab) | The tests check the TPID and the VID but never check that the PCP lands in bits 15–13. A solution that ignores `pcp` passes. | Test 1 checks only `tag[0..1]`; tests 2–3 mask VID only. | Assert `tag[2] == (byte)0xA0` and `tag[3] == 0x64` for PCP 5, VID 100. |

## Uncertain items (not counted above)

| ID | Where | Concern | Why uncertain |
|---|---|---|---|
| U-01 | Step 49 · `0041:237` | `docker logs clab-routing-r3 2>&1 \| grep -i mtu` relies on ospfd's `log stdout` output reaching the container's stdout. Under watchfrr, FRR daemons are normally started with `-d` (daemonised), which detaches them from stdio. The ExStart MTU warning (`ospf_packet.c`: "Neighbor … MTU … is larger than …") may therefore not appear in `docker logs`. | I could not confirm how the `containerlab-10.7.1` image starts its daemons without running it. If it fails, `vtysh -c 'show logging'` combined with `log syslog`/`log file`, or `debug ospf packet dd`, would be the fallback. |
| U-02 | Step 47 · `0039:154-155` | "Expect `Destination Host Unreachable`" from `ping -c 2 -W 1`. iputils ping exits about 1 s after the second probe (around 2 s), while the kernel reports ARP failure only after `mcast_solicit` 3 probes (about 3 s). The learner may see only "100% packet loss". | This depends on iputils linger behaviour and timing; I didn't run it. Writing "expect 100% loss (and possibly Destination Host Unreachable)" would be safe. |
| U-03 | Step 42 · `0075:171` | The hands-on step uses `python3 -m http.server` in the OrbStack `ubuntu:noble` machine. The lesson installs a list of packages, but `python3` isn't on it. | python3 is almost certainly in OrbStack's Ubuntu 24.04 image, but I couldn't verify that image's package set. Adding `python3` to the apt line in `labs/README.md` §2 and in 0075 would remove the doubt. |

## What I checked and found correct

- **Step 42 · 0075:**
  - **Facts:** iproute2 vs net-tools; `ss` uses sock_diag; Netfilter hook order; inet-family `ingress` since 5.10; forwarding off by default, and a new netns inherits IPv4 devconf from init_net (so the "may inherit" wording is right); `nft monitor trace` is per netns; http.server backlog 5 (Send-Q).
  - **Commands:** every netns/veth/nft/ip-rule command, syntax and expected output.
  - **Quiz and code:** 4 quiz items; Java/Kotlin `ss` parser runs and its output matches.
  - **Graded lab:** solution 4/4. The fall-through-on-no-match semantics match the kernel.
  - **Setup:** OrbStack steps match `labs/README.md`.
- **Step 43 · 0076:**
  - **Images:** `quay.io/frrouting/frr:containerlab-10.7.1` exists (pushed 2026-10-02), multi-arch including arm64. `ghcr.io/srl-labs/network-multitool:v0.10.0` exists with an arm64 manifest.
  - **Containerlab:** the `frr` kind is real (added in v0.80.0; v0.83.0 released 2026-11-07, so "0.83 or newer" is safe). `clab tools netem set -t … -n r1` accepts short node names with `-t` (containerlab.dev). The setup script honours `CLAB_ADMINS`/`SETUP_SSHD` and creates `clab_admins`. Container naming, netns naming and mgmt subnet are correct.
  - **macOS:** the nested-virtualisation requirement (M3+, macOS 15+) and OrbStack being recommended both match containerlab.dev/macos.
  - **FRR:** daemon roles (zebra, mgmtd, staticd, watchfrr) are correct.
  - **Lab behaviour:** ECMP via r1/r2 at cost 20; 4 s dead interval with netem.
  - **Quiz, code and lab:** 4 quiz items; FabricTopo Java runs (8 links); graded lab 5/5.
- **Step 44 · 0036:**
  - **Reach and optics:** 10GBASE-SR OM3 300 m / OM4 400 m; LR 10 km / ER 40 km; QSFP-DD/OSFP lane maths; RS(544,514) for PAM4; 400ZR. 10GBASE-LR Rx limits are −14.4 / +0.5 dBm, damage threshold 1.5 dBm (Cl. 52).
  - **Standards:** 802.3dj board approval on 2026-12-09 confirmed (IEEE SA Board meeting, multiple reports). 802.1AX-2020 plus 802.1AXdz-2025 (approved 2025-09-10, amends 802.1AX-2020) confirmed. 802.3ad (2000) became 802.1AX in 2008.
  - **LACP and errors:** LACP fast 1 s / slow 30 s; duplex-mismatch signature.
  - **Hands-on:** bond/veth namespace lab syntax; veth reports 10G full duplex, so 802.3ad works.
  - **Code, quiz and badges:** DomCheck output; graded lab 3/3; 5 quiz items; CCNA §1.1 and §2.1.c match the v2.0 PDF.
- **Step 45 · 0037:**
  - **Facts:** learn/filter/flood rules; ageing 300 s on Cisco and Linux (`ageing_time 30000` cs); 1518 B at 10G = 1.2144 µs; cut-through CRC stomping; storm-control and port-security syntax and violation modes; `%SW_MATM-4-MACFLAP_NOTIF`.
  - **Lab:** traced the step-45 topology and STP outcome (sw1 root; sw2 eth2 blocked; one end of sw2–sw3 blocked). The expected MAC tables, the ARP-only capture on h2, and the 10 s-ageing unknown-unicast flood (ARP-cache vs FDB timing) all hold.
  - **Code, quiz and badges:** ForwardingLatency output; graded lab 3/3; 5 quiz items; CCNA §2.4, §4.7.c and §4.7.e match.
- **Step 46 · 0038:**
  - **Facts:** 802.1Q tag fields and sizes, 1518 → 1522, VID 0/4095 reserved, 0x88A8 S-tag, Linux 802.1ad syntax, native VLAN and `NATIVE_VLAN_MISMATCH`, double-tagging and DTP attacks and defences, the `allowed vlan` replace trap.
  - **Lab:** `bridge vlan show` output, the tagged capture on sw1 eth3 (libpcap restores the offloaded tag), same-subnet/different-VLAN isolation, and the prune result explained by the single 802.1D tree.
  - **Code, quiz and badges:** AllowedVlans output; graded lab 3/3; 5 quiz items; CCNA §2.1.b and §2.2 (§2.2.c voice) match.
- **Step 47 · 0039:**
  - **Facts:** ROAS IOS and Linux config, `encapsulation dot1Q 1 native`, hairpin capacity argument, autostate, routed ports, TCAM/ALPM, ASIC rewrite.
  - **Lab:** step-47 r1 has `ip_forward=1`. The hand-built subinterfaces equal `base/`. The 4-frame hairpin capture on sw1 eth5 is right. The SVI recipe (`bridge vlan add dev br0 vid N self` + `br0.N`) is the correct VLAN-aware bridge pattern, and the eth5 capture stays empty afterwards.
  - **Code, quiz and badges:** NextHopDecision output; graded lab 4/4 (spec unambiguous); 5 quiz items; CCNA §2.1.a and §2.1.d match.
- **Step 48 · 0040:**
  - **Facts:** 1.488 Mpps at 1G; BPDU MAC and 2 s hello; 802.1t extended system ID (32769/32778); short and long cost tables (802.1D values); 802.1D timers 30–50 s; RSTP roles, states and TC handling; MSTP region rules; guard semantics.
  - **Lab:** `ip -d link show` bridge_id format (`1000.<mac>`); sw2 eth2 blocked by neighbour port ID (sw1 eth1 = port 1); `bridge link set … guard on`, which disables the port with a kernel notice; `root_block`; step-48 bond configs.
  - **Code, quiz and badges:** BridgeIdCost output; graded lab 3/3; 5 quiz items; CCNA §2.5 and §2.1.c match.
- **Step 49 · 0041:**
  - **Facts:** RFC 2328 states, timers and DBD MTU rule; IOS router-ID rules; DR/BDR election and non-preemption; Wait timer; LSA type table; stub, totally stubby and NSSA (RFC 3101); reference bandwidth (FRR 1–4294967 Mb/s, default 100); passive; RFC 5709 HMAC-SHA; FRR key-chain syntax (matches docs.frrouting.org example); OSPFv3 / RFC 5340.
  - **Lab:** step-49 configs (addresses only). Expected neighbour roles; network-LSA count (LAN-A + 5 /31s, none on single-router LAN-B); p2p change; cost 1 → 100; passive; r4 as ABR with type 3; ExStart on the lower-MTU side.
  - **Code, quiz and badges:** OspfCost output; graded lab 3/3; 6 quiz items; CCNA §3.3 and §3.1 match.
- **Step 50 · 0077:**
  - **Facts:**
    - RFC 9568 (April 2024, obsoletes 5798): Active/Active_Down_Interval terminology, Skew_Time formula (§6.1) and the priority-0 advert on shutdown (§6.4.3) all verified in the RFC text.
    - HSRP v1/v2 groups, ports and vMACs; VRRP proto 112, 224.0.0.18 and vMACs; GLBP UDP 3222 and 0007.b400; default timers, priorities and preemption; `show vrrp brief` Time 3570 for priority 110.
  - **Lab:** step-50 macvlan (bridge mode, `addrgenmode random`, vMAC 00:00:5e:00:01:0a, VIP only on the macvlan) matches the FRR VRRP docs. The `ignore_routes_with_linkdown` sysctl matches the docs, protodown on Backup is documented, advert interval is in ms, and v3 and preempt are the defaults. Expected failover losses (~36 and ~6 packets) and sw1 FDB port numbers are right.
  - **Code, quiz and badges:** VrrpTimers output; graded lab 4/4; 5 quiz items; CCNA §3.4 matches.
- **Shared labs:**
  - **Syntax:** `bash -n` passes for `preflight.sh` and every `.sh` in scope. Both topology YAMLs parse (7 and 8 nodes, 9 links each).
  - **Consistency:** interface names in `*.clab.yml` match every node config. Addressing is consistent across the README diagrams, configs and lessons. step-NN folders hold the same filenames as `base/`. Each step's prerequisites (OrbStack in 42, Docker/Containerlab in 43) are set up before use.
  - **Tools:** the network-multitool v0.10.0 Dockerfile includes iproute2, iputils (`ping -O`), tcpdump, bonding, iperf3 and busybox (traceroute).

## Sources and checks used

- **CCNA v2.0 blueprint:** https://learningcontent.cisco.com/documents/marketing/exam-topics/200-301_CCNA_v2.0_Exam_Topics_PDF.pdf
- **Containerlab:**
  - https://containerlab.dev/manual/kinds/frr/
  - https://containerlab.dev/cmd/tools/netem/set/
  - https://containerlab.dev/macos/
  - https://containerlab.dev/setup (script read)
  - GitHub releases API for srl-labs/containerlab
- **Image registries:** quay.io API (frrouting/frr tags and manifest); ghcr.io manifest for srl-labs/network-multitool:v0.10.0; network-multitool Dockerfile at tag v0.10.0.
- **FRR docs:** https://docs.frrouting.org/en/latest/vrrp.html and https://docs.frrouting.org/en/latest/ospfd.html
- **RFC 9568 text:** https://www.rfc-editor.org/rfc/rfc9568.txt
- **Linux source (torvalds/linux master):**
  - `drivers/net/bonding/bond_main.c`
  - `include/net/sock.h`
  - `drivers/net/veth.c`
  - `net/bridge/br_if.c`
- **IEEE:**
  - 802.3dj approval on 2026-12-09: https://techblog.comsoc.org/2026/12/12/what-the-ieee-802-3dj-standard-and-1-6tbe-mean-for-high-speed-lans-and-infiniband/ and https://www.techrepublic.com/article/news-ieee-1-6-tbps-ethernet-standard/
  - 802.1AXdz: https://1.ieee802.org/tsn/802-1axdz/
- **Arista cEOS arm64 EFT in 2025:** https://blog.ipspace.net/2025/02/arista-ceos-arm-apple-silicon/ (a third-party account)
- **Local checks:**
  - `python3 scripts/validate_labs.py` (9/9 in range, 94/94 overall)
  - `python3 scripts/audit_course.py` (no issues)
  - `bash -n` on all in-scope scripts
  - Ruby YAML parse of both topologies
  - every Java example run with OpenJDK 25
