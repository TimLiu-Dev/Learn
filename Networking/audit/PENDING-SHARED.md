# Pending shared-file changes (apply after wave 2)

Collected from fixer reports. Owner: main session.

## reference/cloud-and-k8s.html
- IPVS: "deprecated 1.35, off by default from 1.40, removal planned for 1.43" (per current docs).
- Gateway API section → Step 82 (0094-kubernetes-gateway-api-and-networkpolicy.html). ingress-nginx retirement: say "March 2026".

## reference/glossary.html
- `gateway-api`, `ingress` → Step 82.
- Add: NetworkPolicy, ClusterNetworkPolicy, HTTPRoute, GAMMA, ztunnel, waypoint proxy, HBONE, socket-LB, netkit, Hubble, EndpointSlice, kind.

## CURRICULUM.md / index descriptions
- Part 1 descriptions: see fixer reports for Steps 1–41 (pending CURRICULUM rewrite).
- Step 82 (0094): "Why Ingress was frozen and ingress-nginx retired; Gateway API roles, HTTPRoute precedence and GAMMA; default-deny NetworkPolicy with DNS and AND/OR gotchas; ClusterNetworkPolicy status; hands-on with kind, Cilium, Envoy Gateway and Hubble."
- Step 83: "eBPF, socket-LB and kube-proxy-free Cilium, with Hubble."
- Step 84: "Envoy, Istio sidecar vs ambient (ztunnel, waypoints, HBONE), SPIFFE mTLS."
- Step 85: "Mixed review of cloud, hybrid, overlay and Kubernetes networking, with four incident drills."

## Final passes
- `python3 scripts/build_nav.py`, `python3 scripts/sync_index.py`
- Rebalance quiz answer positions; rerun all checks.

## From the labs/infra report
- Glossary: `veth-pair` → Step 42. Add Netfilter hook (42), Policy routing (42), vtysh (43), netem (43), zebra (43).
- Step 42: "Linux namespaces, veth, nftables tracing and policy routing; set up your OrbStack Linux VM."
- Step 43: "Install Containerlab and run your first 4-router FRR lab: OSPF, ECMP, packet capture and failure with netem."
- Check for remaining "OrbStack (Step 43)" mentions (0052, 0053, labs/cloud-replica) → Step 42.

