# Review capstones-0066-0074 (2026-12-19)

## Review: lessons 0073, 0074, 0066, 0067, 0068, 0069, 0070, 0071, 0072

I made no edits. I left out the course-wide issues you already have: scrambled data-why (which also hits 0068 Q2, 0070 Q1 and 0071 Q2), breadcrumbs, println stubs and OCSP. I ran the macOS checks on this machine (curl 8.14.1/LibreSSL, BSD nc, ping). I checked version-sensitive claims against primary sources.

### 0073 Mobile & edge networking
- **[outdated] high** — The lesson says nothing about OkHttp and HTTP/3, and it lists "Protocol.HTTP_2" with no note. OkHttp 5.5.1 (2026-10-22) has **no HTTP/3/QUIC**. The QUIC-migration section implies an Android app gets QUIC migration for free, but it only does with Cronet or HttpEngine (API 34+). OkHttp 5 also turns on Happy Eyeballs ("fast fallback") by default (since 5.0.0-alpha.11), and 5.5.0 added opt-in ECH on Android 17. Evidence: raw.githubusercontent.com/square/okhttp/master/CHANGELOG.md. **Fix:** add a short "which Android stack does what" table covering OkHttp 5, Cronet/HttpEngine and Ktor, plus "OkHttp already races v6/v4 for you".
- **[outdated] high** — §4 pinning. Android's own guidance says "Certificate pinning… is **not recommended** for Android apps" (developer.android.com/privacy-and-security/security-ssl). Certificate Transparency can be opted into on Android 16 and is **on by default from Android 17 (API 37)**; ECH is also on by default on API 37 (developer.android.com/privacy-and-security/security-config). Let's Encrypt moves to a 64-day default on 2027-02-10 and 45 days in 2028 (letsencrypt.org/2025/12/02/from-90-to-45). **Fix:** lead with "don't pin; rely on the CT enforcement that's now default". Change "pin intermediates" to "pin a key you control plus backups", since CAs rotate intermediates. Update the "60–90 days" figure.
- **[factual] high** — "rogue device CAs or corporate MITM proxies" is given as the reason to pin. Apps targeting API 24+ already ignore CAs the user installed. Fix: say so.
- **[factual] high** — Warm-up says "a 64-bit Connection ID". QUIC v1 CIDs are variable length, 0–20 bytes (RFC 9000 §5.1), and §3 of the same lesson says "variable-length". Fix: use the §3 wording.
- **[factual] medium** — "minimum 10 ms" for the attempt delay. RFC 8305 §5 *recommends* a 100 ms minimum; 10 ms is the hard floor. Happy Eyeballs v3 (draft-ietf-happy-happyeyeballs-v3-04, July 2026, not yet an RFC) adds SVCB/HTTPS records and QUIC racing. Fix: mention v3 as "coming".
- **[quiz] medium** — Q2 says hardcoded IPv4 literals "cause subtle failures" on IPv6-only cellular. On Android, CLAT/464XLAT handles literals, and the lesson's own T-Mobile example is 464XLAT. Fix: reword to "relies on CLAT; breaks where CLAT is absent, and loses DNS64/Happy Eyeballs".
- **[bug] high** — The Kotlin NetworkCallback requests `NET_CAPABILITY_VALIDATED`, so the callback never sees a captive-portal network and `captive` is always false. Fix: drop VALIDATED from the request.
- **[bug] high** — Double-escaped entities in the h1 and code: `&amp;amp;` renders as the literal "&amp;" (5 occurrences here, 3 in 0074).
- **[bug] medium** — The fill-in compares answers exactly and case-sensitively (fill-in.js line 46). Fix: add `connection id|CID|Connection IDs`.
- **[bug] high** — Step 3 `curl --http3-only`: macOS system curl prints "the installed libcurl version does not support this". Fix: `brew install curl`, or drop the step.

