# Course Audit — 2026-12-19

Eight parallel reviews (7 lesson groups + master plan) plus automated checks. Full per-lesson findings, with sources, are in the `review-*.md` files in this folder.

## Verdict

The course skeleton is sound: the order respects prerequisites, the nav chain is unbroken, counts match, and all 89 Java labs are real exercises (solutions pass, starters fail). But it is **not ready to learn from as-is**:

- **Every lab failed in the browser** (stale runner build). Fixed.
- **~45 quiz questions** show explanations attached to the wrong options. The Nov 15 audit missed them.
- **Factual errors** in most lessons, plus **2027-currency gaps** concentrated in TLS/PKI, cloud/Kubernetes, Android and security.
- **Part 2 has almost no runnable hands-on work.** It uses Cisco CLI with no device, and the Containerlab lab built in 0076 is never reused.
- **Capstone 1 does not deliver its promise** (no proxy, healthz or drain; every file returns 403). **Capstone 2 cannot be done on a laptop.**
- **Session times are understated** ("~25 min" vs realistic 60–180 min; ~150–220 hours total).

## Already fixed (2026-12-19)

| Fix | Files | Verified by |
|---|---|---|
| Runner auto-recompiles when source is newer than class (stale class broke every lab) | `scripts/runner.sh` | All 89 solutions pass and all 89 starters fail via HTTP, as the browser sends them |
| Runner no longer runs code for any website: only `Origin: null` (file:// pages) plus a per-start secret token | `LabRunner.java`, `runner.sh`, `code-practice.js`, `.gitignore` | Foreign origin → 403; missing token → 403 |
| Client timeout 4.5 s → 10 s; HTTP errors shown as errors, not "runner offline" | `code-practice.js` | — |
| 22 labs (0051–0072) reported "0/0 tests" | lesson harnesses | `validate_labs.py` 89/89 |
| 💡 Hint button silently broken (invalid JSON) | 14 lessons | `json.loads` on all hint blocks |
| Doubled quiz verdicts ("Correct, first try! Correct! …") | `assets/quiz.js` | — |

## Remaining work, by priority

### P1 — Correctness (fix before learning each lesson)
1. **Mismatched quiz `data-why`.** 0001, 0008, 0009, 0011, 0012 (×8), 0016, 0024, 0025, 0026, 0027, 0028, 0029, 0030, 0035, 0040, 0041 (×2), 0044, 0045, 0046, 0047, 0048, 0054, 0055, 0058, 0059, 0062, 0063, 0068, 0070, 0071.
2. **Wrong quiz answers.** 0022 Q3, 0026 Q3, 0028 Q3, 0049 Q2, 0072 Q4/Q7/Q13.
3. **Corrupted option markup.** 0017 (×2), 0022, 0032 Q1.
4. **Labs that contradict their lesson.**
   - 0002 frame size (1460/1518)
   - 0006 /31 and /32
   - 0011 RFC 5952 form
   - 0015 missing CLOSE_WAIT/LAST_ACK
   - 0016 out-of-order ACK
   - 0017 RTO vs halving
   - 0034 jitter test
   - 0078 BFD Detect Mult
5. **Factual errors** (see each review file). Highlights:
   - TIME_WAIT/MSL; CUBIC β = 0.7; BBR overclaims
   - QUIC connection-ID size/reuse; "private key encrypts"; HPACK index
   - ROV vs leaks; YouTube AS36561; WireGuard ≠ RFC 8439; IKEv2 terminology; 802.1AX; STP priority/cost
   - AWS default VPC, NACL default, TGW DX-vs-VPN priority
   - TACACS+ obfuscation; RFC 9112 smuggling rule; Meta 2021 outage details
6. **macOS commands that fail.**
   - openssl/curl need Homebrew (0028, 0030, 0032); `s_client` needs `-servername` (0031)
   - `nc -G` not `-w` (0067); `ping -z` not `-Q` (0048); no `telnet` (0042)
   - `airport` removed (0088); wrong container names (0076)
7. **Wrong cross-references** (0002, 0007, 0010; lan-protocols reference sheet); stale `example.com` IP; dead links (hpbn UDP, Systems Approach sockets, Ansible docs).
8. **Answer-position bias** (D correct only 16%) and correct-option-longest giveaways (12+ questions). Rebalance after the content fixes.

### P2 — 2027 currency
- **TLS/PKI:** X25519MLKEM768 hybrid key share; OCSP end of life → CRLs/CRLite; SC-081 lifetimes (200 d now, 100 d from 2027-03-15); Let's Encrypt 64 d from 2027-02-10; ECH (RFC 9849); RFC 9525.
- **Android (0073):** pinning "not recommended"; CT default on API 37; OkHttp 5 has no HTTP/3 (use Cronet/HttpEngine); Happy Eyeballs on by default.
- **IPv6-mostly:** DHCP option 108, PREF64, CLAT (0008, 0011).
- **DNS (0022):** DNSSEC, DoH/DoT/DoQ, SVCB/HTTPS records (promised by the curriculum, absent).
- **Kubernetes:** IPVS deprecated (1.35) → nftables mode; Cilium sockops removed → socket-LB/netkit; Istio native sidecars and ambient GA; ingress-nginx retired → Gateway API; CNI spec 1.1.
- **AWS:** Regional NAT Gateway; public IPv4 charge; IMDSv2; 5 Gbps VPN tunnels; TGW 100 Gbps.
- **Routing security:** ASPA (still a draft), RFC 9234; table sizes 1.09 M prefixes / 80 k ASes.
- **Other:** Blast-RADIUS and RFC 9887; Terraform `use_lockfile` and OpenTofu; Wi-Fi 7 section; SASE/SSE; JA4; 802.3dj; L4S; RACK-TLP; JEP 491.

### P3 — Learnability
- Replace or remove the println-stub "Code Example" panels (0011, 0013–0050); relabel the YAML/FRR/HCL/Python tabs (0076–0087).
- Part 2: one reusable Containerlab/FRR topology with a short exercise per lesson in place of Cisco show-command reading. 0083–0085 labs in real Python/Ansible/Terraform.
- Rebuild Capstone 1 (0069: proxy, healthz, drain, tested) and Capstone 2 (0087: runnable reference topology, netem chaos).
- Review lessons 0020, 0035, 0050, 0065, 0072 need real interleaving.

### P4 — Master plan and support material
- `index.html`:
  - "Start here" panel (setup, runner, order); "Step N" labels instead of renumbering
  - Per-lesson done checkboxes and spaced-review dates
  - Fix dead CSS (typos, class-name mismatch)
- Realistic session times; restate the total as ~150–220 hours.
- Glossary as `reference/glossary.html`, linked from lessons.
- Reference sheets:
  - Retitle 3 mislabelled sheets; fix errors; repair prev/next
  - Add routing/switching, Linux tools and DNS sheets
- `RESOURCES.md`: Kurose & Ross 9th ed., communities (r/networking, NANOG, Network to Code Slack, Packet Pushers, ipSpace, APNIC/RIPE Labs), newer books.
- Possible new sessions: MPLS L3VPN/VRF/route policy; network design; Gateway API + NetworkPolicy; AI fabrics (RoCEv2/Ultra Ethernet); observability (Prometheus/Grafana, sFlow). Trim SDN/OpenFlow and GLBP.
- `MISSION.md`: measurable milestones; certification map (CCNA 200-301 v2.0 live 2027-02-03 → ENCOR v1.2 → AWS ANS).
- Smaller asset bugs: code-tabs localStorage outside `try`; dark-mode print colours; double-escaped titles in 0073–0089.

## Overhaul status (updated 2026-12-21)

| Area | Status |
|---|---|
| Steps 1–12 (0001–0012) | ✅ Fixed and verified |
| Steps 13–24 (0013–0024) | ✅ Fixed and verified (DNSSEC/DoH/SVCB now taught in 0022; labs 0016/0017/0019 corrected) |
| Steps 25–35 (0025–0035) | ✅ Fixed and verified (TLS now cites RFC 9846; hybrid PQ is RFC 10024) |
| Steps 36–41 (0073, 0074, 0066–0069, Capstone 1) | ✅ Fixed and verified. Capstone 1 delivers proxy, /healthz and SIGTERM drain; reference server tested on JDK 25 |
| Steps 42–43 (0075, 0076) + `labs/` infrastructure | ✅ Six shared Containerlab topologies (`routing`, `l2`, `bgp`, `evpn`, `wan`, `auto`) plus `cloud-replica` and `k8s`; `preflight.sh` |
| Steps 44–51 (0036–0041, 0077, 0078) | ✅ Labs on `l2`/`routing`; 0039's lab bug fixed; BFD formula per RFC 5880 |
| Steps 52–57 (0042–0044, ✦0090, 0047, 0079) | ✅ BGP/RPKI current to Dec 2026; new MPLS L3VPN/VRF session with VRF-lite fallback |
| Steps 58–64 (0045, 0046, 0089, 0048, ✦0091, 0049, ✦0092) | ✅ strongSwan + WireGuard, Suricata, tc/FQ-CoDel; new AI-fabric and observability sessions |
| Steps 65–69 (0080, 0088, 0081, ✦0093, 0050) | ✅ FreeRADIUS, Wi-Fi 7, FRR PIM; new network-design session; 0050 rebuilt as an interleaved review |
| Steps 70–85 (cloud, Kubernetes, ✦0094) | ✅ netns/Containerlab cloud replicas; kind-based Kubernetes labs; new Gateway API + NetworkPolicy session |
| Steps 86–89, 92 (0082–0086) | ✅ Real ncclient/gnmic, Netmiko/NAPALM/Nornir, Ansible and `tofu test` runs against SR Linux |
| Steps 90, 91, 93, 94 (autopsies, Capstone 2, final exam) | ✅ Primary-sourced autopsies with lab reproductions; Capstone 2 runnable (20 acceptance checks, chaos tests, runbook); cumulative final mapped to CCNA v2.0 and the mission |
| CCNA v2.0 §5.1–5.2 (agentic/generative AI) | ✅ Taught in Step 92 §6 |
| Reference library | ✅ Glossary 444 terms; cloud-and-k8s and netdevops sheets updated; lab READMEs match step folders |
| `index.html`, `CURRICULUM.md` | ✅ 94 steps with titles and descriptions; `CURRICULUM.md` rewritten as the step map |
| `MISSION.md`, `NOTES.md`, `RESOURCES.md` (AI/ML gap filled), learning record 0009 | ✅ |
| Quiz answer positions | ✅ Checked: 518 questions, A 130 / B 138 / C 136 / D 114; correct option never clearly the longest; no lesson has 3 in a row or >50% in one slot |
| Navigation | ✅ Regenerated; all 94 prev/next links and title Step numbers verified |
| Kotlin compile-checks | ⏭ Skipped by learner choice (no `kotlinc`); Java examples all run on JDK 25 |
| Containerlab labs | ⚠ Doc-verified only; first real run happens when the learner installs OrbStack at Step 42 |

## Independent review of Part 2 (2026-12-22)
Seven fresh reviewers read Steps 42–94 without seeing the earlier audit. Reports are `audit/review2-steps-*.md`; brief is `REVIEW2-BRIEF.md`.

| | P1 | P2 | P3 | Outcome |
|---|---|---|---|---|
| Findings | 9 | 26 | 73 | All fixed or mitigated by five fixers (brief: `FIX2-BRIEF.md`). None rejected; a few were partly right and fixed in part. |

- **Main fault classes:**
  - permissive graded tests: about 20 labs strengthened, and each was mutation-checked so that plausible wrong solutions now fail;
  - lab steps whose real behaviour differed from the docs-based expectation (FRR role reset, strongSwan `keyingtries`, FreeRADIUS 3.0 vs 3.2, kube-proxy nftables reject, SR Linux NETCONF);
  - one wrong quiz key (0057) and one impossible exercise (0052).
- **Facts held up:** dates, versions, RFCs, outage timelines, cloud quotas and CCNA v2.0 badges mostly matched primary sources.
- **After the fixes, all checks pass:**
  - 94/94 labs pass, and every starter fails;
  - the audit is clean (518 quiz questions; the correct option is never clearly the longest);
  - 0 broken links or anchors; navigation is in order;
  - every lab `.sh` passes `bash -n`, and every lab `.py`/`.yml` parses.
- **Still open:** the items marked "uncertain" in each fix report can only be settled by a real run. The lessons now give the expected alternative output for each.

## Spaced review + independent review of Part 1 (2026-12-22)

### Spaced review
- **Coverage:** 82 lessons now end with a *Spaced review* box. Each box asks one question from N−6, N−15 and N−35 steps back, 212 questions in total.
- **Exclusions:** review sessions (Steps 3, 12, 20, 35, 69, 85) and Step 94 have no box.
- **How the questions were checked:**
  - Each question was written from its source lesson's text.
  - A script confirmed that every key point is backed by a verbatim quote from that lesson.
  - Part 1 reviewers then checked the questions that land in Steps 7–41.
- **Format:** each box uses the existing `.recall` widget. The convention is in `NOTES.md` item 7.

### Independent review of Part 1
Six fresh reviewers read Steps 1–41 without the earlier audit files. Reports are `audit/review3-steps-*.md`, and the briefs are `REVIEW3-BRIEF.md` and `FIX3-BRIEF.md`.

| Range | P1 | P2 | P3 |
|---|---|---|---|
| 1–7 | 0 | 2 | 12 |
| 8–14 | 0 | 8 | 14 |
| 15–21 | 0 | 7 | 12 |
| 22–28 | 1 | 3 | 12 |
| 29–35 | 2 | 7 | 17 |
| 36–41 | 0 | 6 | 14 |
| **Total** | **3** | **33** | **81** |

**Outcome:** all 117 findings were fixed, partly fixed or mitigated. A few were partly fixed by design: fill-in variants where numeric answers need none, warm-up links, a different fix for Step 37's title, and a 45-day date the sources don't support. One sub-claim was rejected: Step 10 already teaches STUN and TURN.

**P1s:**
- Step 22's `dig` NXDOMAIN demo now returns NOERROR (example.com is on Cloudflare).
- Step 30's HMAC lab never checked the HMAC value.
- Step 32's SNI lab failed a correct ClientHello parser. It now uses a real captured ClientHello.

**Main fault class: permissive graded labs.** About 25 labs gained tests. Each was mutation-checked: plausible wrong solutions now fail, real solutions pass and starters fail.

**Other notable fixes:**
- MSS is now taught in Step 15.
- QUIC loss recovery is per connection.
- `setSoTimeout` is not a slowloris defence.
- The Ktor shutdown-hook race is handled in Step 37.
- The JDK `ConnectException: Operation timed out` case is in Step 39.
- RFC 9112's chunked/411 rule is in Step 41.
- Pinning advice is consistent across Steps 31 and 36.
- ARP timeouts are given per OS.
- The macOS `netstat` shorthand rule and the `lsof` sudo caveat are corrected.
- "Host is down" and "No route to host" are both accepted.
- CCNA v2.0 badges were added to Steps 2 and 4–7.

**Shared changes:** applied by the coordinator and logged in `audit/PENDING-SHARED-3.md`. The glossary now has 459 terms.

**Final checks:**
- `validate_labs`: 94/94.
- `check_starters`: clean.
- `audit_course`: clean; 518 questions, positions {0:130, 1:138, 2:136, 3:114}.
- `build_nav`: in order.
- Links and anchors: 0 broken.
- No quiz clusters.

**Still unverified:**
- Kotlin snippets, which are read carefully but not compiled (no `kotlinc`, by learner choice).
- A few platform-dependent outputs, which now carry "you may see X or Y" notes.
- Third-party endpoints used in Try-its (echo.websocket.org, university mirrors), which may change.
