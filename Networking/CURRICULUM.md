# Course Curriculum: the 94-Step Map (2027 NetEng-Accelerated Edition)

Designed to take a **Junior Android Developer** to **Mid-Level Network / Cloud Network / NetDevOps Engineer in 2027** and **Senior-Level Network Engineering + CCNP Enterprise into 2028**, benchmarked against `roadmap.sh/network-engineer`, **Cisco CCNA 200-301 v2.0** (live 2027-02-03), and **Cisco CCNP ENCOR 350-401 v1.2**.

## How to use this map
- **Learners see Step N.** Steps keep their stable `1–94` numbers from `scripts/lesson-order.txt` (matching every `labs/*/step-NN` folder and glossary tag), while `index.html` and `assets/progress.js` guide you along the **4-Stage NetEng-Accelerated Study Order** below by default (or toggle to sequential `1→94` anytime).
- **Every step runs the same loop:** read, run the hands-on steps (macOS Terminal in Part 1, OrbStack Linux VM + Containerlab in Part 2), pass the graded Java 25 lab, take the persisted quiz, write the free-recall + spaced-review answers from memory, read the primary source, and click **Mark Step N complete** right inside the lesson.
- **Pace:** **6–8 hours a week** (~165–200 hours total: 60–90 min per Part 1 step, 90–180 min per Part 2 step — finishing all 94 steps in ~26 weeks, Jan–Aug 2027).
- **Row format:** Step N · Title — what it covers (CCNA v2.0 blueprint sections where mapped). ✦ marks the five sessions added in v4 (Steps 55, 62, 64, 68, 82).

## Recommended 4-Stage Study Order & 2027 Certification Milestones (`MISSION.md`)
| Stage & Window (6–8 h/wk) | Steps to Complete | Certification / Career Milestone |
|---|---|---|
| **Stage 1 · Foundations** (~Weeks 1–5, Jan–early Feb 2027) | `Steps 1–24` → `Steps 30–32` → `Step 39` *(28 steps)* | Pass free **CompTIA Network+ (`N10-009`)** self-check in [`reference/cert-roadmap-2027.html`](reference/cert-roadmap-2027.html) (save \$399 exam fee) |
| **Stage 2 · Core NetEng & CCNA** (~Weeks 6–14, Feb–Apr 2027) | `Steps 42–69` *(28 steps; skim Step 88 & Step 92 §6 before exam day)* | **Pass Cisco CCNA `200-301 v2.0` (~May 2027)** + publish FRR/Containerlab OSPF & EVPN labs |
| **Stage 3 · Cloud, K8s, NetDevOps & Hybrid Capstone 2** (~Weeks 15–22, May–Jul 2027) | `Steps 70–94` *(25 steps, incl. Outage Autopsies, Capstone 2 & Final Exam)* | **Publish Capstone 2 Multi-Site Hybrid Fabric repo → Apply for Mid-Level NetEng / Cloud NetEng / NetDevOps roles (~Jul–Aug 2027)** |
| **Stage 4 · App/Mobile Edge & Capstone 1** (~Weeks 23–26, Aug 2027) | `Steps 25–29` → `Steps 33–38` → `Steps 40–41` *(13 steps)* | **Publish Capstone 1 (Java 25 virtual-thread HTTP/1.1 server + `/api/*` proxy + `SIGTERM` drain)** |
| **Stage 5 · CCNP Enterprise** (Sep 2027 – H1 2028) | Targeted lab review + Cisco ENCOR / concentration practice | **Pass CCNP `350-401 ENCOR v1.2` (~Q4 2027)** + **`300-435 ENAUTO` / `300-410 ENARSI` / `300-440 ENCC`** *(or AWS `ANS-C01`)* in **H1 2028** |

---

## Part 1 · Senior Software Developer & Systems Networking (Steps 1–41)

### Module 1A · Foundations (Steps 1–3)

