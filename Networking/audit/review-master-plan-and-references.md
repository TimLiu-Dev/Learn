# Review master-plan-and-references (2026-12-19)

## Course-level review: master plan, sequence, references, resources, mission, shared assets

I only changed files in my scratchpad. I stopped the temporary runners I started on ports 8798 and 8799. I did not re-report the issues other reviewers already found (hints JSON, misattached data-why, println stubs, breadcrumbs).

### Shared-asset bugs (most urgent first)

1. **[bug] Every lab fails with the runner as shipped.** Location: `scripts/LabRunner.class` and `scripts/runner.sh`.
   - **Problem:** `LabRunner.class` was compiled on Nov 7 at 02:59. `LabRunner.java` was edited at 03:05, after it. `javap` shows the bytecode for `RunHandler` differs from the source. `runner.sh` never recompiles, so the learner runs the stale class.
   - **Evidence:** I posted the reference solutions of 0001, 0019, 0041, 0069 and 0083 to the shipped class. All 5 failed to compile, with errors like "class Solution is public, should be declared in a file named Solution.java" and "class, interface… expected import java.util.*". With a fresh `javac` build, all 89 solutions pass and no starter code passes.
   - **Fix:** in `start()`, run `javac -d "$WORKSPACE_DIR" "$SCRIPT_DIR/LabRunner.java"` whenever the `.java` is newer than the `.class`. Also restart any runner that is already running.
2. **[bug/security] Any website can run code on the learner's Mac.** Location: `LabRunner.java` `setCorsHeaders`. It sends `Access-Control-Allow-Origin: *` on an endpoint that compiles and runs arbitrary Java. While the runner is up, any site the learner visits could run code on their machine. Chrome's local-network-access prompt is the only browser-side brake. **Fix:** accept only `Origin: null` (the `file://` pages) and require a random token that `runner.sh` writes for the pages to read. Alternatively, serve the course from the runner itself so the pages are same-origin.
3. **[bug] 22 labs report "0/0" tests.** Location: labs 0051–0072. Their harnesses print "Passed 3 of 3 tests." rather than `PASS:` or `SUMMARY:n/m`. The widget therefore shows "ALL TESTS PASSED! (0/0)" or "0/0 passed". Pass and fail still work through the exit code. **Fix:** make those harnesses print `SUMMARY:x/y`.
4. **[bug] Any runner error looks like "runner offline".** Location: `code-practice.js`. The client aborts after 4.5 s, but the server allows a 3 s run plus compile time. Any error, including an HTTP 500 or a JRE with no javac (`ToolProvider` returns null), lands in `catch` and shows the "runner offline" message. **Fix:** set the client timeout to about 8 s and branch on the HTTP status.
5. **[bug] Quiz feedback doubles its prefix.** Location: `quiz.js`. 343 `data-why` texts start with "Correct!" and 1,029 start with "Incorrect:". The script adds its own prefix, so the learner sees "Correct, first try! Correct! …" and "Not quite. Incorrect: …". Quiz scores are also never saved. **Fix:** strip the leading word from `data-why`, and save the first-try score per lesson in localStorage. That saved score can also feed progress tracking.
6. **[bug] Code tabs can break if storage is blocked.** Location: `code-tabs.js`. `localStorage.getItem` is called outside `try`, so if storage is blocked the whole script throws. **Fix:** wrap it in `try` like the other widgets.
7. **[bug] Printing in dark mode gives dark code blocks.** Location: `course.css` print block. The print rules reset only `--bg`, `--panel` and `--text`. In dark mode `--code-bg`, `--muted`, `--rule` and the layer colours stay dark, so code prints as black text on a dark background. **Fix:** reset every variable inside `@media print`.
8. **[bug] Much of the index page's styling never applies.** Location: `index.html` `<style>`.
   - Three typos: `ext-transform`, `op: 0` (so the filter bar never sticks) and `ransition`.
   - The markup uses `.module-head`, `.num`, `.stat-card`, `.stat-lbl` and `.module-grid`. The stylesheet defines `.module-header`, `.col-num` and `.stats-bar` instead, so most of the page's own CSS is dead.
   - The "Capstones" filter shows the whole of Modules 3C and 6B, not just the capstones.
   - The "All Modules (89)" button actually counts sessions.
9. **[nit] A lesson title shows raw HTML.** In 0073–0089 the headers are double-escaped, and the 0075 `<h1>` renders a literal "`<code>iproute2</code>`". This is separate from the breadcrumb issue.

### Master-plan usability and consistency

