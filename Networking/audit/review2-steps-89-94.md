# Review 2: Steps 89–94 (independent)

Reviewer scope: lessons 0085 (Step 89), 0070 (Step 90), 0071 (Step 91), 0086 (Step 92), 0087 (Step 93), 0072 (Step 94); labs `labs/auto/step-89`, `labs/auto/step-92`, `labs/bgp/step-90`, `labs/wan/step-91`, `labs/wan/step-93`, `labs/evpn/step-93`. Review date: 2026-12-22. Nothing was edited apart from this file. No containers were started.

## Summary

| Step | Lesson | Verdict | P1 | P2 | P3 |
|---|---|---|---|---|---|
| 89 | 0085 Terraform / GitOps | Ready | 0 | 0 | 1 |
| 90 | 0070 Facebook 2021 autopsy | Ready (minor fixes) | 0 | 0 | 5 |
| 91 | 0071 MTU black holes autopsy | Ready (minor fixes) | 0 | 0 | 2 |
| 92 | 0086 Automation outages autopsy | Ready (minor fixes) | 0 | 0 | 2 |
| 93 | 0087 Capstone 2 | Needs fixes | 0 | 1 | 2 |
| 94 | 0072 Final Master Challenge | Ready (minor fixes) | 0 | 0 | 2 |
| **Total** | | | **0** | **1** | **14** |

Global checks run:
- `python3 scripts/validate_labs.py`: all six graded labs pass with their solutions (0070 10/10, 0071 10/10, 0072 10/10, 0085 7/7, 0086 3/3, 0087 10/10).
- `check_starters.py`: every starter fails as intended (0070 5/10, 0071 2/10, 0072 1/10, 0085 2/7, 0086 0/3, 0087 1/10).
- `audit_course.py`: no errors in this range.
- `bash -n` on `acceptance.sh`, `chaos.sh` and `dci-up.sh`: OK.
- The Java examples (Backoff, Cidrsubnet, MtuProbe, DnsProbe, BfdTimes, AddressPlan) run on JDK 25, and their printed output matches the output shown in the lessons.

## Findings