- **Step 1 · [Packets and Delay](lessons/0001-packets-and-delay.html)** — Packet switching, the four delays (transmission, propagation, queuing, processing), latency vs bandwidth vs throughput, and the bandwidth-delay product.
- **Step 2 · [Layers and Encapsulation](lessons/0002-layers-and-encapsulation.html)** — Why layers exist, the 5-, 7- and 4-layer models, encapsulation and its overhead, and your first packet capture. (CCNA v2.0 §2.4)
- **Step 3 · [Review: Foundations](lessons/0003-review-foundations.html)** — Retrieval practice on Steps 1–2: explain from memory, mixed questions, a slow-page bottleneck classifier and interview phrasing.

### Module 1B · Link & Internet Layers (Steps 4–12)

- **Step 4 · [MAC Addresses and Frames](lessons/0004-mac-addresses-and-frames.html)** — MAC addresses and OUIs, the Ethernet II frame, how switches learn and flood, and why a MAC address only lasts one hop. (CCNA v2.0 §2.4)
- **Step 5 · [IPv4 and ICMP](lessons/0005-ipv4-and-icmp.html)** — IPv4 addresses, IP's best-effort promise, the header, TTL, ICMP errors, and MTU, DF and fragmentation. (CCNA v2.0 §2.4)
- **Step 6 · [Subnets and CIDR](lessons/0006-subnets-and-cidr.html)** — Prefixes and masks in three spellings, the AND method, same subnet or via the gateway, and where "class C" comes from. (CCNA v2.0 §1.3, §1.6)
- **Step 7 · [ARP](lessons/0007-arp.html)** — ARP request and reply, the cache, why ARP stays inside your subnet, ARP's lack of authentication and NDP; catch an exchange. (CCNA v2.0 §1.6)
- **Step 8 · [DHCP](lessons/0008-dhcp.html)** — Talking without an address: Discover, Offer, Request, Ack, lease timers and renewal, relay agents, and the tell-tale 169.254.
- **Step 9 · [Routing](lessons/0009-routing.html)** — Forwarding vs routing, the routing table, longest-prefix match and default routes, and how traceroute makes each router identify itself.
- **Step 10 · [NAT](lessons/0010-nat.html)** — Private addresses, NAT/PAT translation state, what NAT breaks, NAT on top of NAT (CGNAT); find your own NATs.
- **Step 11 · [IPv6](lessons/0011-ipv6.html)** — Reading IPv6 addresses, address types, SLAAC, Neighbor Discovery replacing ARP, the simpler header and life without NAT.
- **Step 12 · [Mixed review: Steps 1–11](lessons/0012-review-link-and-internet.html)** — Interleaved practice: the hop-by-hop packet journey, a subnet sprint, break-fix triage and interview practice.

### Module 2 · Transport & Sockets (Steps 13–20)

- **Step 13 · [Ports and Sockets](lessons/0013-ports-and-sockets.html)** — The 5-tuple, port ranges, what a socket really is, and how the kernel demultiplexes connections; inspect your Mac's sockets.
- **Step 14 · [UDP: The Minimal Transport](lessons/0014-udp.html)** — The 8-byte UDP header, message vs stream semantics, and why real-time systems choose an unreliable transport.
- **Step 15 · [TCP Connections: Handshake, Teardown, and TIME_WAIT](lessons/0015-tcp-connections.html)** — The TCP header, three-way handshake, FIN vs RST teardown, TIME_WAIT and 2MSL, CLOSE_WAIT; capture a handshake.
- **Step 16 · [TCP Reliability: Sequence Numbers and ACKs](lessons/0016-tcp-reliability.html)** — Sequence numbers that count bytes, cumulative ACKs, SACK, and loss detection by retransmission timeout vs fast retransmit.
- **Step 17 · [TCP Flow & Congestion Control](lessons/0017-tcp-flow-and-congestion.html)** — Receive window vs congestion window, the bandwidth-delay product and window scaling, slow start, CUBIC and BBR.
- **Step 18 · [Transport Dilemmas: Nagle, Delayed ACKs, and Head-of-Line Blocking](lessons/0018-tcp-dilemmas.html)** — Nagle vs delayed ACK and the 200 ms stall, coalescing writes and TCP_NODELAY, keepalive, and TCP head-of-line blocking.
- **Step 19 · [Sockets in Code: Raw TCP Server](lessons/0019-tcp-sockets-in-code.html)** — The Berkeley sockets API in Java, a multithreaded raw TCP server, virtual threads, and framing a byte stream.
- **Step 20 · [Review: Transport Layer Mastery](lessons/0020-review-transport.html)** — Mixed review of ports, UDP, TCP handshakes, congestion control and framing, with connection-failure triage and interview drills.

