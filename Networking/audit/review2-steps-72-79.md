# Independent review: Part 2, Steps 72–79 (lessons 0053–0060)

Reviewer: independent pass per `audit/REVIEW2-BRIEF.md`. Review date: 2026-12-21/22.
Scope: lessons 0053–0060; `labs/cloud-replica/step-71` (as a prerequisite), `step-72` … `step-77`; `labs/k8s/kind-k8s-lab.yaml` and `labs/k8s/README.md` (Step 79). I did not read earlier audit files.

## Summary

| Step | Lesson | Verdict | P1 | P2 | P3 |
|---|---|---|---|---|---|
| 72 | 0053 Cloud egress (IGW / NAT GW) | Needs fixes | 0 | 1 | 1 (shared F7) |
| 73 | 0054 SGs vs NACLs | Ready (one shared P3) | 0 | 0 | (F7) |
| 74 | 0055 Peering / TGW | Ready (minor) | 0 | 0 | 1 (+F7) |
| 75 | 0056 PrivateLink / endpoints | Ready (minor) | 0 | 0 | (F7); 1 uncertain |
| 76 | 0057 DX + VPN failover | **Needs fixes (broken quiz)** | 1 | 0 | 2; 1 uncertain |
| 77 | 0058 Anycast / CDNs | Ready (minor) | 0 | 0 | 1 |
| 78 | 0059 ALB vs NLB | Ready (minor) | 0 | 0 | 1 |
| 79 | 0060 Kubernetes network model | Ready | 0 | 0 | 0 |

**Totals: P1 = 1, P2 = 1, P3 = 6. Uncertain = 2.**

Overall the range is in good shape. I checked AWS facts against current AWS docs (Dec 2026), and nearly all of them are right and current: regional NAT gateways, conntrack timeouts, TGW evaluation order, DX maintenance communities, 5 Gbps VPN tunnels, NLB QUIC, and cross-Region PrivateLink. All eight graded Java labs pass `validate_labs.py`. All eight Java code examples compile and run on JDK 25, and their output matches what the lessons say. The lab scripts and topologies trace correctly packet by packet. The one serious defect is a quiz key in Step 76.

## Findings

