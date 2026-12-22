# Computer Networking Resources

Links checked 2026-12-19; the AI/ML, MPLS, observability and Kubernetes policy additions checked 2026-12-21. Prefer RFCs and official docs over memory. Each lesson names one primary source drawn from here.

## Knowledge

### Roadmaps and certification blueprints
- [roadmap.sh: Network Engineer](https://roadmap.sh/network-engineer). Topic benchmark for the course ([source data](https://github.com/kamranahmedse/developer-roadmap/tree/master/src/data/roadmaps/network-engineer)). Use for: coverage checks.
- [Cisco CCNA 200-301 v2.0 exam topics (PDF)](https://learningcontent.cisco.com/documents/marketing/exam-topics/200-301_CCNA_v2.0_Exam_Topics_PDF.pdf). Live from 2027-02-03. Use for: the CCNA milestone in [[MISSION.md]].
- [Cisco CCNP ENCOR 350-401 v1.2 exam topics (PDF)](https://learningcontent.cisco.com/documents/marketing/exam-topics/350-401-ENCORE-v1.2.pdf). Use for: optional 2028 milestone.

### Books
- [Kurose & Ross, *Computer Networking: A Top-Down Approach*, 9th ed. (2025)](https://gaia.cs.umass.edu/kurose_ross/ninth.php). Top-down foundations, plus free interactive problems. Use for: Part 1 fundamentals.
- [Peterson & Davie, *Computer Networks: A Systems Approach* (free, living edition)](https://book.systemsapproach.org/). Use for: performance, congestion control, systems view.
- Stevens & Fall, *TCP/IP Illustrated, Vol. 1*, 2nd ed. Wire-level protocol behaviour. Use for: deep TCP/IP questions.
- [Ilya Grigorik, *High Performance Browser Networking* (free)](https://hpbn.co/). Latency, TCP and mobile radio chapters are still excellent. **Dated (2013)** on HTTP/2 push and TLS; prefer the RFCs there.
- Edelman, Lowe & Oswalt, *Network Programmability and Automation*, 2nd ed. (O'Reilly, 2023). Use for: Python, Ansible, YANG, CI for networks.
- Dinesh G. Dutt, *Cloud Native Data Center Networking* (O'Reilly). Use for: Clos fabrics, BGP in the DC, EVPN.
- Wendell Odom, *CCNA 200-301 Official Cert Guide* (v2.0 edition when published). Use for: CCNA preparation.

### Standards (read the RFC when a lesson cites it)
- [RFC Editor](https://www.rfc-editor.org/) and [IETF Datatracker](https://datatracker.ietf.org/) (draft status, e.g. ASPA, hybrid PQ TLS).
- Core:
  - IPv4/ICMP/ARP/DHCP: RFC 791, 792, 826, 2131, 3021; RFC 8925 (IPv6-Only Preferred, option 108)
  - IPv6: RFC 8200, 4861, 4862, 5952; RFC 8781 (PREF64); RFC 6164 (/127 inter-router links)
  - TCP/UDP: RFC 9293, 6298, 9438 (CUBIC), 8985 (RACK-TLP), 8085; L4S: RFC 9330–9332
  - DNS: RFC 1034/1035, 9499, 9460 (SVCB/HTTPS), 4033–4035 (DNSSEC), 8484 (DoH), 7858 (DoT), 9250 (DoQ)
  - HTTP: RFC 9110–9114, 9218; QUIC: RFC 9000/9001
  - TLS: RFC 8446, 9525, 9849 (ECH); [hybrid ML-KEM key exchange draft](https://datatracker.ietf.org/doc/draft-ietf-tls-ecdhe-mlkem/)
  - Mobile: RFC 8305 (Happy Eyeballs v2), RFC 6146/6147 (NAT64/DNS64), RFC 6877 (464XLAT)
- Routing and overlays:
  - IGPs: RFC 2328 (OSPFv2), ISO 10589 / RFC 1195 (IS-IS)
  - BGP: RFC 4271, 7938 (BGP in DC), 8212, 9234 (roles/OTC)
  - RPKI: RFC 6811 (ROV), 9319; ASPA (draft)
  - Resilience: RFC 5880 (BFD), RFC 9568 (VRRPv3)
  - Overlays: RFC 7348 (VXLAN), 7432/8365 (EVPN), 9135/9136, 8402 (SR)
  - MPLS and L3VPN: RFC 3031 (MPLS architecture), 3032 (label stack encoding), 5036 (LDP), 4364 (BGP/MPLS IP VPNs); RFC 8660 (SR-MPLS), 8986 (SRv6 network programming), 9252 (VPN services over SRv6)
- Security and AAA: IEEE 802.1X, RFC 8907 + RFC 9887 (TACACS+ over TLS), RFC 7296 (IKEv2), RFC 9370.
- NetDevOps: RFC 7950 (YANG 1.1), 6241 (NETCONF), 8040 (RESTCONF); [OpenConfig gNMI spec](https://www.openconfig.net/docs/gnmi/gnmi-specification/).
- Flow export: RFC 7011 (IPFIX); [sFlow version 5](https://sflow.org/sflow_version_5.txt).
- Data Center Bridging: IEEE [802.1Qbb (Priority-based Flow Control)](https://1.ieee802.org/dcb/802-1qbb/) and [802.1Qaz (Enhanced Transmission Selection)](https://1.ieee802.org/dcb/802-1qaz/), both now folded into IEEE 802.1Q.

### AI/ML data-centre fabrics
- [Ultra Ethernet Consortium: specification history](https://ultraethernet.org/specification-history/) and the [UE Specification 1.1 (PDF)](https://ultraethernet.org/wp-content/uploads/sites/20/2026/10/UE-Specification-1.1.pdf). Use for: where Ethernet for AI is heading (UET, packet spraying, NSCC/RCCC).
- Hoefler, Schramm, Spada, Underwood et al., [*Ultra Ethernet's Design Principles and Architectural Innovations*](https://arxiv.org/abs/2508.08906) (arXiv 2508.08906). Use for: a readable overview before the spec.
- Gangidi et al., [*RDMA over Ethernet for Distributed Training at Meta Scale*](https://doi.org/10.1145/3651890.3672233), SIGCOMM 2024 ([PDF](https://engineering.fb.com/wp-content/uploads/2024/08/sigcomm24-final246.pdf), [Meta blog summary](https://engineering.fb.com/2024/08/05/data-center-engineering/roce-network-distributed-ai-training-at-scale/)). Use for: a production RoCEv2 back-end end to end. Primary source of Step 62.
- Zhu et al., [*Congestion Control for Large-Scale RDMA Deployments*](https://doi.org/10.1145/2785956.2787484) (DCQCN), SIGCOMM 2015. Use for: ECN-based RoCE congestion control.
- Guo et al., [*RDMA over Commodity Ethernet at Scale*](https://doi.org/10.1145/2934872.2934908), SIGCOMM 2016. Use for: PFC failure modes (deadlock, pause storms) in production.
- NVIDIA: [NCCL collective operations](https://docs.nvidia.com/deeplearning/nccl/user-guide/docs/usage/collectives.html) and [nccl-tests PERFORMANCE.md](https://github.com/NVIDIA/nccl-tests/blob/master/doc/PERFORMANCE.md) (algorithm vs bus bandwidth). Use for: what all-reduce asks of the network.
- Geoff Huston, [*Network automation and AI at NANOG 93*](https://blog.apnic.net/2025/02/19/network-automation-and-ai-at-nanog-93/) (APNIC Blog, Feb 2025), section "Networking for AI". An operator's write-up, not a primary source; the talks themselves are on the [NANOG 93 event page](https://nanog.org/events/nanog-93/).

### Official docs and tools
- Linux: `man 8 ip`, `man 8 ip-netns`, `man 8 ss`, `man 8 nft`; [nftables wiki](https://wiki.nftables.org/).
- Labs:
  - [Containerlab](https://containerlab.dev/) (see [macOS setup](https://containerlab.dev/macos/) and the [`frr` kind](https://containerlab.dev/manual/kinds/frr/))
  - [FRRouting docs](https://docs.frrouting.org/)
- Android:
  - [Network Security Configuration](https://developer.android.com/privacy-and-security/security-config)
  - [Security with network protocols](https://developer.android.com/privacy-and-security/security-ssl)
  - [OkHttp changelog](https://square.github.io/okhttp/changelogs/changelog/)
- Cloud and Kubernetes:
  - AWS VPC / Transit Gateway / Direct Connect docs
  - [Kubernetes networking](https://kubernetes.io/docs/concepts/services-networking/)
  - [Gateway API](https://gateway-api.sigs.k8s.io/)
  - [Cilium docs](https://docs.cilium.io/)
  - [Istio docs](https://istio.io/latest/docs/)
  - [Network Policies](https://kubernetes.io/docs/concepts/services-networking/network-policies/) and the [Network Policy API project](https://network-policy-api.sigs.k8s.io/api-overview/) (ClusterNetworkPolicy)
  - [Ingress NGINX retirement](https://kubernetes.io/blog/2025/11/11/ingress-nginx-retirement/) (Kubernetes blog, Nov 2025)
- Automation:
  - Python: [Netmiko](https://github.com/ktbyers/netmiko), [NAPALM](https://napalm.readthedocs.io/), [Nornir](https://nornir.readthedocs.io/)
  - [Ansible network automation](https://docs.ansible.com/projects/ansible/latest/network/getting_started/index.html)
  - IaC: [Terraform](https://developer.hashicorp.com/terraform), [OpenTofu](https://opentofu.org/docs/)
  - Validation: [Batfish](https://batfish.org/)
  - Source of truth: [NetBox docs](https://netboxlabs.com/docs/netbox/)
- Observability:
  - [Prometheus querying basics](https://prometheus.io/docs/prometheus/latest/querying/basics/) and [functions](https://prometheus.io/docs/prometheus/latest/querying/functions/) (rate, increase, histogram_quantile); [naming](https://prometheus.io/docs/practices/naming/)
  - [gnmic Prometheus output](https://gnmic.openconfig.net/user_guide/outputs/prometheus_output/), [snmp_exporter](https://github.com/prometheus/snmp_exporter), [OpenTelemetry Collector](https://opentelemetry.io/docs/collector/)
- Engineering write-ups:
  - [Cloudflare Blog](https://blog.cloudflare.com/)
  - [Meta's Oct 2021 outage details](https://engineering.fb.com/2021/10/05/networking-traffic/outage-details/)
  - [Google SRE book: Handling Overload / Cascading Failures](https://sre.google/sre-book/addressing-cascading-failures/), [Service Level Objectives](https://sre.google/sre-book/service-level-objectives/), [Monitoring Distributed Systems](https://sre.google/sre-book/monitoring-distributed-systems/)
  - [Julia Evans' zines](https://wizardzines.com/)

## Wisdom (communities)
- [r/networking](https://www.reddit.com/r/networking/). Large, moderated practitioner subreddit. Use for: design sanity checks, career questions, "how is this done in real life".
- [NANOG](https://nanog.org/). North American Network Operators' Group: mailing list plus free conference talks on YouTube. Use for: BGP, peering, outage post-mortems from operators.
- [Network to Code Slack](https://networktocode.com/community/). The NetDevOps community (Netmiko/NAPALM/Nornir maintainers hang out here). Use for: automation questions in Part 2.
- [Packet Pushers](https://packetpushers.net/). Podcasts and blogs by working engineers. Use for: staying current, vendor-neutral opinions.
- [ipSpace.net](https://www.ipspace.net/). Ivan Pepelnjak's blog and courses; rigorous on DC fabrics, EVPN, routing. Use for: deep design debates.
- [APNIC Blog](https://blog.apnic.net/), [RIPE Labs](https://labs.ripe.net/), [MANRS](https://www.manrs.org/). Use for: IPv6 deployment data, routing security (RPKI, ASPA) and measurement.
- r/ccna and the Cisco Learning Network. Use for: CCNA milestone study groups.

## Gaps
- None open. (AI/ML data-centre fabrics, the former gap, now has its own list above.)