### Module 3A · DNS & HTTP/Web Protocols (Steps 21–29)

- **Step 21 · [DNS Architecture](lessons/0021-dns-architecture.html)** — The naming tree, root, TLD and authoritative servers, recursive vs iterative resolution; trace from the root with dig +trace.
- **Step 22 · [DNS in Practice: Records, Caching and Security](lessons/0022-dns-in-practice.html)** — Record types including SVCB/HTTPS, the zone-apex CNAME trap, TTLs and negative caching, DNSSEC, and DoT/DoH/DoQ.
- **Step 23 · [HTTP/1.1 Message Anatomy](lessons/0023-http1-anatomy.html)** — Request and status lines, headers and CRLF framing, the mandatory Host header, keep-alive and chunked encoding; speak HTTP with nc.
- **Step 24 · [HTTP Semantics: Methods and Caching](lessons/0024-http-semantics.html)** — Safe vs idempotent methods, status code families, Cache-Control, ETags and conditional requests; get a real 304.
- **Step 25 · [Statelessness, Cookies, and State](lessons/0025-cookies-and-state.html)** — How stateless HTTP keeps logins: the cookie handshake, HttpOnly, Secure and SameSite, CSRF, and session IDs vs JWTs.
- **Step 26 · [Browser Security: SOP and CORS](lessons/0026-cors-and-sop.html)** — The Same-Origin Policy, what CORS relaxes, simple vs preflighted requests, and fixing CORS errors on the server.
- **Step 27 · [HTTP/2: Binary Framing & Multiplexing](lessons/0027-http2.html)** — Why HTTP/1.1 hit a wall: binary framing, multiplexed streams on one connection, HPACK, and the TCP head-of-line limit.
- **Step 28 · [HTTP/3 and QUIC](lessons/0028-http3-and-quic.html)** — QUIC over UDP: a combined transport and TLS handshake, connection IDs that survive roaming, independent streams; HTTP/3 with curl.
- **Step 29 · [Real-Time Web: WebSockets and SSE](lessons/0029-realtime-web.html)** — Polling vs Server-Sent Events vs WebSockets: the upgrade handshake, bidirectional messages, and when each fits.

### Module 3B · TLS, RPC & Client Resilience (Steps 30–35)

- **Step 30 · [Cryptographic Foundations for Networking](lessons/0030-crypto-foundations.html)** — Hashes, MACs and AEAD, symmetric vs asymmetric keys, Diffie-Hellman forward secrecy, and the 2027 post-quantum hybrid key share.
- **Step 31 · [PKI, Certificates, and Chains of Trust](lessons/0031-pki-and-certificates.html)** — Digital signatures, X.509 certificates, chains of trust, revocation in 2027 (CRLs are back), shrinking lifetimes and ACME automation.
- **Step 32 · [The TLS 1.3 Handshake & HTTPS](lessons/0032-tls13-handshake.html)** — The 1-RTT handshake with the X25519MLKEM768 key share, SNI and Encrypted Client Hello, 0-RTT replay risk, and SSLKEYLOGFILE decryption.
- **Step 33 · [High-Performance RPC: REST vs gRPC](lessons/0033-grpc-and-rpc.html)** — JSON vs Protocol Buffers, gRPC over HTTP/2, the four streaming models, deadlines and what seniors configure in production.
- **Step 34 · [Resilient Client Architecture](lessons/0034-client-resilience.html)** — The fallacies of distributed computing, connect vs read timeouts, connection pools, retries with backoff and jitter, and circuit breakers.
- **Step 35 · [Review: Web Protocols and Developer Networking](lessons/0035-review-developer-track.html)** — Mixed review of DNS, HTTP/1.1–3, WebSockets, TLS 1.3, gRPC and client resilience, ending in an architecture gauntlet.