| ID | Sev | Step/file:line | Problem | Evidence (quote + source URL or check run) | Suggested fix |
|---|---|---|---|---|---|
| R2-89-01 | P3 | 89 · `labs/auto/step-89/plan-guard/main.tf:18` | The comment says "Step 5 of the lab: uncomment", but the `prevent_destroy` step in the lesson is step 7 (`lessons/0085-*.html:152`, the 7th `<li>` of `ol.steps` starting at line 121). | Counted the `<li>` items in `ol.steps` (lines 122, 129, 133, 134, 139, 145, 152). | Change it to "Step 7 of the lab". |
| R2-90-01 | P3 | 90 · `lessons/0070-…:97`, fill-in `:139`, diagram `:82` | The lesson says Cloudflare "reported **its** DNS resolvers worldwide" handling 30x, and the fill-in reads "Cloudflare's resolvers worldwide handled about 30 times". Cloudflare's sentence refers to resolvers in general ("because Facebook and their sites are so big, we have DNS resolvers worldwide handling 30x more queries than usual"). For its own service it says "we were able to keep servicing our users with minimal impact". | https://blog.cloudflare.com/october-2021-facebook-outage/ | Say "Cloudflare reported DNS resolvers worldwide 'handling 30x more queries than usual'". In the fill-in, use "Resolvers worldwide handled about __ times…". |
| R2-90-02 | P3 | 90 · `lessons/0070-…:106` | The timeline row reads "Peak of BGP routing changes … **mostly withdrawals**". Cloudflare's text says only "a peak of routing changes from Facebook" and "Routes were withdrawn". "Mostly" does not appear in the source. | Same Cloudflare post. | Drop "mostly", or write "routes withdrawn". |
| R2-90-03 | P3 | 90 · `lessons/0070-…:85` | The diagram heading reads "Why recovery took about six hours (**Meta**, 5 Oct)". Neither Meta post gives a duration. The roughly six hours (≈15:40–21:20 UTC) come from Cloudflare's timeline. | https://engineering.fb.com/2021/10/05/networking-traffic/outage-details/ ; https://about.fb.com/news/2021/10/update-about-the-october-4th-outage/ | Either "Why recovery took hours (Meta, 5 Oct)", or credit the six hours to Cloudflare. |
| R2-90-04 | P3 | 90 · `lessons/0070-…:167` vs `labs/bgp/step-90/dns-healthcheck.sh:35-45` | Lab step 4 expects "three `backbone FAIL` lines, then `check failed 3x -> WITHDRAW`". The script prints `backbone FAIL` only when fails = 1 and 2. On the third failure it prints the WITHDRAW line instead, so the learner sees two FAIL lines. | Static read of the script: `if [ "$fails" -ge 3 ] … echo "… check failed ${fails}x -> WITHDRAW"` … `else echo "$ts backbone FAIL (${fails} in a row)"`. | Change it to "two `backbone FAIL` lines, then `check failed 3x -> WITHDRAW …`". |
| R2-90-05 | P3 | 90 · `lessons/0070-…:94` (sidenote) | The sidenote says "All quotes in this list are from it" (Meta's post), but item 4 of the same list (line 97) quotes Cloudflare. | Lines 94 and 97. | Change it to "Quotes in items 1–3 are from it", or similar. |
| R2-91-01 | P3 | 91 · `lessons/0071-…:158` | The lesson quotes QUIC as saying an endpoint "SHOULD use DPLPMTUD". That cuts RFC 9000 off mid-sentence and drops the alternative it allows. | RFC 9000 §14: "An endpoint SHOULD use DPLPMTUD (Section 14.3) or PMTUD (Section 14.2.1) to determine whether the path to a destination will support a desired maximum datagram size" (https://www.rfc-editor.org/rfc/rfc9000#section-14). | Quote the full phrase: "SHOULD use DPLPMTUD … or PMTUD". |
| R2-91-02 | P3 | 91 · `lessons/0071-…:106` (table) | The row "AWS: Internet gateway, VPN, inter-Region → 1500" leaves out AWS's two exceptions: inter-Region **VPC peering** carries 8500, and the inter-Region 1500 limit applies "unless a transit gateway is used". | AWS EC2 network MTU doc: "MTU limit 1500 bytes … Traffic between AWS Regions, unless a transit gateway is used · MTU limit 8500 bytes · Traffic over an inter-region VPC peering connection" (https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/network_mtu.html). | Add "(inter-Region VPC peering: 8500)" or "between Regions without TGW". |
| R2-92-01 | P3 | 92 · `lessons/0086-…:285, 300/338, 374` | Three problems in the Java lab. (a) The spec says "roll back every device applied so far, **newest first**", but test 1 uses `containsAll`, so a wrong order still passes. (b) The Javadoc refers to `actualBgpPeersAfterApply`, which isn't defined anywhere in the starter; the solution uses `bgpCount`. (c) There are only 3 tests. | Read the harness: `d1.rolledBack.containsAll(List.of("r1", "r2", "r3"))`. | Assert `List.of("r3","r2","r1")` with `equals`. Name the real input in the Javadoc. Consider a 4th test (a later ring fails, so earlier rings' devices are rolled back too). |
| R2-92-02 | P3 | 92 · `lessons/0086-…:85` vs `:285` | The health gate is defined in §5 as "at least its baseline number of BGP **routes**". The Java lab, which "is the orchestrator behind §5" and promises "the same threshold", gates on BGP **peer count** (`minBgpPeers`). | Lines 85 and 285. | Use one metric in both places, either peers or routes. |
| R2-93-01 | **P2** | 93 · `lessons/0087-…:128` (chaos table), `:437` (keypoint); `labs/wan/step-93/chaos.sh:45-47` | The lesson says that at 20% loss, BFD seeing 3 consecutive misses "is rare, so the tunnel mostly stays 'up'", and the keypoint says "the session stays up and nothing reroutes". With the lab's actual timers, a BFD down during `gray-a` is the **likely** outcome. `wan_a` impairs both inet egresses (`eth1` and `eth3`), so each direction loses 20%. BFD tx is 300 ms, jittered to 75–100% (about 95 packets per direction in roughly 25 s). Detection needs a gap above 900 ms, which takes 3 lost packets in a row. Expected runs: ≈ 95 × 0.2³ × 0.8 ≈ 0.6 per direction. A learner who sees a flap and a reroute will think their config is wrong. | Monte Carlo of the lab's timers (tx 300 ms × U(0.75,1.0), detect 900 ms, 20% loss per direction, 25.5 s, 2 directions, 20,000 runs): P(at least one BFD down) = **0.71**. Config: `solution/branch.conf:29-33` (`transmit-interval 300`, `detect-multiplier 3`). | Reword the expectation: "BFD may flap once or twice (3 misses in a row happen about once per direction in 25 s); most of the time the tunnel stays up while TCP crawls. Either way, liveness checks don't measure quality." Alternatively, lower the loss to 10% (expected ≈ 0.09 runs per direction). |
| R2-93-02 | P3 | 93 · `labs/wan/step-93/chaos.sh:8, 45-47`; `lessons/0087-…:128` | The script header and the lesson both say `gray-a` lasts "30 s". The impairment actually lasts iperf3 `-t 10` (plus about 1 s of setup) and then `sleep 15`: about 26 s. | Static read of the script. | Say "about 25 s", or change `sleep 15` to `sleep 19`. |
| R2-93-03 | P3 | 93 · `labs/evpn/step-93/solution/leaf3.conf:50`, `leaf4.conf:50` | The comment "'timers connect 5': after a chaos test, retry …" sits in the default `router bgp` block. The only `timers connect 5` is on the VRF DCI neighbour, at line 73. | grep on both files. | Move the comment next to line 73. |
| R2-94-01 | P3 | 94 · `lessons/0072-…:100` (A6 correct-option `data-why`) | The question is set in **nftables** mode, and the explanation says "ICMP echo matches nothing". In nftables mode, kube-proxy installs a `cluster-ips-check` chain (jumped to from filter-forward and filter-output for `ct state new`) whose rule is `ip daddr @cluster-ips reject`. A ping to an active ClusterIP therefore gets an ICMP unreachable straight back, not silence. The answer chosen (virtual IP, rules match only Service ports) is still the right one. | kubernetes/kubernetes `pkg/proxy/nftables/proxier.go`: `// reject traffic to invalid ports of ClusterIPs` … `ipX, "daddr", "@", clusterIPsSet, "reject"`, and `{clusterIPsCheckChain, filterForwardChain, "ct state new"}` (https://github.com/kubernetes/kubernetes/blob/master/pkg/proxy/nftables/proxier.go). | Change it to "…ICMP echo isn't DNATed; in nftables mode kube-proxy rejects it, so ping reports 'Destination Port Unreachable' (iptables mode: silence)". The same sentence in Step 81 (`0062-…:58`, outside this range) should be checked by that step's reviewer. |
| R2-94-02 | P3 | 94 · `lessons/0072-…` CCNA mapping table, 4.0 row | §4.5 "Describe IPsec remote access and site-to-site VPNs" is mapped to **A15**, which is a WireGuard question. Only B1 (an unnamed "site-to-site tunnel") is left as a loose fit. | Blueprint: "4.5 Describe IPsec remote access and site-to-site VPNs (protocols and transport modes)" (https://learningcontent.cisco.com/documents/marketing/exam-topics/200-301_CCNA_v2.0_Exam_Topics_PDF.pdf). | Map §4.5 to B1 only and mark it thin, or add an IPsec item. |

## Uncertain items

1. **Step 90, lab step 5** (`lessons/0070-…:171`): `docker logs … clab-bgp-r1 | grep 192.0.2.0` relies on FRR's `log stdout` debug output reaching the container log. FRR's docker-start runs watchfrr, which starts the daemons daemonised, so their stdout may not reach `docker logs`. I couldn't confirm without running the lab. The robust option is `vtysh -c 'show bgp ipv4 unicast 192.0.2.0/24'`, or `log file` plus `tail`.
2. **Step 91, lab step 3** (expects tcpdump `length 1448`): on veth with TSO/GSO enabled, a capture on the sending host can show GSO super-segments (for example `length 2896`) before segmentation. A capture on the router or receiver shows 1448. This depends on the capture point. If the lesson captures on the server, consider `ethtool -K eth1 tso off gso off`.
3. **Step 93, acceptance**: the static analysis says the solution configs satisfy all 20 checks, and the skeleton passes about 7, matching the lesson. One check, BFD count 3 on leaf4, assumes `show bfd peers brief` without `vrf` lists VRF sessions as well. I believe FRR does this, but I didn't confirm it by running the lab.
4. **Step 93, `flap-a`** (`lessons/0087-…:129`, "the BGP session to A re-establishes every time"): up windows are 5 s, connect-retry is 5 s, and BFD bring-up comes on top. BGP may stay down through some flaps and not re-establish every time. Hedge it as "usually".

## What I checked and found correct

- **Step 89 (0085):**
  - Terraform: the BSL switch (Aug 2023, from 1.6), the IBM close (27 Feb 2025) and Terraform 1.17.x being current all check out, as does the removal of the Homebrew `terraform` formula.
  - OpenTofu: 1.13.x is current and the CNCF Sandbox date (23 Apr 2025) is right.
  - Testing and state: `use_lockfile` (TF 1.10/1.11, DynamoDB locking deprecated), `mock_provider` (TF 1.7 / OpenTofu 1.8) and the JSON-plan delete scan are accurately described.
  - Batfish/pybatfish versions are current.
  - Labs: `cidrsubnet` gives 10.100.32.0/20, and `tests/expect_failures` is consistent.
  - The Java lab tests catch both bugs. Quiz answers 2,0,3,1,2,3 are correct, and the §5.3 badge fits.
- **Step 90 (0070):**
  - Every Meta quote (engineering post of 5 Oct 2021 and newsroom post of 4 Oct) matches exactly.
  - The Cloudflare times match: 15:40 peak, ~15:50 SERVFAIL on 1.1.1.1, 21:00/21:17 BGP back, 21:20 resolving, 21:28 app reconnected.
  - The prefixes 185.89.218.0/23 and 129.134.30.0/23 and "% Network not in table" match. The authors are right: Martinho and Strickx for Cloudflare, Janardhan for Meta.
  - The lab topology, addressing, dnsmasq and nginx are consistent, and the Java lab matches its spec.
  - Quiz answers 1,3,0,2,1 are correct.
- **Step 91 (0071):**
  - Cloudflare 2015 PMTUD/ECMP post: the facts and author/date are right.
  - The AWS figures match: Redshift PMTUD guidance, S2S VPN 1446/1406 with no PMTUD, and TGW PMTUD and MSS behaviour.
  - The RFC citations are accurate: RFC 8200 §4.5, RFC 8899, RFC 4890, and the RFC 9000 1200/DF quotes.
  - The Linux settings are right: `tcp_mtu_probing`, `mtu_expires` 600, and DNS Flag Day 1232.
  - Commands are right: IOS `ping … df-bit` and the nft MSS clamp.
  - On macOS, `pmtud_blackhole_*` sysctls are 1/1200 and `ping -D -s 1473` gives "Message too long", both verified live.
  - The lab nft "bad hardening" rule, MTU 1400 and the clamp to 1360 are consistent. The Java lab and quiz (2,0,3,1,0) are correct.
- **Step 92 (0086):**
  - Rogers 2022 checks out against the archived CRTC/Xona summary: times, >12M users, the sixth of seven phases, the ACL filter removed, ~10k vs >900k routes, the risk rating downgraded to Low, SIM swaps, ~14 h to root cause and the recommendations.
  - Cloudflare 21 Jun 2022 matches: 19 DCs, 4%/50%, every timestamp from 03:56 to 07:42, and the quotes.
  - Cloudflare 18 Nov 2025 and 5 Dec 2025 match: times, 200 vs ~60 features, ~28% and 25 min. The Code Orange post (19 Dec 2025) matches too.
  - The CCNA §5.1/5.2 wording and the OWASP LLM01/LLM06 quotes are exact.
  - SR Linux `confirm_timeout` and `tools system configuration confirmed-accept` are right.
  - `canary.yml` and the inventory and configs are consistent, Backoff prints 109, and quiz answers 2,0,3,1,2,3 are correct.
- **Step 93 (0087):**
  - Statically, the solution configs pass all 20 acceptance checks:
    - BFD counts are 2/4/2/3.
    - Path checks hold: local-pref 200 on A, and the prepends ×3 on B and toward leaf3.
    - No /32 or 169.254 routes leak, thanks to the le 24 lists and DCI-OUT.
    - The MSS clamp strings are present, and the data plane ends at 1380.
  - The skeleton reaches about 7/20, as the lesson says.
  - The `chaos.sh` netem and veth syntax and `dci-up` addressing are correct, and the WireGuard key pairs match (verified with X25519).
  - The cited figures are right: AWS DX BFD 300 ms × 3 and hold 90 s, VPN DPD ≥ 30 s, FRR dampening defaults and caveats, RFC 7196 thresholds and the RFC 5880 detection formula. BfdTimes output matches.
  - The fill-ins (900/64512/preference/1380) and quiz answers (1,2,0,3) are correct.
- **Step 94 (0072):**
  - All 32 Part A answers are correct, each `Revise: Step N` points to the right lesson, and the 25 Part 2 / 7 Part 1 split holds.
  - Currency claims hold. ASPA is still a draft: datatracker shows -34, not an RFC. IPVS is deprecated since 1.35 (KEP-5495; the v1.35 notes). Counter32 wraps in 3.4 s at 10 Gb/s.
  - The Part B outputs are realistic and their keypoints correct: tcpdump RTO doubling 218/440/880 ms, 1448 + 52 = 1500, FRR `(Policy)` / RFC 8212, IOS severities 3/5, and the four prompt components of §5.2.
  - Part C's times add up to 45 min, and AddressPlan output matches the lesson.
  - The Part D tests match the spec, and the solution gets 10/10.
  - The CCNA mapping table matches the blueprint: domain names, weights 25/25/20/20/10, sub-items 2.1.b, 2.5.c–d, 3.1–3.4, 4.1/4.3/4.4/4.6/4.7, 5.1–5.6, and go-live 2027-02-03 (the v1.1 last day is 2027-02-02).
  - The mission table matches MISSION.md.
