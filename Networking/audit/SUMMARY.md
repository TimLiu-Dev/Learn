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
