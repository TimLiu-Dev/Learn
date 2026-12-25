# Mission: Junior Android Developer → Mid-Level Network Engineer (2027) → Senior / CCNP (2028)

## Why
Transition from **Junior Android Developer** into **Mid-Level Network / Cloud Network / NetDevOps Engineering in 2027**, and build **Senior-Level Network Engineering capability + CCNP Enterprise** into 2028—while leveraging an existing JVM/Kotlin/Git software background as a hiring differentiator over CLI-only candidates. Senior job titles require production on-call and change-window ownership; this workspace builds **senior-grade protocol depth, troubleshooting instincts, certifications, and a reproducible public portfolio** to earn the Mid-Level role in 2027 and accelerate to Senior.

## Recommended Study Order (NetEng & CCNA Accelerated — 94 Steps)
Every lesson keeps its stable `Step 1–94` ID (matching `labs/*/step-NN` and reference sheets), studied in four focused stages at **6–8 hours/week** (~26 weeks for all 94 steps):

1. **Stage 1 · Core Packet, Transport, DNS, HTTP & TLS Foundations (28 steps, ~35 h · Weeks 1–5, Jan–early Feb 2027)**
   `Steps 1–24` → `Steps 30–32` → `Step 39` (Diagnostic Playbook).
   *Checkpoint:* Pass the free **CompTIA Network+ (`N10-009`)** readiness self-check without paying \$399 for the exam.
2. **Stage 2 · Core Enterprise Network Engineering & CCNA v2.0 (28 steps, ~55 h · Weeks 6–14, Feb–Apr 2027)**
   `Steps 42–69` (Linux `iproute2`/`netns`/`nftables` in OrbStack → Containerlab/FRR → Optics/LACP → Switching, VLANs, SVIs, STP/RSTP/MSTP, OSPF, FHRP, IS-IS/BFD → BGP, RPKI, MPLS L3VPN/VRFs, VXLAN, MP-BGP EVPN → Firewalls, IPsec/WireGuard, NGFW/SD-WAN, QoS, AI/RoCEv2 Fabrics, Telemetry, Observability, 802.1X/AAA, Wi-Fi 7, Multicast, Enterprise Design & Interleaved Review).
   *Milestone:* **Pass Cisco CCNA `200-301 v2.0` (~May 2027).**
3. **Stage 3 · Cloud VPC, Kubernetes/eBPF, NetDevOps & Hybrid Capstone 2 (25 steps, ~50 h · Weeks 15–22, May–Jul 2027)**
   `Steps 70–94` (SDN → Cloud VPC, Regional NAT, SG/NACL, TGW, PrivateLink, Direct Connect/VPN, Anycast/CDN, ALB/NLB → Kubernetes CNI, `nftables` `kube-proxy`, Gateway API & NetworkPolicy, Cilium eBPF, Istio Ambient Mesh → YANG/NETCONF/gNMI, Python Netmiko/NAPALM/Nornir, Ansible, Terraform/OpenTofu & Batfish → 3 Outage Autopsies + Agentic AI NetOps Guardrails → **Capstone 2 Hybrid Fabric** → **Step 94 Final Master Challenge**).
   *Milestone:* **Publish Containerlab EVPN-VXLAN + Hybrid Fabric portfolio repo & start Mid-Level Network / Cloud Network / NetDevOps interviews (~Jul–Aug 2027).**
4. **Stage 4 · App/Mobile Edge, L7 Proxies & Raw-Socket Server Capstone 1 (13 steps, ~25 h · Weeks 23–26, Aug 2027)**
   `Steps 25–29` (Cookies/CSRF, CORS, HTTP/2, HTTP/3 & QUIC, WebSockets/SSE) → `Steps 33–38` (gRPC, Client Resilience, Dev Review, Mobile/Android Edge, Reverse Proxies & Draining, URL Synthesis) → `Steps 40–41` (**Capstone 1**).
   *Milestone:* **Publish Capstone 1 (Java 25 virtual-thread HTTP/1.1 server + `/api/*` proxy + `/healthz` + `SIGTERM` drain)** to prove full-stack L1–L7 authority.

## Certification Ladder (Option A — High-ROI Path)
- **Skip paid CompTIA Network+ (`N10-009`, \$399):** Overlaps ~85% with CCNA and carries lower hiring weight for Network Engineer roles; use [`reference/cert-roadmap-2027.html`](reference/cert-roadmap-2027.html) as a free self-check after Stage 1.
- **#1 · Cisco CCNA `200-301 v2.0` (\$300 · Target: ~May 2027):** Live from `2027-02-03`. Directly covered by Stage 1 + Stage 2 (plus Step 88 Ansible & Step 92 §6 Agentic/GenAI NetOps).
- **#2 · Cisco CCNP Enterprise (`1 Core + 1 Concentration` · Target: Q4 2027 – H1 2028):**
  - **Core:** `350-401 ENCOR v1.2` (\$400 · Target: **~Nov/Dec 2027**; earns Cisco Enterprise Core Specialist badge immediately).
  - **Concentration (\$300 · Target: Q1/H1 2028 — pick one matching your first NetEng role):**
    - `300-435 ENAUTO` (NetDevOps: Python, YANG, NETCONF/RESTCONF, Ansible — fastest leverage of your Java/Kotlin background),
    - `300-410 ENARSI` (Advanced Routing: deep BGP/OSPF/MP-BGP, MPLS L3VPN, redistribution, route-maps), or
    - `300-440 ENCC` (Cloud Connectivity: AWS/Azure IPsec, Direct Connect, TGW, SD-WAN cloud on-ramp) — *or pair CCNA + ENCOR with **AWS Certified Advanced Networking – Specialty (`ANS-C01`)** for Cloud/Platform Network Engineering*.

## Constraints
- **6–8 hours per week** (~165–200 hours total across 94 steps: ~60–90 min per Part 1 step, ~90–180 min per Part 2 step).
- macOS Apple Silicon, OpenJDK 25, Homebrew, Wireshark, plus OrbStack Ubuntu VM (`clab`) running Docker and Containerlab for Part 2 labs. Zero paid cloud account required.
- Starts from zero networking background; strong in Kotlin/Java, HTTP clients, and REST.

## Out of scope
- Paying for entry-level IT generalist exams (CompTIA A+ / Network+) unless required by a DoD 8570/8140 employer.
- CCIE-level vendor CLI trivia memorisation or ASIC/NOS kernel driver development.
- Deep RF physics beyond enterprise 802.11ax/be Wi-Fi design and troubleshooting.