### Module 3C · Senior Dev Edge & Capstone 1 (Steps 36–41)

- **Step 36 · [Mobile, Android & Edge Client Networking](lessons/0073-mobile-and-edge-networking.html)** — Happy Eyeballs v2 (RFC 8305), OkHttp 5 vs Cronet/HttpEngine, radio wake-ups, QUIC connection migration, captive portals, and Certificate Transparency over pinning.
- **Step 37 · [Reverse Proxies, L7 Routing & Graceful Draining](lessons/0074-reverse-proxies-and-graceful-draining.html)** — What a reverse proxy changes on the wire, CL.TE/TE.CL request smuggling, rate limiting and load shedding, idle-timeout 502s and SIGTERM draining.
- **Step 38 · [Capstone: The URL Question](lessons/0066-the-url-question.html)** — From Enter to pixels in 2027: DNS with HTTPS records, address choice, the path to the edge, TCP+TLS or QUIC, and what happens behind the edge.
- **Step 39 · [The Network Diagnostic Playbook](lessons/0067-network-diagnostic-playbook.html)** — Layer-by-layer triage, the socket-error Rosetta Stone with the Java exceptions you'll see, refusal vs timeout, and a five-minute terminal runbook.
- **Step 40 · [Capstone 1 (Part A): Raw-Socket HTTP/1.1 Server](lessons/0068-project-raw-socket-http-server-1.html)** — Read bytes off a TCP socket, find where the request head ends, parse it per RFC 9112 and answer with correct status codes.
- **Step 41 · [Capstone 1 (Part B): Virtual Threads, Reverse Proxy & Graceful Draining](lessons/0069-project-raw-socket-http-server-2.html)** — One virtual thread per connection, keep-alive, safe static files, /healthz, an /api/* reverse proxy with X-Forwarded-For, and zero-drop SIGTERM shutdown.

---

## Part 2 · Senior Network Engineer, Cloud & NetDevOps (Steps 42–94)

### Module 4A · Linux Stack, Lab Platform & Physical Layer (Steps 42–44)

- **Step 42 · [Linux Networking: iproute2, netns & nftables](lessons/0075-linux-networking-and-iproute2.html)** — Linux namespaces, veth, nftables tracing and policy routing; set up your OrbStack Linux VM.
- **Step 43 · [Network Lab Emulation: Containerlab, FRR & GNS3/EVE-NG](lessons/0076-network-lab-emulation-containerlab.html)** — Install Containerlab and run your first 4-router FRR lab: OSPF, ECMP, packet capture and failure with netem.
- **Step 44 · [Physical Media & Optics](lessons/0036-physical-media-and-optics.html)** — Optics in 2027 (QSFP-DD/OSFP, PAM4+FEC, 400ZR, 802.3dj), fibre hygiene, interface errors, LACP (802.1AX); bond lab. (CCNA v2.0 §1.1, §2.1.c)

### Module 4B · Enterprise Switching, IGP & FHRP (Steps 45–51)

- **Step 45 · [Enterprise Switching & CAM Tables](lessons/0037-enterprise-switching.html)** — MAC learning, flooding, cut-through vs store-and-forward, storm control, port security; first switch lab. (CCNA v2.0 §2.4, §4.7.c, §4.7.e)
- **Step 46 · [VLANs & 802.1Q Trunking](lessons/0038-vlans-and-8021q.html)** — 802.1Q, trunks and native VLAN, voice VLAN, pruning outages, VLAN hopping/DTP, QinQ. (CCNA v2.0 §2.1.b, §2.2)
- **Step 47 · [Inter-VLAN Routing: ROAS vs L3 Switches](lessons/0039-inter-vlan-routing.html)** — Router-on-a-stick vs SVIs, migrating between them, what really happens at L3. (CCNA v2.0 §2.1.a, §2.1.d)
- **Step 48 · [Spanning Tree Protocol: 802.1D & RSTP](lessons/0040-spanning-tree-protocol.html)** — 802.1t bridge ID, STP/RSTP/MSTP, PortFast and the guards, UDLD; root steal and BPDU Guard lab. (CCNA v2.0 §2.1.c, §2.5)
- **Step 49 · [Enterprise IGP: OSPF](lessons/0041-ospf-routing.html)** — Adjacency states, LSA types, areas, network types, reference bandwidth, auth, OSPFv3, ExStart MTU. (CCNA v2.0 §3.1, §3.3)
- **Step 50 · [First-Hop Redundancy: HSRP and VRRP](lessons/0077-fhrp-hsrp-vrrp-and-anycast-gw.html)** — Virtual IP/MAC + GARP, HSRP vs VRRP, RFC 9568 timers, preemption, tracking, STP-root alignment. (CCNA v2.0 §3.4)
- **Step 51 · [IS-IS, BFD, ECMP and Segment Routing](lessons/0078-isis-bfd-and-ecmp-resilience.html)** — IS-IS vs OSPF, BFD detection-time maths, ECMP hashing/polarization, eBGP underlays, SR/TI-LFA.

### Module 4C · BGP, MPLS, Overlays & Data-Centre Fabrics (Steps 52–57)

- **Step 52 · [BGP Fundamentals: Global Peering](lessons/0042-bgp-fundamentals.html)** — ASNs (4-byte, private), path vector, BGP messages, FSM and timers, eBGP vs iBGP, next-hop-self and route reflectors; read Route Views and bring up eBGP in FRR. (CCNA v2.0 §3.1)
- **Step 53 · [BGP Attributes & Path Selection](lessons/0043-bgp-attributes-and-peering.html)** — Transit vs peering, attributes, the full best-path order, LOCAL_PREF/prepending/communities, RFC 8212, export filters and max-prefix; hands-on policy lab.
- **Step 54 · [Routing Security: Hijacks & RPKI](lessons/0044-routing-security-and-rpki.html)** — Hijacks, forged origins and leaks; RPKI ROV and what it misses; IRR, RFC 9234 roles, ASPA, BGPsec; hijack and defend in FRR with StayRTR.
- **Step 55 · [MPLS L3VPN, VRFs & Route Policy](lessons/0090-mpls-l3vpn-vrfs-and-route-policy.html)** ✦ **new** — VRFs on Linux and FRR, route-maps and redistribution pitfalls, MPLS labels, RFC 4364 L3VPN (RD, RT, VPNv4), SR-MPLS/SRv6; VRF-lite and MPLS L3VPN labs.
- **Step 56 · [Overlay Networks: GRE & VXLAN](lessons/0047-overlay-encapsulation-vxlan.html)** — Why overlays: VXLAN header, 50/70-byte overhead, no fragmentation, flood-and-learn vs multicast vs head-end replication, Geneve and GRE; static VXLAN on the FRR fabric.
- **Step 57 · [MP-BGP EVPN & Spine-Leaf Clos Fabrics](lessons/0079-bgp-evpn-and-spine-leaf-fabrics.html)** — EVPN route types 1–5, ARP suppression, symmetric IRB with L3VNI and anycast gateway, multihoming (ESI, DF) replacing MLAG; multi-subnet EVPN fabric in FRR.

### Module 4D · Security, QoS, AI Fabrics, Telemetry, Campus & Design (Steps 58–69)

- **Step 58 · [Perimeter Firewalls & Stateful Inspection](lessons/0045-perimeter-firewalls.html)** — Stateless ACLs vs conntrack; asymmetric routing, ICMP, state exhaustion, HA sync, egress filtering; nftables firewall in the wan lab. (CCNA v2.0 §4.6)
- **Step 59 · [Enterprise VPNs: IPsec & WireGuard](lessons/0046-enterprise-vpns.html)** — IKEv2/IPsec (exchanges, NAT-T, PFS, DPD, overhead), route-based VPNs and BGP over IPsec, WireGuard, PQC; strongSwan beside WireGuard. (CCNA v2.0 §4.5)
- **Step 60 · [NGFW, IDS/IPS & Enterprise SD-WAN Architecture](lessons/0089-ngfw-ids-ips-and-sdwan.html)** — NGFW, IDS/IPS and Suricata rules, JA4/ECH/QUIC visibility, SD-WAN app-aware routing, SASE = SD-WAN + SSE.
- **Step 61 · [Quality of Service: DSCP & Queuing](lessons/0048-quality-of-service.html)** — DSCP and RFC 4594, trust boundaries, LLQ under hierarchical shaping, policing vs shaping, ECN/FQ-CoDel/L4S.
- **Step 62 · [AI/ML Data-Centre Fabrics: RoCEv2 & Lossless Ethernet](lessons/0091-ai-ml-datacenter-fabrics.html)** ✦ **new** — AI training traffic, RoCEv2, PFC/ECN/DCQCN and failure modes, incast, rails, packet spraying and Ultra Ethernet, IB vs Ethernet.
- **Step 63 · [Network Telemetry: SNMP, Syslog, Flows & gNMI](lessons/0049-network-telemetry.html)** — Syslog severities, SNMP/IF-MIB and SNMPv3, NetFlow/IPFIX vs sFlow, gNMI SAMPLE/ON_CHANGE on SR Linux. (CCNA v2.0 §5.4, §5.6)
- **Step 64 · [Network Observability: Prometheus, Grafana, sFlow & OpenTelemetry](lessons/0092-network-observability.html)** ✦ **new** — Prometheus/PromQL/Grafana/alerts over gNMI and SNMP, flows, OTel Collector, network SLOs, cardinality.
- **Step 65 · [802.1X, AAA (RADIUS/TACACS+), L2 Defenses & ZTNA](lessons/0080-campus-access-security-8021x-aaa.html)** — 802.1X, RADIUS vs TACACS+, Blast-RADIUS; FreeRADIUS + radtest lab, port locking, DHCP snooping/DAI built by hand against real ARP and DHCP attacks; NTS and ZTNA. (CCNA v2.0 §4.1, §4.7)
- **Step 66 · [Enterprise Wireless: 802.11 RF, CSMA/CA, WPA3 & Wi-Fi 7](lessons/0088-enterprise-wireless-wifi-and-rf.html)** — Wi-Fi as a shared medium: 2.4/5/6 GHz channel plans, Wi-Fi 6/7 (MLO, 320 MHz, 4K-QAM), WPA3/SAE-H2E/OWE, roaming with 802.11k/v/r; read your Mac's link with system_profiler and wdutil. (CCNA v2.0 §1.5, §1.6)
- **Step 67 · [IP Multicast: IGMP, MLD, Snooping & PIM-SM](lessons/0081-ip-multicast-essentials.html)** — Multicast groups and MACs (IPv4 23-bit, IPv6 33:33), IGMPv3/MLD and snooping, PIM-SM RP→SPT, RPF and SSM; FRR PIM on the routing lab.
- **Step 68 · [Network Design & Architecture: Campus, DC, WAN & HA](lessons/0093-network-design-and-architecture.html)** ✦ **new** — Design as defended trade-offs: campus tiers, Clos sizing and oversubscription, WAN/SD-WAN/cloud patterns, HA without shared fate, addressing, segmentation, OOB and source of truth; design a small enterprise. (CCNA v2.0 §1.3)
- **Step 69 · [Mixed Review: Network Engineering (Steps 42–68)](lessons/0050-review-network-engineering.html)** — Interleaved review of Steps 42–68 plus Part 1, four incident drills, and a Containerlab break-fix with hidden redundancy faults.

### Module 5 · Cloud VPC, Kubernetes, eBPF & Edge (Steps 70–85)

- **Step 70 · [SDN Fundamentals: Control & Data Planes](lessons/0051-sdn-fundamentals.html)** — SDN in 2027: OpenFlow's fate, intent controllers, SONiC/P4, cloud overlays; be the controller in OVS. (CCNA v2.0 §5.3)
- **Step 71 · [Cloud VPC Architecture: Subnets & AZs](lessons/0052-cloud-vpc-architecture.html)** — VPC design: CIDR planning, reserved IPs, AZs, dual-stack; build a VPC in netns. (CCNA v2.0 §1.3, §1.4)
- **Step 72 · [Cloud Egress: Internet & NAT Gateways](lessons/0053-cloud-egress-and-gateways.html)** — Egress: IGW, zonal/regional/private NAT, IPv6 egress, costs. (CCNA v2.0 §4.3)
- **Step 73 · [Cloud Security: Security Groups & NACLs](lessons/0054-security-groups-and-nacls.html)** — Security groups vs NACLs: state, ephemeral ports, conntrack limits. (CCNA v2.0 §4.6)
- **Step 74 · [VPC Interconnects: Peering & Transit Gateway](lessons/0055-vpc-interconnects-and-tgw.html)** — Peering vs Transit Gateway: route tables, appliance mode, Cloud WAN. (CCNA v2.0 §3.1)
- **Step 75 · [Private SaaS: PrivateLink & VPC Endpoints](lessons/0056-privatelink-and-vpc-endpoints.html)** — PrivateLink and endpoints: private DNS, overlapping CIDRs, endpoint policies.
- **Step 76 · [Hybrid Cloud: Direct Connect & VPN Failover](lessons/0057-hybrid-cloud-interconnect.html)** — Direct Connect + VPN: TGW route priority, BFD, resiliency models. (CCNA v2.0 §3.2.d, §4.5)
- **Step 77 · [Global Anycast & Content Delivery Networks](lessons/0058-anycast-and-cdns.html)** — Anycast vs DNS-steered CDNs, origin shield, PoP draining.
- **Step 78 · [Cloud Load Balancing: ALB vs NLB](lessons/0059-cloud-load-balancing-alb-nlb.html)** — Two-leg proxies vs flow forwarding, host/path routing, client IP preservation and X-Forwarded-For trust, health checks, draining and cross-zone behaviour.
- **Step 79 · [Kubernetes Network Model: IP-per-Pod](lessons/0060-kubernetes-network-model.html)** — The network model's rules, netns isolation, veth pairs and shared-localhost Pods; build two Pods by hand, then your first kind cluster.
- **Step 80 · [Container Network Interfaces (CNI)](lessons/0061-kubernetes-cni-plugins.html)** — The CNI 1.1 contract and who calls the plugin, VXLAN overlays vs native routing, AWS VPC CNI, Calico BGP, and your kind cluster's kindnet.
- **Step 81 · [Kubernetes Services & kube-proxy](lessons/0062-kubernetes-services-and-kubeproxy.html)** — ClusterIP, NodePort and LoadBalancer, why a ClusterIP doesn't answer ping, iptables vs nftables modes and IPVS on its way out, conntrack and traffic policies.
- **Step 82 · [Kubernetes Gateway API & NetworkPolicy](lessons/0094-kubernetes-gateway-api-and-networkpolicy.html)** ✦ **new** — Why Ingress was frozen and ingress-nginx retired; Gateway API roles, HTTPRoute precedence and GAMMA; default-deny NetworkPolicy with DNS and AND/OR gotchas; ClusterNetworkPolicy status; hands-on with kind, Cilium, Envoy Gateway and Hubble.
- **Step 83 · [eBPF Modern Networking & Cilium](lessons/0063-ebpf-networking-and-cilium.html)** — eBPF, socket-LB and kube-proxy-free Cilium, with Hubble.
- **Step 84 · [Service Mesh Architecture & Envoy](lessons/0064-service-mesh-and-envoy.html)** — Envoy, Istio sidecar vs ambient (ztunnel, waypoints, HBONE), SPIFFE mTLS.
- **Step 85 · [Mixed Review: Cloud & Modern Infrastructure](lessons/0065-review-cloud-and-modern-infra.html)** — Mixed review of cloud, hybrid, overlay and Kubernetes networking, with four incident drills.

### Module 6A · NetDevOps, Automation & GitOps (Steps 86–89)

- **Step 86 · [NetDevOps: YANG, NETCONF, RESTCONF & gNMI](lessons/0082-netdevops-yang-netconf-restconf.html)** — YANG; NETCONF candidate and confirmed commit (session loss, persist); RESTCONF; gNMI Get/Set/Subscribe with ncclient and gnmic on SR Linux. (CCNA v2.0 §5.3)
- **Step 87 · [Python NetDevOps: Netmiko, NAPALM, Nornir & Idempotency](lessons/0083-python-network-automation.html)** — Netmiko, NAPALM and Nornir on SR Linux and FRR: who talks to what, fleet timing maths, idempotent diffs, uv environments. (CCNA v2.0 §5.3)
- **Step 88 · [Ansible for Networks: Inventories, Jinja2 & Dry-Run Diffs](lessons/0084-ansible-network-automation.html)** — Ansible for networks: connection plugins, inventory, collections and resource modules, check/diff, serial with max_fail_percentage and a health gate (nokia.srlinux). (CCNA v2.0 §5.5)
- **Step 89 · [Terraform Networking, State Safety & GitOps Validation](lessons/0085-terraform-and-gitops-networking.html)** — Terraform/OpenTofu: state and S3 lockfile, reading JSON plans, tofu test with mock providers, a Java plan gate, Batfish. (CCNA v2.0 §5.3)

### Module 6B · Outage Autopsies, Capstone 2 & Final Exam (Steps 90–94)

- **Step 90 · [Outage Autopsy: Meta (Facebook), 4 October 2021](lessons/0070-outage-autopsy-facebook-2021.html)** — Meta's 2021 outage from its own reports: an audit command, DNS anycast withdrawal, and a circuit breaker for health checks; reproduce it in the bgp lab.
- **Step 91 · [Outage Autopsy: MTU Black Holes & Silent TCP Stalls](lessons/0071-outage-autopsy-mtu-black-holes.html)** — MTU black holes: PMTUD, filtered ICMP, MSS clamping and PLPMTUD; break and fix it in the wan lab. (CCNA v2.0 §2.4)
- **Step 92 · [Outage Autopsy 3: Automation Blast Radius & Config Cascades](lessons/0086-outage-autopsy-automation-and-dnssec.html)** — Autopsy of Rogers 2022, Cloudflare 2022 and Cloudflare 2025 config cascades; AI agents under the same guardrails (CCNA v2.0 §5.1–5.2); drill: canary, health gate and dead-man timer on SR Linux.
- **Step 93 · [Capstone 2: Hybrid Network Fabric](lessons/0087-capstone-hybrid-network-fabric.html)** — Build a hybrid fabric (EVPN DC + WireGuard branch + cloud edge) from a skeleton; 20 acceptance checks, netem chaos tests, runbook and post-mortem. (CCNA v2.0 §2.4, §3.2)
- **Step 94 · [The Final Master Challenge](lessons/0072-final-master-challenge.html)** — Cumulative final: 32 interleaved questions, 6 scenarios, a timed interview and a frame-parser lab, mapped to CCNA v2.0 and the mission. (CCNA v2.0 §2.4)