| ID | Sev | Step/file:line | Problem | Evidence | Suggested fix |
|---|---|---|---|---|---|
| F1 | **P1** | Step 76 · `lessons/0057-hybrid-cloud-interconnect.html:476` | The quiz question "A provider device on your DX path starts silently dropping packets… Without BFD on your router, how long until BGP fails over?" has `data-answer="1"`. That marks "about 0.9 s, since AWS runs BFD for you" as correct. That option's own `data-why` calls it wrong ("it does nothing until your router runs BFD too"). The correct option is index 2, "up to 90 s, when the BGP hold timer expires". A learner who answers correctly is told they are wrong, and the lesson's central teaching point is reversed. | Check run: I parsed every `.q` block in the range and printed the option at `data-answer`. 0057 Q4 resolves to "about 0.9 s, since AWS runs BFD for you". AWS: "Asynchronous BFD is automatically enabled… on the AWS side, but your router must be configured to enable it". The default hold time is 90 s (https://docs.aws.amazon.com/directconnect/latest/UserGuide/bgp-specific-settings.html). | Change line 476 to `data-answer="2"`. This also keeps the course's answer positions balanced. |
| F2 | P2 | Step 72 · `lessons/0053-cloud-egress-and-gateways.html:132` | The lesson says "for new virtual networks Azure retired implicit 'default outbound access' in 2025". That is wrong on two counts. The change was postponed: it applies to the Azure API version released after **31 March 2026**. It also isn't a retirement for everyone, because deployments that pin older API versions (ARM, Terraform) and all existing VNets keep the old behaviour. | Microsoft Learn, *Default outbound access* (updated 2026-12-16): "For the API released after March 31, 2026, new virtual networks default to using private subnets… Deployments that use earlier API versions retain the earlier default behavior… Existing virtual networks aren't changed." https://learn.microsoft.com/en-us/azure/virtual-network/ip-services/default-outbound-access | Reword: "since API versions released after March 2026 (and in the portal already), new Azure VNets get private subnets by default, so VMs need explicit egress (NAT Gateway, LB outbound rules, public IP or NVA); existing VNets and older API versions keep default outbound access." |
| F3 | P3 | Step 77 · `lessons/0058-anycast-and-cdns.html:259` and `:288` | There is a stray `>` after `</code></pre>` in both the Java and Kotlin panels. It renders as a literal ">" under each code block. | `grep -n '</pre>>' lessons/0058-anycast-and-cdns.html` returns lines 259 and 288. | Delete the extra `>` on both lines. |
| F4 | P3 | Step 74 · `lessons/0055-vpc-interconnects-and-tgw.html:328, 395, 414` | Graded lab: test 3 is labelled "Unmatched IP defaults to BLACKHOLE", but the test table contains `0.0.0.0/0 → BLACKHOLE`, so 192.168.1.1 *matches* a route. The spec's "no match → BLACKHOLE" path is never exercised, so a solution that returns `null`, `""` or throws on no match still passes. The description also lists only 'vpc-prod', 'vpc-shared' or 'BLACKHOLE' as outputs, but test 1 expects `vpc-prod-dmz`. | Read the harness. The solution passes 3/3 (`validate_labs.py`). | Add a test that uses a table without a default route and expects `BLACKHOLE`. Reword the description to say "the attachment ID of the best match". |
| F5 | P3 | Step 78 · `lessons/0059-cloud-load-balancing-alb-nlb.html:291, 314/354, 392` | Graded lab: the NLB test only checks that two identical calls return the same in-range index, so `return 0;` passes it. The hash formula is also specified three different ways: the description says `(srcIp+srcPort+…).hashCode() % targetCount`, the starter comment says `Math.abs(Objects.hash(...)) % targetCount` (which can go negative for `Integer.MIN_VALUE`), and the solution uses `Math.floorMod(Objects.hash(...))`. The ALB tests don't check rule order or the case where the host matches but the path doesn't. | Read the harness. Static reasoning: a constant return satisfies `b1 == b2 && 0 <= b1 < 4`. | Pin one formula (`Math.floorMod(Objects.hash(srcIp, srcPort, dstIp, dstPort, proto), n)`) and assert the exact expected index for one or two tuples. Add an ALB test where the host matches but the path doesn't, so the request falls through to the wildcard rule. |
| F6 | P3 | Step 76 · `lessons/0057-hybrid-cloud-interconnect.html:162` | "Expect two neighbours in `Established` state". FRR's `show bgp summary` doesn't print "Established" for an up session. The `State/PfxRcd` column shows the received-prefix count (e.g. `1`). A literal-minded learner may think the sessions are down. | FRR docs, `show bgp summary` output format (https://docs.frrouting.org/en/latest/bgp.html). Non-numeric states (Idle, Active, Connect) appear only when a session is *not* up. | Change to: "Expect both neighbours with a number (prefixes received, here 1) in the State/PfxRcd column, not Idle/Active". |
| F7 | P3 | Steps 72–75 · `0053:162-163,190`, `0054:151-152,176`, `0055:184`, `0056:182`; `labs/cloud-replica/README.md` "Conventions" | The commands use repo-relative paths (`sudo labs/cloud-replica/step-71/vpc-up.sh`, `cd labs/cloud-replica/step-74`) but never `cd "$COURSE"` first. A new `orb -m clab` shell starts in `~`, so the commands fail with "No such file or directory". The cloud-replica README says the opposite ("Commands assume you `cd $COURSE/labs/cloud-replica/step-NN` first"). Steps 76–77 correctly start with `cd $COURSE/...`. | Compared the lesson text with `labs/README.md` §2 (defines `$COURSE`) and `labs/cloud-replica/README.md`. | Begin each of these hands-on blocks with `cd "$COURSE"` (or use `"$COURSE"/labs/...` absolute paths), and align the README's convention line. |
| F8 | P3 | Step 76 · `lessons/0057-hybrid-cloud-interconnect.html:105` | The TGW route-priority list skips two entries that AWS documents between static and VPC-propagated routes: "System routes (1:1 NAT)" and "Prefix list referenced routes". It also ends with "and so on" where AWS lists VPN-Concentrator, Client VPN and TGW peering (Cloud WAN) routes. The DX-over-VPN conclusion is unaffected. | AWS, *How transit gateways work → Route evaluation order*: Static, System (1:1 NAT), Prefix-list referenced, VPC-propagated, DXGW-propagated, Connect, VPN-over-DX, VPN, VPN-Concentrator, Client VPN, TGW peering (Cloud WAN). https://docs.aws.amazon.com/vpc/latest/tgw/how-transit-gateways-work.html#tgw-route-evaluation-overview | Insert "prefix-list routes" after static, or say "static (and prefix-list) routes, then VPC-propagated…". |

## Uncertain items

| ID | Step/file:line | Concern | Why uncertain |
|---|---|---|---|
| U1 | Step 75 · `0056:189` and `labs/cloud-replica/step-75/privatelink-up.sh:69` | The expected provider log line `169.254.100.1 - - … "GET / HTTP/1.1" 200 -` may actually read `::ffff:169.254.100.1 - - …`. `python3 -m http.server 8080` with no `--bind` uses `_get_best_family(None, port)` → `getaddrinfo(AI_PASSIVE)`. When the first result is AF_INET6, it binds a dual-stack `::` socket and logs IPv4 clients as v4-mapped addresses. On this Mac, `getaddrinfo` returns AF_INET6 first. glibc's passive path also builds the IPv6 entry first, but its RFC 3484 sort could reorder them. | Can't run it in the Ubuntu 24.04 VM (no containers allowed in this review). A harmless fix is `--bind 0.0.0.0`, or the lesson could mention the `::ffff:` form. |
| U2 | Step 76 · `0057:198` | "Restore both links with `--loss 0` and watch traffic return to DX once BGP re-establishes." With `frr defaults traditional`, the ConnectRetry timer is 120 s. After failed connection attempts during 100 % loss, re-establishment can take up to about 2 minutes, and a learner may think the restore failed. | Depends on where each peer is in its FSM when loss is removed. Not reproducible statically. Suggest adding "(can take up to ~2 min)" or `timers connect 10` in the lab configs. |

## What I checked and found correct

- **Step 72 / 0053:** CCNA §4.3 badge matches "Configure NAT/PAT on IOS XE routers".
  - IGW 1:1 NAT, with no bandwidth limit or hourly fee.
  - Public IPv4 USD 0.005 per hour, so 100 addresses cost USD 365 a month.
  - NAT gateway figures: 55,000 connections per unique destination per IP, `ErrorPortAllocation`, 5 Gbps scaling to 100 Gbps, and up to 8 IPs (2 Elastic IPs by default, quota up to 8).
  - Regional NAT: Nov 19 2025; up to 32 IPs per AZ; expansion takes up to 60 min; automatic and manual modes; `--availability-mode regional`; no private mode.
  - USD 0.045 per hour plus USD 0.045 per GB; EIGW; DNS64/NAT64 with `64:ff9b::/96`; IOS PAT syntax.
  - Lab: `step-71/vpc-up.sh` + `step-72/nat-up.sh`, traced packet by packet (policy routing, IGW DNAT/SNAT, NAT GW masquerade, `ct state new` drop, `send_redirects`/`rp_filter`, table 102 "break it"). All expected outputs follow.
  - Quiz keys and fill-ins are correct. The Java example compiles, and its output matches LPM semantics.
- **Step 73 / 0054:** CCNA §4.6 ACLs.
  - SG/NACL quotas: 60/60 rules, 5 SGs (up to 16), product ≤ 1,000; NACL 20 rules (up to 40).
  - Defaults; prefix lists count at their maximum entries; the CloudFront origin-facing prefix list; SG referencing over TGW (GA Sep 25 2024).
  - Untracked-flow rules and the ICMP-always-tracked rule.
  - Conntrack idle timeout: 432,000 s, but 350 s on Nitro v6. Both `conntrack_allowance_*` metrics; VPC BPA (Nov 2024); NAT GW port range 1024–65535; IOS `established`.
  - Lab: `sg.nft`/`nacl.nft` traced. The NACL drops the reply at `rule *`. `add rule … position <handle>` inserts *after* rule 90, as the lesson says. Removing rule 90 and joining the SG set both behave as described.
  - Graded lab (4/4) tests match the spec, including the trap case. All 5 quiz keys are correct.
- **Step 74 / 0055:** Peering facts: same-AZ peering traffic is free, inter-Region traffic is encrypted, 50 peerings per VPC (up to 125), non-transitive with no edge-to-edge routing.
  - TGW facts: 5,000 attachments, 20 route tables, 10,000 routes, 100 Gbps and 7.5 Mpps per attachment per AZ, MTU 8500/1500, peering is static-only, Connect is 5 Gbps per GRE peer.
  - Appliance mode: the CLI flag is right, and it is auto-enabled for Network Firewall/GWLB network-function attachments. Pricing is USD 0.05 per attachment-hour plus USD 0.02 per GB.
  - Lab: peering and TGW scripts traced, including the nexthop validation in non-main tables and the "half-fix" asymmetric return. All 5 quiz keys are correct, and the Java example output matches.
- **Step 75 / 0056:** Gateway vs interface endpoints, including reachability (no gateway endpoints from on-premises, peering or TGW). Interface endpoint pricing USD 0.01 per hour plus USD 0.01 per GB.
  - Proxy Protocol v2 endpoint-ID TLV. Cross-Region PrivateLink (Nov 2024 for endpoint services, Nov 2025 for AWS services) with `vpce:AllowMultiRegion`. Lattice GA in 2023; resource endpoints Dec 2024; bucket policy with `aws:SourceVpce`.
  - Lab: `/etc/netns/cons/hosts` bind-mount, DNAT+SNAT path, and the one-way behaviour (see U1). All 5 quiz keys are correct.
- **Step 76 / 0057:** Badges match the blueprint: §4.5 "Describe IPsec…" and §3.2.d "Floating static".
  - DX speeds 1/10/100/400 Gbps (400G since Jul 2024); hosted 50 Mbps–25 Gbps; MACsec on 10/100/400G at select locations.
  - VPN tunnels: 1.25 Gbps standard, 5 Gbps Large Bandwidth (Nov 2025, TGW and Cloud WAN only).
  - Local-preference communities 7224:7100/7200/7300. Maintenance signalling: 3× prepend, `7224:2200`, and RFC 8326 `65535:0`. BGP 30/90 s; BFD 300 ms × 3; SLA tiers 99.99/99.9/95.
  - Lab: `dxvpn.clab.yml` interfaces and addressing match the configs. Route-maps, prepends, the more-specific /24 → about 20 ms asymmetric RTT, and BFD vs hold timer all trace correctly.
  - The `clab tools netem set -t … -n <short name>` syntax is valid per containerlab docs. The `frr` kind enables all daemons, including bfdd. Image tags exist: `quay.io/frrouting/frr:containerlab-10.7.1` (7-arch manifest list) and `ghcr.io/srl-labs/network-multitool:v0.10.0`.
  - Graded lab (5/5) matches the spec. The Java example prints exactly the documented "Direct Connect, VPN, VPN". Quiz Q1–Q3 and Q5 are correct; Q4 is broken (F1).
- **Step 77 / 0058:** Physics figures are correct. I ran all Mac hands-on commands live:
  - `1.1.1.1/cdn-cgi/trace` gave `colo=MSP`.
  - The cdnjs headers show `cf-cache-status: HIT` and `s-maxage=30672000`.
  - `aws.amazon.com` resolves through `*.cloudfront.net` with `x-amz-cf-pop`.
  - Fastly returned 3 `x-served-by` entries plus `x-cache`.
  - Anycast lab: eBGP topology, AS-path loop behaviour, TTL 63/62 reasoning, drain and prepend steps traced. RFC 9111 `s-maxage` semantics are correct. All 5 quiz keys are correct, and the Java example output matches the text.
- **Step 78 / 0059:** NLB facts: flow hash includes the TCP sequence number; client-IP preservation defaults by target type and protocol; QUIC/TCP_QUIC passthrough (Nov 13 2025); cross-zone off by default; security groups only at creation.
  - ALB facts: cross-zone always on; XFF modes append/preserve/remove; deregistration delay 300 s. The 25 % / 6.25 % arithmetic is correct.
  - The nginx/whoami XFF lab is consistent with `$proxy_add_x_forwarded_for`. The forward references (Steps 28, 36, 37, 41) resolve to the right lessons. All 5 quiz keys are correct (authored "Correct!" prefixes are stripped by `quiz.js`).
- **Step 79 / 0060:** The network-model rules match kubernetes.io. kind v0.33.0 exists (Aug 2026), as does `kindest/node:v1.37.0`.
  - Lab: the kindnet ptp plumbing claims (per-Pod /32 to a veth, per-node /24 via the node IP, Pod default route via a gateway in the node range) are correct. Control-plane taint keeps the test Pods on the workers.
  - The netns/veth hands-on is correct. The Java `ShowInterfaces` example compiles and runs. All glossary anchors used in the range exist. All 4 quiz keys are correct.

Checks run: `python3 scripts/validate_labs.py` (all 8 lessons in range pass). The Java code-tab examples were extracted and run with `/opt/homebrew/opt/openjdk@25/bin/java` (all 8 compile and run). A quiz-key resolver script was run over all 39 questions. Live `curl`/`dig` covered 0058's Mac steps. Registry checks were done on quay.io, ghcr.io, Docker Hub and the GitHub releases for kind. The CCNA v2.0 blueprint PDF was read to check the badge wording.