### 0074 Reverse proxies & draining
- **[factual] high** — "RFC 9112 §6.3 requires 400 Bad Request" for CL+TE is wrong. §6.1 says a server **MAY** reject or process by TE, and **MUST close the connection** either way. 400 is mandatory only for an invalid or differing Content-Length, and for TE where chunked isn't final (rfc-editor.org/rfc/rfc9112 §6.3 items 4–5). Fix: correct the wording.
- **[bug] high** — Says "Follow this 4-step drain state machine" but the list has 3 items; the recall also asks for "4 steps". Fix: add "4. close listener / exit before SIGKILL".
- **[factual] medium-high** — Q3's answer and §4 say LBs stop routing "once probes fail". In Kubernetes, a Terminating pod is removed from EndpointSlices regardless of readiness, and the race is propagation delay. The real fix is a preStop sleep plus terminationGracePeriodSeconds > preStop + drain. A failing /healthz matters for external health-checking LBs, whose checks often take tens of seconds, so 2 s is too short. Fix: reword Q3 and §4.
- **[gap] high** — The most common real 502 is missing: backend keep-alive idle timeout shorter than the LB's (e.g. ALB 60 s). Also missing: nginx `real_ip`/`set_real_ip_from`.
- **[bug] medium** — The starter comment contains stream-of-thought ("…appended [cdn1, alb2]? Wait: normally…"), and its own example gives cdn1, not realClient, under the lab's rule. When `idx<0` the solution returns the spoofable leftmost IP. Fix: clean up the comment and return socketIp.
- **[quiz] medium** — Q1 says "By default proxy_set_header… appends". nginx adds nothing by default; only the common `$proxy_add_x_forwarded_for` config appends.
- **[gap] medium** — The lab has 3 framing tests. It doesn't cover invalid CL ("abc", "-1"), "5, 5" in one field, or TE without chunked last.
- **[nit] medium** — "must strip… Proxy-Authenticate": RFC 9110 §7.6.1 says SHOULD, and Proxy-Authenticate isn't in its list. The Ktor hook sets `draining` then stops at once, so the 503 is never seen.

### 0066 The URL question
- **[factual] high** — "a hardware Layer 4 NLB (Maglev)". Maglev is software on commodity servers (NSDI 2016). Also, TCP and TLS end at Google's edge front end, yet Stage 6 routes packets *after* TLS. Fix: reorder Stage 6 to before the handshakes, and label the K8s/VXLAN path "typical cloud app", not Google.
- **[factual] high** — "verifies its syncookies, and replies". Syncookies are encoded in the SYN-ACK and checked on the ACK, and only under SYN-queue pressure.
- **[outdated] medium-high** — The 2027 browser flow is missing. Browsers query HTTPS/SVCB records alongside A/AAAA (h3 ALPN, ECH config), apply Happy Eyeballs (taught in 0073), often use HTTP/3, and Chrome's key share is X25519MLKEM768 by default, not plain "Curve25519". Fix: add one paragraph.
- **[pedagogy] medium** — The URL typed is already `https://`, so the HSTS step does nothing; use `google.com` instead. Fill-in Q1 ("HTTPS before sending any DNS query") is muddled. "BGP shortest AS-PATH… nearest PoP" ignores local-pref; www.google.com is steered mostly by DNS.
- **[remove] medium** — The state-machine lab has 3 tests and no networking content. Replace it with a cold-vs-warm latency calculator: DNS + TCP + TLS RTTs vs HTTP/3 1-RTT vs resumption.

