// In-lesson progress tracker, NetEng-Accelerated path navigator, and deferred
// spaced-review guard. Shares localStorage keys with index.html:
//   - "course_progress_v1"   : { "0001": { d: "2027-01-03", r: 0 }, ... }
//   - "course_order_mode_v1" : "neteng" (default) | "sequential"
(function () {
  var PROGRESS_KEY = "course_progress_v1";
  var MODE_KEY = "course_order_mode_v1";
  var GAPS = [1, 7, 30];

  var STEPS = [
    [1,"0001","0001-packets-and-delay.html","Packets and Delay"],
    [2,"0002","0002-layers-and-encapsulation.html","Layers and Encapsulation"],
    [3,"0003","0003-review-foundations.html","Review: Foundations"],
    [4,"0004","0004-mac-addresses-and-frames.html","MAC Addresses and Frames"],
    [5,"0005","0005-ipv4-and-icmp.html","IPv4 and ICMP"],
    [6,"0006","0006-subnets-and-cidr.html","Subnets and CIDR"],
    [7,"0007","0007-arp.html","ARP"],
    [8,"0008","0008-dhcp.html","DHCP"],
    [9,"0009","0009-routing.html","Routing"],
    [10,"0010","0010-nat.html","NAT"],
    [11,"0011","0011-ipv6.html","IPv6"],
    [12,"0012","0012-review-link-and-internet.html","Mixed review: Steps 1–11"],
    [13,"0013","0013-ports-and-sockets.html","Ports and Sockets"],
    [14,"0014","0014-udp.html","UDP: The Minimal Transport"],
    [15,"0015","0015-tcp-connections.html","TCP Connections: Handshake, Teardown, and TIME_WAIT"],
    [16,"0016","0016-tcp-reliability.html","TCP Reliability: Sequence Numbers and ACKs"],
    [17,"0017","0017-tcp-flow-and-congestion.html","TCP Flow & Congestion Control"],
    [18,"0018","0018-tcp-dilemmas.html","Transport Dilemmas: Nagle, Delayed ACKs, and Head-of-Line Blocking"],
    [19,"0019","0019-tcp-sockets-in-code.html","Sockets in Code: Raw TCP Server"],
    [20,"0020","0020-review-transport.html","Review: Transport Layer Mastery"],
    [21,"0021","0021-dns-architecture.html","DNS Architecture"],
    [22,"0022","0022-dns-in-practice.html","DNS in Practice: Records, Caching and Security"],
    [23,"0023","0023-http1-anatomy.html","HTTP/1.1 Message Anatomy"],
    [24,"0024","0024-http-semantics.html","HTTP Semantics: Methods and Caching"],
    [25,"0025","0025-cookies-and-state.html","Statelessness, Cookies, and State"],
    [26,"0026","0026-cors-and-sop.html","Browser Security: SOP and CORS"],
    [27,"0027","0027-http2.html","HTTP/2: Binary Framing & Multiplexing"],
    [28,"0028","0028-http3-and-quic.html","HTTP/3 and QUIC"],
    [29,"0029","0029-realtime-web.html","Real-Time Web: WebSockets and SSE"],
    [30,"0030","0030-crypto-foundations.html","Cryptographic Foundations for Networking"],
    [31,"0031","0031-pki-and-certificates.html","PKI, Certificates, and Chains of Trust"],
    [32,"0032","0032-tls13-handshake.html","The TLS 1.3 Handshake & HTTPS"],
    [33,"0033","0033-grpc-and-rpc.html","High-Performance RPC: REST vs gRPC"],
    [34,"0034","0034-client-resilience.html","Resilient Client Architecture"],
    [35,"0035","0035-review-developer-track.html","Review: Web Protocols and Developer Networking"],
    [36,"0073","0073-mobile-and-edge-networking.html","Mobile, Android & Edge Client Networking"],
    [37,"0074","0074-reverse-proxies-and-graceful-draining.html","Reverse Proxies, L7 Routing & Graceful Draining"],
    [38,"0066","0066-the-url-question.html","Capstone: The URL Question"],
    [39,"0067","0067-network-diagnostic-playbook.html","The Network Diagnostic Playbook"],
    [40,"0068","0068-project-raw-socket-http-server-1.html","Capstone 1 (Part A): Raw-Socket HTTP/1.1 Server"],
    [41,"0069","0069-project-raw-socket-http-server-2.html","Capstone 1 (Part B): Virtual Threads, Reverse Proxy & Graceful Draining"],
    [42,"0075","0075-linux-networking-and-iproute2.html","Linux Networking: iproute2, netns & nftables"],
    [43,"0076","0076-network-lab-emulation-containerlab.html","Network Lab Emulation: Containerlab, FRR & GNS3/EVE-NG"],
    [44,"0036","0036-physical-media-and-optics.html","Physical Media & Optics"],
    [45,"0037","0037-enterprise-switching.html","Enterprise Switching & CAM Tables"],
    [46,"0038","0038-vlans-and-8021q.html","VLANs & 802.1Q Trunking"],
    [47,"0039","0039-inter-vlan-routing.html","Inter-VLAN Routing: ROAS vs L3 Switches"],
    [48,"0040","0040-spanning-tree-protocol.html","Spanning Tree Protocol: 802.1D & RSTP"],
    [49,"0041","0041-ospf-routing.html","Enterprise IGP: OSPF"],
    [50,"0077","0077-fhrp-hsrp-vrrp-and-anycast-gw.html","First-Hop Redundancy: HSRP and VRRP"],
    [51,"0078","0078-isis-bfd-and-ecmp-resilience.html","IS-IS, BFD, ECMP and Segment Routing"],
    [52,"0042","0042-bgp-fundamentals.html","BGP Fundamentals: Global Peering"],
    [53,"0043","0043-bgp-attributes-and-peering.html","BGP Attributes & Path Selection"],
    [54,"0044","0044-routing-security-and-rpki.html","Routing Security: Hijacks & RPKI"],
    [55,"0090","0090-mpls-l3vpn-vrfs-and-route-policy.html","MPLS L3VPN, VRFs & Route Policy"],
    [56,"0047","0047-overlay-encapsulation-vxlan.html","Overlay Networks: GRE & VXLAN"],
    [57,"0079","0079-bgp-evpn-and-spine-leaf-fabrics.html","MP-BGP EVPN & Spine-Leaf Clos Fabrics"],
    [58,"0045","0045-perimeter-firewalls.html","Perimeter Firewalls & Stateful Inspection"],
    [59,"0046","0046-enterprise-vpns.html","Enterprise VPNs: IPsec & WireGuard"],
    [60,"0089","0089-ngfw-ids-ips-and-sdwan.html","NGFW, IDS/IPS & Enterprise SD-WAN Architecture"],
    [61,"0048","0048-quality-of-service.html","Quality of Service: DSCP & Queuing"],
    [62,"0091","0091-ai-ml-datacenter-fabrics.html","AI/ML Data-Centre Fabrics: RoCEv2 & Lossless Ethernet"],
    [63,"0049","0049-network-telemetry.html","Network Telemetry: SNMP, Syslog, Flows & gNMI"],
    [64,"0092","0092-network-observability.html","Network Observability: Prometheus, Grafana, sFlow & OpenTelemetry"],
    [65,"0080","0080-campus-access-security-8021x-aaa.html","802.1X, AAA (RADIUS/TACACS+), L2 Defenses & ZTNA"],
    [66,"0088","0088-enterprise-wireless-wifi-and-rf.html","Enterprise Wireless: 802.11 RF, CSMA/CA, WPA3 & Wi-Fi 7"],
    [67,"0081","0081-ip-multicast-essentials.html","IP Multicast: IGMP, MLD, Snooping & PIM-SM"],
    [68,"0093","0093-network-design-and-architecture.html","Network Design & Architecture: Campus, DC, WAN & HA"],
    [69,"0050","0050-review-network-engineering.html","Mixed Review: Network Engineering (Steps 42–68)"],
    [70,"0051","0051-sdn-fundamentals.html","SDN Fundamentals: Control & Data Planes"],
    [71,"0052","0052-cloud-vpc-architecture.html","Cloud VPC Architecture: Subnets & AZs"],
    [72,"0053","0053-cloud-egress-and-gateways.html","Cloud Egress: Internet & NAT Gateways"],
    [73,"0054","0054-security-groups-and-nacls.html","Cloud Security: Security Groups & NACLs"],
    [74,"0055","0055-vpc-interconnects-and-tgw.html","VPC Interconnects: Peering & Transit Gateway"],
    [75,"0056","0056-privatelink-and-vpc-endpoints.html","Private SaaS: PrivateLink & VPC Endpoints"],
    [76,"0057","0057-hybrid-cloud-interconnect.html","Hybrid Cloud: Direct Connect & VPN Failover"],
    [77,"0058","0058-anycast-and-cdns.html","Global Anycast & Content Delivery Networks"],
    [78,"0059","0059-cloud-load-balancing-alb-nlb.html","Cloud Load Balancing: ALB vs NLB"],
    [79,"0060","0060-kubernetes-network-model.html","Kubernetes Network Model: IP-per-Pod"],
    [80,"0061","0061-kubernetes-cni-plugins.html","Container Network Interfaces (CNI)"],
    [81,"0062","0062-kubernetes-services-and-kubeproxy.html","Kubernetes Services & kube-proxy"],
    [82,"0094","0094-kubernetes-gateway-api-and-networkpolicy.html","Kubernetes Gateway API & NetworkPolicy"],
    [83,"0063","0063-ebpf-networking-and-cilium.html","eBPF Modern Networking & Cilium"],
    [84,"0064","0064-service-mesh-and-envoy.html","Service Mesh Architecture & Envoy"],
    [85,"0065","0065-review-cloud-and-modern-infra.html","Mixed Review: Cloud & Modern Infrastructure"],
    [86,"0082","0082-netdevops-yang-netconf-restconf.html","NetDevOps: YANG, NETCONF, RESTCONF & gNMI"],
    [87,"0083","0083-python-network-automation.html","Python NetDevOps: Netmiko, NAPALM, Nornir & Idempotency"],
    [88,"0084","0084-ansible-network-automation.html","Ansible for Networks: Inventories, Jinja2 & Dry-Run Diffs"],
    [89,"0085","0085-terraform-and-gitops-networking.html","Terraform Networking, State Safety & GitOps Validation"],
    [90,"0070","0070-outage-autopsy-facebook-2021.html","Outage Autopsy: Meta (Facebook), 4 October 2021"],
    [91,"0071","0071-outage-autopsy-mtu-black-holes.html","Outage Autopsy: MTU Black Holes & Silent TCP Stalls"],
    [92,"0086","0086-outage-autopsy-automation-and-dnssec.html","Outage Autopsy 3: Automation Blast Radius & Config Cascades"],
    [93,"0087","0087-capstone-hybrid-network-fabric.html","Capstone 2: Hybrid Network Fabric"],
    [94,"0072","0072-final-master-challenge.html","The Final Master Challenge"]
  ];

  function range(a, b) { var r = []; for (var i = a; i <= b; i++) r.push(i); return r; }
  var NETENG_ORDER = [].concat(
    range(1, 24), [30, 31, 32, 39],               // Stage 1: Core Foundations (28 steps)
    range(42, 69),                                // Stage 2: Core Enterprise NetEng & CCNA v2.0 (28 steps)
    range(70, 94),                                // Stage 3: Cloud, K8s/eBPF, NetDevOps & Capstone 2 (25 steps)
    range(25, 29), range(33, 38), [40, 41]        // Stage 4: App/Mobile Edge & Capstone 1 (13 steps)
  );
  // Note: 24 + 4 = 28? Wait: 1..24 (24) + 30,31,32 (3) + 39 (1) = 28; 25..29 (5) + 33..38 (6) + 40..41 (2) = 13 -> 28+28+25+13 = 94!

  var STAGE4_SET = {};
  [].concat(range(25, 29), range(33, 38), [40, 41]).forEach(function (s) { STAGE4_SET[s] = true; });

  function stageOf(step) {
    if (STAGE4_SET[step]) return { n: 4, label: "Stage 4 · App/Mobile Edge & Capstone 1" };
    if (step <= 39) return { n: 1, label: "Stage 1 · Core Foundations" };
    if (step <= 69) return { n: 2, label: "Stage 2 · Core NetEng & CCNA v2.0" };
    return { n: 3, label: "Stage 3 · Cloud, K8s & NetDevOps" };
  }

  function refFor(step) {
    if (step <= 3) return ["layers.html", "Layers & encapsulation"];
    if (step === 4 || step === 6) return ["addressing.html", "Addressing & CIDR"];
    if (step <= 12) return ["lan-protocols.html", "Internet-layer protocols"];
    if (step <= 20) return ["transport-and-sockets.html", "Transport & sockets"];
    if (step <= 38) return ["web-and-crypto.html", "Web, DNS & TLS"];
    if (step <= 41) return ["linux-and-dev-tools.html", "Linux & developer tools"];
    if ([42,43,50,51,55,57,62,64,65,66,67,68,86,87,88,89,92].indexOf(step) !== -1) {
      return ["netdevops-and-automation.html", "NetDevOps & automation"];
    }
    if (step >= 70 && step <= 85) return ["cloud-and-k8s.html", "Cloud networking & Kubernetes"];
    return ["switching-and-routing.html", "Enterprise switching, routing & QoS"];
  }

  var byFile = {}, byStep = {};
  STEPS.forEach(function (x) {
    var obj = { step: x[0], id: x[1], file: x[2], title: x[3] };
    byFile[x[2]] = obj;
    byStep[x[0]] = obj;
  });

  // Expose helper for index.html if needed
  window.COURSE_NETENG_ORDER = NETENG_ORDER;

  var nav = document.querySelector("nav.lesson-nav");
  if (!nav) return;
  var fname = ((location.pathname || "").split("/").pop() || "");
  var cur = byFile[fname];
  if (!cur) return;

  function loadProgress() {
    try { return JSON.parse(localStorage.getItem(PROGRESS_KEY)) || {}; } catch (e) { return {}; }
  }
  function saveProgress(st) {
    try { localStorage.setItem(PROGRESS_KEY, JSON.stringify(st)); } catch (e) {}
  }
  function getMode() {
    try { return localStorage.getItem(MODE_KEY) || "neteng"; } catch (e) { return "neteng"; }
  }
  function today() { return new Date().toISOString().slice(0, 10); }
  function daysSince(d) { return Math.floor((Date.now() - new Date(d + "T00:00:00").getTime()) / 86400000); }

  var mode = getMode();
  var stg = stageOf(cur.step);
  var ref = refFor(cur.step);

  // 1. Guard deferred Stage-4 spaced-review items when on NetEng-First track
  function applySpacedGuard() {
    var prog = loadProgress();
    if (mode !== "neteng" || STAGE4_SET[cur.step]) return;
    document.querySelectorAll(".spaced .recall").forEach(function (box) {
      var a = box.querySelector(".sr-from a");
      if (!a) return;
      var targetFile = (a.getAttribute("href") || "").split("#")[0];
      var src = byFile[targetFile];
      if (!src || !STAGE4_SET[src.step]) return;
      if (prog[src.id]) return; // already completed!
      if (box.querySelector(".sr-defer-note")) return;
      box.classList.add("sr-deferred");
      var note = document.createElement("div");
      note.className = "sr-defer-note";
      var msg = document.createElement("span");
      msg.textContent = "Scheduled later in Stage 4 (Step " + src.step + ") on the NetEng-First path — skip for now.";
      var peekBtn = document.createElement("button");
      peekBtn.type = "button";
      peekBtn.textContent = "Preview anyway";
      peekBtn.addEventListener("click", function () {
        var on = box.classList.toggle("sr-peek");
        peekBtn.textContent = on ? "Hide preview" : "Preview anyway";
      });
      note.appendChild(msg);
      note.appendChild(peekBtn);
      box.appendChild(note);
    });
  }

  // 2. Build in-lesson completion & reference bar above <nav class="lesson-nav">
  var bar = document.createElement("div");
  bar.className = "step-progress-bar";

  var btn = document.createElement("button");
  btn.type = "button";
  btn.className = "btn-complete";

  var links = document.createElement("div");
  links.className = "progress-links";
  links.innerHTML =
    '<span class="stage-pill">' + stg.label + " (" + NETENG_ORDER.indexOf(cur.step) + 1 + "/94)</span>" +
    '<a href="../reference/' + ref[0] + '">Sheet: ' + ref[1] + "</a>" +
    '<a href="../reference/glossary.html">Glossary</a>' +
    '<a href="../reference/cert-roadmap-2027.html">2027 Cert Map</a>' +
    '<a href="../index.html">Course Home</a>';
  // Fix string concatenation precedence on position
  var posInNetEng = NETENG_ORDER.indexOf(cur.step) + 1;
  links.querySelector(".stage-pill").textContent = stg.label + " · #" + posInNetEng + " of 94";

  function renderBtn() {
    var prog = loadProgress();
    var entry = prog[cur.id];
    btn.classList.remove("is-done", "is-due");
    if (!entry) {
      btn.textContent = "☐ Mark Step " + cur.step + " complete";
      btn.title = "Saves completion to Course Home and schedules 1, 7, and 30-day spaced reviews";
    } else if (entry.r < GAPS.length && daysSince(entry.d) >= GAPS[entry.r]) {
      btn.classList.add("is-due");
      btn.textContent = "⟳ Review due — click to record review (" + (entry.r + 1) + "/3)";
      btn.title = "Retake the quiz and free recall from memory, then click to schedule next interval";
    } else {
      btn.classList.add("is-done");
      btn.textContent = "✓ Step " + cur.step + " complete (" + entry.d + ")";
      btn.title = "Click to unmark completion";
    }
  }

  btn.addEventListener("click", function () {
    var prog = loadProgress();
    var entry = prog[cur.id];
    if (!entry) {
      prog[cur.id] = { d: today(), r: 0 };
    } else if (entry.r < GAPS.length && daysSince(entry.d) >= GAPS[entry.r]) {
      entry.r++;
      entry.d = today();
    } else {
      delete prog[cur.id];
    }
    saveProgress(prog);
    renderBtn();
  });

  bar.appendChild(btn);
  bar.appendChild(links);
  nav.parentNode.insertBefore(bar, nav);
  renderBtn();

  // 3. NetEng-Accelerated next-step jump callout & milestone checkpoints
  if (mode === "neteng") {
    var idx = NETENG_ORDER.indexOf(cur.step);
    var nextStepNum = idx >= 0 && idx + 1 < NETENG_ORDER.length ? NETENG_ORDER[idx + 1] : null;
    var milestoneMsg = "";
    if (cur.step === 39) {
      milestoneMsg = "🎯 Stage 1 complete! Check the free CompTIA Network+ readiness gate in the 2027 Cert Map, then jump into Stage 2 (Linux & Containerlab): ";
    } else if (cur.step === 69) {
      milestoneMsg = "🏅 Stage 2 complete! You have covered the core Cisco CCNA 200-301 v2.0 technical domains (skim Step 88 & Step 92 §6 before exam day). Next up — Stage 3 Cloud & K8s: ";
    } else if (cur.step === 94) {
      milestoneMsg = "🚀 Stage 3 & Capstone 2 complete! You are ready to publish your hybrid fabric portfolio and apply for Mid-Level NetEng roles. Next — Stage 4 App/Mobile Edge & Capstone 1: ";
    } else if (cur.step === 41) {
      milestoneMsg = "🏆 All 94 steps across all 4 stages complete! Next milestone: CCNP Enterprise (350-401 ENCOR + ENAUTO / ENARSI / ENCC).";
    }

    if (milestoneMsg || (nextStepNum !== null && nextStepNum !== cur.step + 1)) {
      var jump = document.createElement("div");
      jump.className = "path-jump";
      if (nextStepNum !== null) {
        var nxt = byStep[nextStepNum];
        jump.innerHTML =
          "<span>" + (milestoneMsg || "<strong>★ NetEng-Accelerated Path jump:</strong> Skip Stage-4 web/app steps for now and continue directly at ") +
          '<a href="' + nxt.file + '">Step ' + nxt.step + " · " + nxt.title + " &rarr;</a></span>";
      } else {
        jump.innerHTML = "<span>" + milestoneMsg + ' <a href="../reference/cert-roadmap-2027.html">Open 2027 Cert Map &rarr;</a></span>';
      }
      nav.parentNode.insertBefore(jump, nav);
    }
  }

  applySpacedGuard();
})();