- **[gap] The index never tells the learner how to start.** There is no "start here" box. Install steps for JDK 25, OrbStack, Containerlab and Wireshark are missing. The runner command only appears inside a lab's error text. There is no review or spaced-repetition schedule and no progress tracking. **Fix:** add a "Start here" panel at the top of `index.html` covering those.
- **[structure] Use "Step N" labels rather than renumbering.** Display "Step 1–89" in the index tables and in each lesson's nav, and keep the 00NN filenames. Renumbering would churn every link, the localStorage keys and the learning records for no gain.
- **[gap] Progress tracking.**
  - Add a "done" checkbox per index row, stored in localStorage.
  - Add a "Mark complete" control in each lesson's nav.
  - Use the existing review lessons (0003, 0012, 0020, 0035, 0050, 0065) as scheduled re-takes, plus review dates at 1, 7 and 30 days.
- **Verified correct:**
  - Counts match: 89 sessions = 41 + 48, every module card count, and 8 reference sheets.
  - The prev/next `lesson-nav` in all 89 lessons follows the learner order exactly. There are no breaks, no duplicate navs, no broken internal links and no colliding storage keys.
  - `CURRICULUM.md` order matches `index.html`.
- **[factual] `CURRICULUM.md` promises content the lessons don't have.**
  - 0022 is described as covering "DoH/DoT", but no lesson mentions DoH or DoT.
  - 0062 is described as covering "Ingress/Gateway API", but "Gateway API" appears in zero lessons.
  - 0031 still lists "OCSP stapling" (see the currency notes under Reference sheets).
- **[gap] The glossary is unusable as it stands.** `GLOSSARY.md` is empty (540 B), is a `.md` file the browser course can't reach, and no lesson links to it. **Fix:** ship a `reference/glossary.html` with about 150 seeded terms and link it from lessons. Alternatively, keep the learner-built idea and add an "add 3 terms" step to each lesson.
- **[gap] Reference sheets are barely linked.** Only 12 lessons (0002–0012 and 0049) link to a reference sheet. Part 2 has essentially none.

### Sequence and load

- **[structure] Stated session times are far too low.** 57 lessons say "~25 minutes". The average lesson has about 1,640 words plus a quiz, two recall prompts, fill-ins, hands-on steps and a Java lab.
  - Realistic times: 60–90 minutes per lesson in Part 1, and 90–180 minutes in Part 2 if the labs are really done.
  - Course total: roughly 150–220 hours. At about 6 hours a week, the content can be finished in 2027.
  - **Fix:** restate the times.
- **[structure] Linux and Containerlab first in Part 2 is the right call, but the lab is never used again.** Only 0076, 0087 and a few passing mentions reference Containerlab or `vtysh`.
  - The hands-on steps in 0037–0050, 0077, 0078, 0080 and 0081 are Cisco `router#` show commands with no device to run them on.
  - The labs are Java simulations of the protocols (Dijkstra, BGP tie-breaks).
  - **Fix:** build one persistent Containerlab topology using FRR or ARM SR Linux, and reuse it with a short `.clab.yml` delta in every Part 2 lesson.
- **[structure] The automation lessons don't use the tools they teach.** The labs for 0083 (Python), 0084 (Ansible) and 0085 (Terraform) are Java re-implementations. Cisco's CCNA v2.0 is reported to expect candidates to *use* Ansible (third-party summary of the blueprint). **Fix:** rewrite these labs in real Python and Ansible against the Containerlab topology. Consider moving 0083 to right after 0076 so automation runs through the rest of Part 2.
- **Split:** the Part 1 / Part 2 split is right for an Android developer, and prerequisites come before use (VXLAN, then EVPN; BGP, then RPKI; Linux before Kubernetes).

### Coverage gaps and cuts

Compared against the 198 topic files in the roadmap.sh network-engineer source (`developer-roadmap` repo, `src/data/roadmaps/network-engineer`) and against 2027 job requirements:

- **[gap] MPLS L3VPN, VRF and route policy.** Zero hits for RD/RT; redistribution appears once; no policy-based routing. The roadmap has `mpls`, `mlps-vpn` and `vrfs`, and this is core for WAN and service-provider roles. **Fix:** add one session.
- **[gap] Network design.** Two-tier, three-tier, collapsed core and HA design principles get only 2 hits. They appear on the roadmap and in every senior interview.
- **[gap] Observability.** Prometheus, Grafana and Datadog appear on the roadmap and have 0 hits. Nmap and network-attack basics also have 0 hits. SYN floods, SYN cookies and DDoS mitigation are thin.
- **[gap] Android-specific networking.** Network Security Config, Doze and WorkManager background limits, offline-first design, and LTE/5G RRC power states are thin or missing for an Android developer. 0073 alone carries all of it.
- **[outdated/gap] Missing for 2027:**
  - AI/ML data-centre fabrics: RoCEv2, PFC/ECN lossless Ethernet, Ultra Ethernet (none found).
  - NetBox or Nautobot as source of truth (one mention).
  - kube-proxy nftables mode and Gateway API.
  - IPv6-only networks with 464XLAT/CLAT (2 hits).
  - Azure and GCP networking; the cloud material is AWS-centric.