## From the cloud report (Steps 70–77)
- `labs/README.md` §5: `cloud-replica` row → Steps 70–77, "netns scripts (70–75) + small Containerlab FRR topologies (76–77)". The `wan` row should not list Step 76.
- `reference/cloud-and-k8s.html`: regional NAT gateway; default-NACL rules (rule 100 allow + `*` deny; custom NACL `*` deny only); TGW route priority (longest prefix → DX gateway over VPN → AS path/MED); DX latency "consistent", not "sub-ms".
- Glossary additions: regional NAT gateway, egress-only IGW, appliance mode, TGW association/propagation, Cloud WAN, VPC Lattice, resource endpoint, untracked connection, VPC Block Public Access, SONiC, P4/P4Runtime, BGP-nearest, origin shield, DNS steering, transit VIF (one-line definitions are in the cloud fixer's report; write them fresh if needed).
- Descriptions:
  - 70: "SDN in 2027: OpenFlow's fate, intent controllers, SONiC/P4, cloud overlays; be the controller in OVS."
  - 71: "VPC design: CIDR planning, reserved IPs, AZs, dual-stack; build a VPC in netns."
  - 72: "Egress: IGW, zonal/regional/private NAT, IPv6 egress, costs."
  - 73: "Security groups vs NACLs: state, ephemeral ports, conntrack limits."
  - 74: "Peering vs Transit Gateway: route tables, appliance mode, Cloud WAN."
  - 75: "PrivateLink and endpoints: private DNS, overlapping CIDRs, endpoint policies."
  - 76: "Direct Connect + VPN: TGW route priority, BFD, resiliency models."
  - 77: "Anycast vs DNS-steered CDNs, origin shield, PoP draining."

## From the security/QoS/AI/observability report (Steps 58–64)
- Done already: the `.tab-buttons` code-tab variant (30 lessons) is now supported in `code-tabs.js` and `course.css`; `labs/wan/base/branch.conf` netmask comment fixed.
- `labs/evpn/README.md`, Step 62 row: "base only; live tc incast/ECN demo on leaf4 eth3 and VXLAN source-port entropy capture."
- `labs/auto/README.md`: mention the Step 64 observability stack (`labs/auto/step-64`).
- RESOURCES.md, AI/ML gap → filled:
  - [UEC specification history](https://ultraethernet.org/specification-history/)
  - [UE Specification 1.1 (PDF)](https://ultraethernet.org/wp-content/uploads/sites/20/2026/10/UE-Specification-1.1.pdf)
  - UEC overview, arXiv 2508.08906
  - Gangidi et al., SIGCOMM 2024 (Meta RoCE), doi 10.1145/3651890.3672233
  - DCQCN, SIGCOMM 2015, doi 10.1145/2785956.2787484
  - Guo et al., SIGCOMM 2016, doi 10.1145/2934872.2934908
  - IEEE 802.1Qbb / 802.1Qaz
  - nccl-tests PERFORMANCE.md
  - NANOG 93 "Networking for AI"
- Glossary additions:
  - QoS: trust-boundary, LLQ, bufferbloat, ECN, FQ-CoDel, L4S, hierarchical QoS.
  - Firewalls: conntrack, ACL wildcard mask, egress filtering.
  - VPNs: DPD, PFS, route-based VPN, XFRM interface.
  - NGFW: JA4, SASE/SSE, Suricata.
  - AI fabrics: all-reduce/collective, RDMA, RoCEv2 (UDP 4791), PFC (802.1Qbb), PFC headroom, DCQCN, incast, rail-optimized, packet spraying, Ultra Ethernet/UET, InfiniBand.
  - Telemetry and observability: syslog severity, Counter64/ifHCInOctets, sFlow (6343), IPFIX (RFC 7011, 4739), gNMI subscription modes, Prometheus, PromQL rate, histogram, cardinality, SLI/SLO/error budget, OpenTelemetry/OTLP (4317/4318), Grafana.
  - Retag `sd-wan` → Step 60.
- To verify later: the IOS XE MDT and SNMPv3 snippets in 0049/0092 were written from memory, so check them against Cisco docs.
- Descriptions:
  - 58: "Stateless ACLs vs conntrack; asymmetric routing, ICMP, state exhaustion, HA sync, egress filtering; nftables firewall in the wan lab."
  - 59: "IKEv2/IPsec (exchanges, NAT-T, PFS, DPD, overhead), route-based VPNs and BGP over IPsec, WireGuard, PQC; strongSwan beside WireGuard."
  - 60: "NGFW, IDS/IPS and Suricata rules, JA4/ECH/QUIC visibility, SD-WAN app-aware routing, SASE = SD-WAN + SSE."
  - 61: "DSCP and RFC 4594, trust boundaries, LLQ under hierarchical shaping, policing vs shaping, ECN/FQ-CoDel/L4S."
  - 62 (new): "AI training traffic, RoCEv2, PFC/ECN/DCQCN and failure modes, incast, rails, packet spraying and Ultra Ethernet, IB vs Ethernet."
  - 63: "Syslog severities, SNMP/IF-MIB and SNMPv3, NetFlow/IPFIX vs sFlow, gNMI SAMPLE/ON_CHANGE on SR Linux."
  - 64 (new): "Prometheus/PromQL/Grafana/alerts over gNMI and SNMP, flows, OTel Collector, network SLOs, cardinality."

## From the campus/Wi-Fi/multicast/design report (Steps 65–69)
- Done already: preflight multicast-routing check; labs/README kernel line updated. The evpn row's "93" means Step 93 (Capstone 2 = 0087), which is correct.
- `labs/l2/README.md`, Step 65 row: "FreeRADIUS container on the clab network, locked bridge port, hand-built snooping/DAI with tc."
- `labs/routing/README.md`:
  - Step 67: "PIM-SM + IGMPv3 on LAN-A, static RP r3, sw1 snooping, mcjoin."
  - Step 69: "break-fix: three hidden faults (see lesson)". Don't name the faults in the README; the README must not give the answers away.
- `labs/evpn/README.md`, add Step 68: "BFD on fabric sessions; netem gray failure of a spine."
- Glossary additions:
  - Step 65: TACACS+ (TCP 49, MD5-obfuscated; RFC 9887 TLS 1.3 on TCP 300), RadSec (TCP 2083), Blast-RADIUS (CVE-2024-3596), DHCP snooping, DAI, IP Source Guard, RA guard, MAB, NTS (RFC 8915), ZTNA.
  - Step 66: MLO, OFDMA, BSS colouring, DFS, SAE-H2E, OWE, PMF, CAPWAP.
  - Step 67: MLD, PIM-SM, RPF check, Rendezvous Point, SSM, IGMP snooping, solicited-node multicast.
  - Step 68: oversubscription, failure domain, shared fate, collapsed core, routed access, OOB management, source of truth, microsegmentation, N+1 vs 2N.
  - Retag `clos-spine-leaf-fabric` → Step 57.
- Descriptions:
  - 65: "802.1X, RADIUS vs TACACS+, Blast-RADIUS; FreeRADIUS + radtest lab, port locking, DHCP snooping/DAI built by hand against real ARP and DHCP attacks; NTS and ZTNA."
  - 66: "Wi-Fi as a shared medium: 2.4/5/6 GHz channel plans, Wi-Fi 6/7 (MLO, 320 MHz, 4K-QAM), WPA3/SAE-H2E/OWE, roaming with 802.11k/v/r; read your Mac's link with system_profiler and wdutil."
  - 67: "Multicast groups and MACs (IPv4 23-bit, IPv6 33:33), IGMPv3/MLD and snooping, PIM-SM RP→SPT, RPF and SSM; FRR PIM on the routing lab."
  - 68 (new): "Design as defended trade-offs: campus tiers, Clos sizing and oversubscription, WAN/SD-WAN/cloud patterns, HA without shared fate, addressing, segmentation, OOB and source of truth; design a small enterprise."
  - 69: "Interleaved review of Steps 42–68 plus Part 1, four incident drills, and a Containerlab break-fix with hidden redundancy faults."
- Re-check at the end: 0050's MPLS L3VPN review item against the finished 0090.

## From the BGP/overlay/MPLS report (Steps 52–57)
- Done already: preflight loads the MPLS modules and checks `mpls_iptunnel`. The "950,000" figure in 0050 is gone after its rebuild.
- `labs/bgp/README.md`: rows for Steps 52–55, plus `step-55-vrflite`; Step 55 needs `mpls_router` and `mpls_iptunnel`.
- `labs/evpn/README.md`: Steps 56/57 implemented (no multihoming in the lab); h3/h4 move to 10.10.200.0/24.
- Glossary:
  - Step 55: VRF, VRF-lite, RD, RT, VPNv4/MP-BGP, PE/P/CE, LDP, PHP, prefix-list, route-map.
  - Step 52: RFC 8212/ebgp-requires-policy, AS_TRANS 23456, next-hop-self.
  - Step 53: communities (standard/large/extended).
  - Step 54: RTR, ROV, BGP roles/OTC, ASPA (draft), maxLength.
  - Steps 56–57: VNI, BUM, head-end replication, flood-and-learn, Geneve, GRE, L3VNI, symmetric IRB, router MAC, ARP suppression, ESI, designated forwarder.
  - Fix: `mpls` → Step 55; `vxlan` overhead "50 B over IPv4, 70 B over IPv6".
- ENCOR badges (0042/0043 §3.2.c, 0090 §2.2.a) came from search snippets, so re-check them against the ENCOR v1.2 blueprint PDF.
- Descriptions:
  - 52: "ASNs (4-byte, private), path vector, BGP messages, FSM and timers, eBGP vs iBGP, next-hop-self and route reflectors; read Route Views and bring up eBGP in FRR."
  - 53: "Transit vs peering, attributes, the full best-path order, LOCAL_PREF/prepending/communities, RFC 8212, export filters and max-prefix; hands-on policy lab."
  - 54: "Hijacks, forged origins and leaks; RPKI ROV and what it misses; IRR, RFC 9234 roles, ASPA, BGPsec; hijack and defend in FRR with StayRTR."
  - 55 (new): "VRFs on Linux and FRR, route-maps and redistribution pitfalls, MPLS labels, RFC 4364 L3VPN (RD, RT, VPNv4), SR-MPLS/SRv6; VRF-lite and MPLS L3VPN labs."
  - 56: "Why overlays: VXLAN header, 50/70-byte overhead, no fragmentation, flood-and-learn vs multicast vs head-end replication, Geneve and GRE; static VXLAN on the FRR fabric."
  - 57: "EVPN route types 1–5, ARP suppression, symmetric IRB with L3VNI and anycast gateway, multihoming (ESI, DF) replacing MLAG; multi-subnet EVPN fabric in FRR."

## From the automation report (Steps 86–89, 92)
- Already done: `.tab-buttons` support, so the report's request for it is moot. 0086 is Step 92, with files in `labs/auto/step-92/`.
- `labs/auto/README.md`:
  - Netmiko/frr1 row: "no FRR driver; in the lab use `docker exec clab-auto-frr1 vtysh -c '…'` (on real FRR servers: Netmiko `linux` + vtysh)".
  - Ansible/frr1 row: "frr1 BGP comes from `step-88/frr1.conf`".
  - Steps list: add 92.
- `labs/README.md` §5, `auto` row: add Step 92.
- Title of 0086 in index and order: "Outage Autopsy 3: Automation Blast Radius & Config Cascades".
- Glossary:
  - Step 86: OpenConfig, RESTCONF (RFC 8040), candidate datastore.
  - Step 87: Netmiko, NAPALM, Nornir.
  - Step 88: resource module, Ansible collection.
  - Step 89: OpenTofu, mock provider, Batfish.
  - Step 92: canary deployment, dead-man timer, retry storm/metastable failure. (OOB management already comes from Step 68.)
- Descriptions:
  - 86: "YANG; NETCONF candidate and confirmed commit (session loss, persist); RESTCONF; gNMI Get/Set/Subscribe with ncclient and gnmic on SR Linux."
  - 87: "Netmiko, NAPALM and Nornir on SR Linux and FRR: who talks to what, fleet timing maths, idempotent diffs, uv environments."
  - 88: "Ansible for networks: connection plugins, inventory, collections and resource modules, check/diff, serial with max_fail_percentage and a health gate (nokia.srlinux)."
  - 89: "Terraform/OpenTofu: state and S3 lockfile, reading JSON plans, `tofu test` with mock providers, a Java plan gate, Batfish."
  - 92: "Autopsy of Rogers 2022, Cloudflare 2022 and Cloudflare 2025 config cascades; drill: canary, health gate and dead-man timer on SR Linux."

## From the switching/IGP report (Steps 44–51)
- 0079 (Step 57): add the question removed from 0077 as a recall prompt or quiz item: "Why do EVPN fabrics replace FHRP with a distributed anycast gateway?" (Every leaf owns the same gateway IP+MAC, so hosts route at their own leaf with no hairpin.)
- `labs/routing/README.md`, Step 49 row: "addresses only; the learner adds OSPF and puts LAN-B (r4 eth4) in area 1 interactively". Also list steps 50 (VRRP + macvlan) and 51 (IS-IS + BFD).
- `labs/l2/README.md`: steps 45 (flat LAN), 46/47 (base; r1 without subinterfaces), 48 (802.3ad bond sw1–sw2).
- Titles: 0077 → "First-Hop Redundancy: HSRP and VRRP"; 0078 → "IS-IS, BFD, ECMP and Segment Routing".
- Glossary:
  - Corrections: IS-IS ("favoured in SP backbones; most DC fabrics use eBGP"); bridge ID ("4-bit priority + 12-bit VLAN ID + MAC").
  - Additions:
    - Step 44: PAM4, FEC, 802.1AX.
    - Step 45: storm control, cut-through.
    - Step 46: DTP, QinQ, voice VLAN.
    - Step 48: RSTP, MSTP, PortFast, BPDU Guard, Root Guard, Loop Guard, UDLD.
    - Step 49: ABR, NSSA, reference bandwidth.
    - Step 50: HSRP, VRRP, gratuitous ARP.
    - Step 51: DIS, NET, ECMP polarization, TI-LFA.
- Descriptions:
  - 44: "Optics in 2027 (QSFP-DD/OSFP, PAM4+FEC, 400ZR, 802.3dj), fibre hygiene, interface errors, LACP (802.1AX); bond lab."
  - 45: "MAC learning, flooding, cut-through vs store-and-forward, storm control, port security; first switch lab."
  - 46: "802.1Q, trunks and native VLAN, voice VLAN, pruning outages, VLAN hopping/DTP, QinQ."
  - 47: "Router-on-a-stick vs SVIs, migrating between them, what really happens at L3."
  - 48: "802.1t bridge ID, STP/RSTP/MSTP, PortFast and the guards, UDLD; root steal and BPDU Guard lab."
  - 49: "Adjacency states, LSA types, areas, network types, reference bandwidth, auth, OSPFv3, ExStart MTU."
  - 50: "Virtual IP/MAC + GARP, HSRP vs VRRP, RFC 9568 timers, preemption, tracking, STP-root alignment."
  - 51: "IS-IS vs OSPF, BFD detection-time maths, ECMP hashing/polarization, eBGP underlays, SR/TI-LFA."

## Verification results (2026-12-21)
- ENCOR v1.2 badges are correct per Cisco's exam-topics PDF: §3.2.c covers eBGP, including best-path selection (0042/0043), and §2.2.a covers VRF (0090).
- IOS XE MDT (0092) and SNMPv3 (0049) snippets match the Cisco IOS XE 17.15 Programmability guide, the Catalyst 9300 26.x SNMP guide and FN72509. No changes were needed.