### 0067 Diagnostic playbook
- **[bug] high** — `nc -zv -w 2 192.0.2.1 443` promises "the 2-second hang", but on macOS it hung **75 s**, because BSD nc's `-w` doesn't bound connect. `-G 2` took 2.0 s. The nc success line is in Linux format; macOS prints `Connection to host port 443 [tcp/https] succeeded!`. Fix: use `-G 2`.
- **[factual] high** — "502: reverse proxy reached the backend". nginx and ALB also return 502 for upstream connection refused or reset. The fill-in dichotomy ("failed to reach vs crashed") is false. Fix: reword.
- **[factual] medium** — ECONNREFUSED means "network path is 100% fine". A firewall REJECT or a K8s Service with no endpoints also sends RST.
- **[pedagogy] medium** — "* * *" or a latency jump at a middle traceroute hop is usually ICMP rate-limiting, not loss. As written the lesson teaches a classic misread.
- **[gap] high** — For a JVM learner, add Java exception names (ConnectException, SocketTimeoutException, NoRouteToHostException, UnknownHostException, SSLHandshakeException). Add tcpdump, `curl -w` timings, `dig @resolver`, `route -n get`, `scutil --dns`, and a `ping -D -s` MTU check to set up 0071. Note macOS 15+ Local Network privacy, which yields "No route to host". `mtr` isn't installed here; give `brew install mtr`.
- **[nit]** — DNS is labelled "L3_DNS_FAILURE" in code but "L5" in the diagram. The lab is transcription: its comments give the exact solution.

### 0068 Capstone part 1
- **[bug] high** — Meta says "Java 26". The course standard is Java 25 LTS; note that the default `java` on this machine is 26.0.2.1. Content-Length 33 recomputed: correct.
- **[pedagogy] high** — The complete server is handed over verbatim, and the only assessed lab is a string parser with 3 tests. Fix: give a skeleton plus an acceptance script (curl/nc checks), and ask for a 400 on a missing Host header.
- **[nit]** — `toLowerCase()` without `Locale.ROOT`. The next-lesson nav title is stale ("Concurrency, Virtual Threads & Static Files").

### 0069 Capstone part 2
- **[bug] high, reproduced** — The path-traversal guard returns **403 for every file**. `Path.of("./public").toAbsolutePath()` keeps the "." element, so `startsWith` is false even for `/index.html`; I ran it on JDK 25. Fix: `PUBLIC_DIR = Path.of("public").toAbsolutePath().normalize()`, or `toRealPath()` for symlinks.
- **[gap] high** — This is the core promise of MISSION.md and it isn't delivered. There is no `/api/*` proxy code, no `/healthz` route, no `inFlight` increment/decrement, and handlers never read `draining` to send `Connection: close`. So the hook exits immediately and the JVM halts mid-response. Virtual threads are daemon threads, so only the hook's wait protects in-flight work. The hook also closes the listener with no propagation delay, which contradicts 0074. The lab is a 3-test response builder identical to the code tab shown just above it. Fix: complete the reference server and add a harness that tests drain behaviour and the XFF/hop-by-hop proxy rewrite.
- **[gap] medium** — SIGTERM signal limits are untaught. Shutdown hooks run on SIGTERM, SIGINT and SIGHUP but not SIGKILL; the kubelet sends SIGKILL after the 30 s default grace period. Docker shell-form ENTRYPOINT means java doesn't receive signals.
- **[factual] medium-high** — "memory exhausts around 2,000 to 5,000 connections (C10K)". The 1 MB stack is reserved, not committed, and C10K means 10,000. On Java 25, JEP 491 (JDK 24) removed `synchronized` pinning; mention it.
- **[nit]** — `setReuseAddress(true)` is called after bind, so it has no effect. Version text mixes "Java 21+" and "Java 26".

### 0070 Meta 2021 autopsy
- **[factual] high** — "An audit tool had a software bug… it severed all backbone links." Per Meta, the *command* took the links down and a bug in the audit tool "prevented it from properly stopping the command" (engineering.fb.com/2021/10/05/networking-traffic/outage-details/).
- **[factual] high** — Badge readers failing, locks "cut", LDAP/Kerberos, serial cables and "regional BGP route prepending" are not in Meta's post. Meta says "activate the secure access protocols", plus "tens of megawatts" power dips and "storm" drills. Quiz Q2's answer rests on the badge claim. Fix: quote Meta and mark press reports as unverified.
- **[remove] high** — The lab is two booleans, and its state names are arbitrary ("COMPLETE_BLACKOUT" when BGP is up). Replace it with the actual lesson: a PoP health-check withdraw rule with a global circuit breaker (if more than X% of PoPs would withdraw, freeze and page).