- **[remove/trim] Low-value material:**
  - Compress 0051 SDN/OpenFlow into 0082.
  - Drop GLBP from 0077; it is Cisco-legacy.
  - EIGRP and RIP need only a one-paragraph mention.
- **Certification mapping (worth adding):**
  - CCNA 200-301 v2.0 goes live on Feb 3, 2027; v1.1 ends Feb 2, 2027. This is a natural mid-Part-2 milestone.
  - CCNP ENCOR 350-401 v1.2 has been live since Mar 19, 2026. Per secondary sources, wireless moved out to WLCOR 350-101 and the automation domain now includes AI.
  - AWS Advanced Networking Specialty fits after Module 5 (check the current exam version).

### Reference sheets

- **[factual] Three sheets don't contain what the index says.**
  - `lan-protocols.html` is listed as "Switching, 802.1Q, STP, OSPF, BGP & QoS". It actually covers ICMP, ARP, DHCP, routing, NAT and NDP (sessions 5 and 7–11).
  - `tools.html` is listed with "dig, tcpdump, ss, ip". It has none of those; it covers macOS `ifconfig`, `ping`, `traceroute`, `arp` and Wireshark for sessions 1–11.
  - `web-and-crypto.html` is listed as covering DNS, but has no DNS section.
  - **Fix:** retitle these three, and add a switching/STP/OSPF/IS-IS/BGP sheet (best-path order, timers, administrative distance), a Linux and dev tools sheet (`ss`, `ip`, `tcpdump`, `curl -w`, `openssl s_client`, `mtr`, `iperf3`), a DNS section and a QoS/DSCP table.
- **[bug] Stale session numbers.** `lan-protocols.html` cites "ARP spoofing (session 34)" and "stateful filtering (session 36)". Those are now 0080 and 0045.
- **[bug] The prev/next chain between sheets is broken.** `transport-and-sockets.html` and `web-and-crypto.html` have no prev/next links. `cloud-and-k8s` points back to `lan-protocols`, and `tools` points forward to the course home.
- **[factual] `transport-and-sockets.html`:**
  - The TCP state table's "Next State" column just repeats the state in each row, and LAST_ACK and CLOSING are missing.
  - It labels the TCP field "Data Offset (IHL)"; IHL is the IP header field.
  - It says "9 bits" of flags but lists 8.
  - It says SO_REUSEPORT uses "hardware RSS load balancing". It is actually a kernel hash across sockets, and macOS does no balancing at all.
  - It says "BBR replaces CUBIC", but CUBIC is still the Linux default.
- **[factual] `web-and-crypto.html`:** it says the QUIC Connection ID is "64-bit". It is variable length, 0–20 bytes.
- **[outdated] `web-and-crypto.html` for 2027:**
  - The TLS 1.3 key-share example is plain X25519. Hybrid X25519MLKEM768 is now the browser default. JDK 27 (JEP 527) makes it the default for Java TLS, and Oracle *plans* to bring JDK 25 to parity in the Oct 2026 CPU.
  - It doesn't mention certificate lifetimes: 200 days since Mar 15, 2026 and 100 days from Mar 15, 2027. Let's Encrypt drops to 64 days on Feb 10, 2027.
  - Let's Encrypt removed OCSP from its certificates in May 2025, so OCSP stapling teaching is stale.
  - ECH is missing.
- **[outdated] `cloud-and-k8s.html`:**
  - It presents IPVS as the way to scale. IPVS was deprecated in Kubernetes 1.35, removal is planned for 1.40, and nftables mode is the recommendation. Lessons 0062 and 0065 also say "migrate to IPVS"; pass that to the lesson reviewers.
  - Ingress is mentioned with no Gateway API, but ingress-nginx retired in March 2026 and Gateway API is the recommended path.
- **[factual] `netdevops-and-automation.html`:**
  - The NETCONF example `<commit confirmed-timeout="120"/>` is not valid syntax. It should be `<commit><confirmed/><confirm-timeout>120</confirm-timeout></commit>` (RFC 6241 §8.4).
  - It gives gNMI port 443. The IANA default is 9339.
- **Good:** `layers.html` and `addressing.html` are accurate, well sourced and print-friendly.

### Resources and communities

- **[outdated] Book editions.**
  - Kurose & Ross has no edition listed. The 9th edition (Pearson, summer 2025) has new wireless/5G and CDN material.
  - High Performance Browser Networking dates from 2013; mark it as dated.
- **[bug] Dead link.** The Ansible network docs link redirects to a 404. The other 14 links I checked return 200.
- **[gap] Missing high-trust resources:**
  - Books: *Network Programmability and Automation*, 2nd ed. (O'Reilly, 2023); Dinesh Dutt, *Cloud Native Data Center Networking*; the CCNA v2.0 Official Cert Guide.
  - Links: RFC 9000/9114, the IETF hybrid-TLS draft, the Kubernetes Gateway API docs.
- **[gap] No communities are listed.** Add r/networking, NANOG (mailing list and talk videos), Network to Code Slack, Packet Pushers, ipSpace.net, APNIC Blog, RIPE Labs and MANRS.

### Mission

- **[structure] The mission isn't measurable or realistic.** Going from zero networking knowledge to "Senior Software Developer & Senior Network Engineer in 2027" is not credible; seniority comes from years of production ownership. Restate it as "senior-level knowledge and interview-ready by December 2027" with dated milestones:
  - Part 1 done by a set month.
  - CCNA v2.0 passed by a set month.
  - A public Containerlab EVPN repo.
  - Both capstones published.
  - An instrumented Android networking demo.
- **[factual] Some mission claims aren't true yet.**
  - "Java 25 verified coding labs": the labs only work after a fresh compile (bug 1).
  - "Calibrated against roadmap.sh": see the coverage gaps above.
  - The "why" is only implicit and should be stated.

### Top 7 recommendations, ranked

1. Make `runner.sh` recompile `LabRunner.java`; every lab fails today. In the same change, restrict the runner to `Origin: null` plus a token.
2. Add a "Start here" panel to the index: setup steps, the runner command, Step 1–89 labels, per-lesson done checkboxes, review dates, and links to the glossary and reference sheets.
3. Build one reusable Containerlab topology and use it in every Part 2 lesson. Rewrite the 0083–0085 labs in real Python and Ansible.
4. Fix the reference library: retitle the three mislabelled sheets, add routing/switching, Linux-tools and DNS sheets, correct the factual errors above, and repair the prev/next chain.
5. Do a 2027 currency pass: post-quantum TLS, certificate lifetimes and the end of OCSP, nftables kube-proxy and Gateway API, IPv6-only/CLAT, NetBox, Prometheus/Grafana, and a half-session on AI fabrics (RoCE).
6. Close the coverage gaps: add sessions on MPLS L3VPN/VRF/route policy and on network design, and strengthen DDoS/security and the Android-specific material. Trim SDN/OpenFlow and GLBP.
7. Rewrite `MISSION.md` with measurable milestones and a certification map (CCNA v2.0 from Feb 3, 2027, then ENCOR v1.2, then AWS ANS). Update `RESOURCES.md` with current editions, the communities list and the Ansible link fix. Restate realistic session times, about 150–220 hours in total.

Sources: [roadmap.sh network-engineer source data](https://github.com/kamranahmedse/developer-roadmap) · [K8s IPVS removal plan](https://kubernetes.io/blog/2026/11/16/ipvs-removal/) · [KEP-5495](https://www.kubernetes.dev/resources/keps/5495/) · [Ingress NGINX retirement](https://kubernetes.io/blog/2025/11/11/ingress-nginx-retirement/) · [JEP 527](https://openjdk.org/jeps/527) · [Oracle PQC in LTS JDKs](https://blogs.oracle.com/java/post-quantum-cryptography-in-long-term-support-jdk-releases) · [Let's Encrypt upcoming features](https://letsencrypt.org/upcoming-features/) · [Let's Encrypt 90→45 days](https://letsencrypt.org/2025/12/02/from-90-to-45.html) · [DigiCert validity schedule](https://www.digicert.com/faq/tls-ssl-certificate-validity) · [CCNA v2.0 exam topics](https://learningcontent.cisco.com/documents/marketing/exam-topics/200-301_CCNA_v2.0_Exam_Topics_PDF.pdf) · [CBT Nuggets CCNA 2.0](https://www.cbtnuggets.com/blog/ccna-2-0-what-s-new-and-how-to-prepare) · [ENCOR v1.2 topics](https://learningcontent.cisco.com/documents/marketing/exam-topics/350-401-ENCORE-v1.2.pdf) · [Kurose & Ross 9th ed.](https://gaia.cs.umass.edu/kurose_ross/ninth.php)