### 0071 MTU black holes
- **Verified correct on macOS:** `ping -D -s 1473` prints `sendto: Message too long`, and 1472 succeeds.
- **[gap] high** — RFC 8201 (IPv6 PMTUD) and RFC 8899 (DPLPMTUD) are missing. MSS clamping does nothing for UDP, so QUIC/HTTP3, WireGuard payloads and DNS are not fixed by it; QUIC uses DPLPMTUD with a 1200-byte minimum. The IPv6 MSS is MTU − 60, and the lab only handles − 40.
- **[factual] medium** — "PPPoE… AWS VPC Geneve" are listed as shrinking MTU to 1420/1360. PPPoE is 1492, and AWS hides its encapsulation (VPC MTU 9001). The lesson says "1,500-byte frames" where it means packets, against the NOTES.md layer convention.
- **[gap] low** — macOS has `net.inet.tcp.pmtud_blackhole_detection=1` by default (checked here); worth noting next to the Linux `tcp_mtu_probing` sysctl. The lab is trivial.

### 0072 Final challenge
- **[quiz] high** — Q4 asks about "route leaks" but the answer is RPKI ROV, which stops origin hijacks. Leaks are handled by ASPA and RFC 9234 OTC/roles.
- **[quiz] high** — Q7: in IPVS mode the ClusterIP is bound to kube-ipvs0 and *does* answer ping, yet the answer cites IPVS. IPVS is deprecated in Kubernetes v1.35, and nftables mode is the current one.
- **[quiz] medium** — Q3 calls Weight first "in Cisco/standard BGP". RFC 4271 and Junos have no Weight. Fix: say "on Cisco IOS", or make the answer Local Preference. The correct option is also the longest in Q4, Q7, Q8 (180 vs 95 characters) and Q10.
- **[quiz] medium** — Q13: Android 7+ apps don't trust any CA added by the user or MDM, so TLS inspection breaks most apps, not only pinned ones.
- **[pedagogy] high** — The "final exam" is 13 multiple-choice questions plus a Part-1-level frame parser. The parser hardcodes offset 54, which is wrong whenever TCP options exist, i.e. almost always. Part 1 dev topics, IPv6, DNS, wireless, QoS, IPsec/WireGuard and 802.1X are barely covered. Fix: parse IHL and data offset, handle 802.1Q and IPv6, and add 3–4 scenario troubleshooting items (pcap/log excerpts).

### Placement
0066 → 0067 → 0068/0069 as the Part 1 close is sensible, and so is 0072 last. 0069 at 40 min is too long given the missing work; split it into "concurrency + static files" and "proxy + drain".

## Top 5 fixes
1. **0069:** fix the always-403 path check, and actually implement and test `/api/*` proxying, `/healthz`, the in-flight counter and drain. The capstone's promise is currently unmet.
2. **0073:** rewrite pinning for 2027 (Android's own "not recommended", CT default on API 37, shorter certificate lifetimes). Add OkHttp 5 facts: no HTTP/3, Happy Eyeballs on by default, use Cronet/HttpEngine for QUIC.
3. **0074:** correct the RFC 9112 "requires 400" claim, the missing 4th drain step, and the Kubernetes endpoint-removal mechanism. Add the idle-timeout-mismatch 502.
4. **0070:** align with Meta's post (audit-tool role; no badge or lock-cutting claim) and replace the boolean lab.
5. **0067/0072:** fix `nc -w` to `-G` on macOS and the 502 definition. Fix exam Q4 (leaks vs hijacks), Q7 (IPVS) and Q13, and make the final lab parse real headers.
