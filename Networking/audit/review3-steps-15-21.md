# Review 3 — Part 1, Steps 15–21

Reviewer: independent (fresh read). Date: 2026-12-22.
Range: Step N = line N of `scripts/lesson-order.txt` with `#` lines ignored:
Step 15 `0015-tcp-connections` · 16 `0016-tcp-reliability` · 17 `0017-tcp-flow-and-congestion` · 18 `0018-tcp-dilemmas` · 19 `0019-tcp-sockets-in-code` · 20 `0020-review-transport` · 21 `0021-dns-architecture`.

## Summary

| Step | File | Verdict | P1 | P2 | P3 |
|---|---|---|---|---|---|
| 15 | 0015-tcp-connections.html | Ready (minor) | 0 | 0 (shares F6) | 2 (F8, F18) |
| 16 | 0016-tcp-reliability.html | Ready (minor) | 0 | 0 | 2 (F9, F18) |
| 17 | 0017-tcp-flow-and-congestion.html | Ready (minor) | 0 | 0 (shares F6) | 2 (F14, F17) |
| 18 | 0018-tcp-dilemmas.html | Needs fixes | 0 | 1 (F1) | 1 (F10) |
| 19 | 0019-tcp-sockets-in-code.html | Needs fixes | 0 | 1 (F4) | 3 (F12, F13, F17) |
| 20 | 0020-review-transport.html | Needs fixes | 0 | 4 (F2, F5, F6, F7) | 2 (F15, F16) |
| 21 | 0021-dns-architecture.html | Needs fixes | 0 | 1 (F3) | 2 (F11, F19) |

**Totals: P1 = 0, P2 = 7, P3 = 12** (19 findings; F6, F17 and F18 each span more than one lesson and are counted once).

Overall: the technical content is accurate and current. Every macOS sysctl value the lessons quote matched a live macOS 27.3 machine. All seven Java code examples compile and run on JDK 25 with the output the lessons describe. All seven labs pass `validate_labs.py`, and their starters fail as they should. The main weaknesses are:
- **Lab tests that let plausible wrong solutions pass** (Steps 18, 20, 21). Each was confirmed by running a mutant.
- **MSS is never taught**, but the Step 20 review asks you to derive it.
- **A few misleading hands-on or security details** in Steps 19 and 20.

## Findings

| ID | Sev | Step/file:line | Problem | Evidence (quote + source URL or check run) | Suggested fix |
|---|---|---|---|---|---|
| F1 | P2 | 18 / 0018-tcp-dilemmas.html:338–360 (tests), 299 (spec) | The Nagle lab never tests the core rule, "no unacknowledged data in flight → send now". A solution that ignores `hasUnackedData` passes 3/3, so a learner can "pass" while missing the half of Nagle's rule that decides when small writes go out. | Mutant `return tcpNoDelay \|\| bytesToSend >= mss;` run against the lesson's harness (two-file mode, as in `LabRunner.java:155-163`): `SUMMARY:3/3 \| exit 0`. | Add a test: `shouldSendNow(100, false, 1460, false)` must be `true`. Optionally add `shouldSendNow(1459, true, 1460, false)` → `false` (boundary). |
| F2 | P2 | 20 / 0020-review-transport.html:205–243 | The triage lab tests only REFUSED, TIMEOUT and EXHAUSTION. `CONNECTION_RESET` and `HEALTHY` are never tested, and neither is "check exhaustion first". A solution that reports **every** RST as `CONNECTION_REFUSED` passes. That is exactly the refused-vs-reset confusion that the lesson's FailureLab example (lines 62, 90–98) exists to clear up. | Mutant: `if (rstReceived) return "CONNECTION_REFUSED"; if (timeoutExpired) return "CONNECTION_TIMEOUT"; if (timeWaitCount > 0) return "PORT_EXHAUSTION"; return "HEALTHY";` → `SUMMARY:3/3 \| exit 0`. | Add tests: `diagnose(false, true, false, 50)` → `CONNECTION_RESET`; `diagnose(false, false, false, 50)` → `HEALTHY`; `diagnose(true, true, false, 30000)` → `PORT_EXHAUSTION` (priority); `diagnose(true, false, false, 100)` → `HEALTHY` (threshold). |
| F3 | P2 | 21 / 0021-dns-architecture.html:295–325 | The DNS header lab can't tell the QR bit from the RA bit: in both test headers RA=1 exactly when QR=1 (flags `0x0100` vs `0x8180`). It also tests QDCOUNT only with the value 1, so reading only the low byte passes. Two classic bit-twiddling mistakes therefore pass. | Mutant: `isResponse: (p[3] & 0x80) != 0` (RA bit) and `getQuestionCount: return p[5];` → `SUMMARY:3/3 \| exit 0`. | Add a response with RA=0 (flags `0x8400`, an authoritative answer) and a query with RA set (`0x0180`). Add a QDCOUNT test with a value ≥ 256, e.g. bytes `0x01, 0x02` → 258. |
| F4 | P2 | 19 / 0019-tcp-sockets-in-code.html:127 | The text implies that `setSoTimeout` defends against slowloris: "A *slowloris* attacker … sends a byte every few seconds … `setSoTimeout` makes a blocked `read()` throw … after the given time, so silent clients are dropped." But the timeout applies to **each** `read()`. A client that sends a byte every few seconds never trips a 30 s timeout, so slowloris gets straight past it. A learner will take away a false security fix. | Java SE 25 `Socket.setSoTimeout`: "a read() call on the InputStream associated with this Socket will block for only this amount of time" (https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/net/Socket.html#setSoTimeout(int)). In the EchoServer test, `readLine()` blocked across separate reads, and only a fully silent client was dropped after 30 s. | Say plainly that `setSoTimeout` drops *silent* clients but not slow-trickle ones. Slowloris needs a total per-request/header deadline (a timestamp checked in the loop) plus connection caps; nginx's `client_header_timeout` is an example. |
| F5 | P2 | 20 / 0020-review-transport.html:356–358 | The NAT comparison step uses `curl -s https://icanhazip.com` without `-4`. On a dual-stack home network (common in 2026), curl connects over IPv6 and icanhazip prints the Mac's **IPv6** global address, which has not been through NAT. The learner then compares a private IPv4 address with an unrelated IPv6 address, which undercuts the step's point ("your router's PAT rewrote it"). The capture in step 1 used `curl -4`. | icanhazip serves AAAA as well as A records. The bare name returns IPv6 on IPv6-capable systems, and `ipv4.icanhazip.com` / `curl -4` force IPv4 (https://www.lifehacker.jp/article/110404icanhazipcom/, https://pimylifeup.com/curl-public-ip-address-linux/). AAAA could not be confirmed locally: this test network filters AAAA answers. | Use `curl -4 -s https://icanhazip.com` (or `https://ipv4.icanhazip.com`). Optionally add one line: "without `-4` you may see your IPv6 address, which is not NATed (Step 11)". |
| F6 | P2 | 15:51; 16:414; 17:109–112, 251; 18:43; 20:52–57, 327–334; reference/glossary.html:360 | **MSS is used from Step 15 on but never taught.** Step 15 only names it in the options row of the header table. Steps 17–18 rely on it ("increases by 1 MSS", "MSS ≈ 1,460"). The Step 20 review then asks you to recall the MSS on a 1,500-byte link, derive it (1,500 − 20 − 20), and give the PPPoE (1,452) and IPv6 (1,440) values as if they had been taught. The glossary's MSS entry links to Step 15, which has no definition. | `grep -i 'maximum segment size'` over all lessons finds it only in 0016's quiz data-why, 0018 and 0020. `grep '\bMSS\b'` over Steps 1–14 finds nothing. Step 15 has one MSS mention (the table row). | Add a short MSS paragraph to Step 15 after the header table: MSS = largest TCP payload, announced in the SYN, = MTU − IP header − TCP header (1,460 on IPv4/1,500; 1,440 on IPv6), linked back to Step 5's MTU. Optionally point to it from Step 17's slow-start bullet. |
| F7 | P2 | 20 / 0020-review-transport.html:15, 384 | The section is mislabelled. The subtitle says "Pull **Part 2** out of memory", and the source box says "Read before proceeding to **Part 3**". In this course Part 1 = Steps 1–41 and Part 2 = Steps 42–94; Steps 13–20 are "Module 2". A learner will look for a "Part 3" that doesn't exist. | `CURRICULUM.md:3` "Part 1 (Steps 1–41) … Part 2 (Steps 42–94)"; `CURRICULUM.md:43` "### Module 2 · Transport & Sockets (Steps 13–20)". | Change to "Pull Module 2 (Steps 13–19) out of memory" and "Read before Step 21 (DNS)". |
| F8 | P3 | 15 / 0015-tcp-connections.html:474 | The section numbers in the primary-source citation are off by one: "§3.4 ('Establishing a Connection') and §3.5 ('Closing a Connection')". | RFC 9293 table of contents: 3.4 Sequence Numbers, **3.5 Establishing a Connection**, **3.6 Closing a Connection** (https://www.rfc-editor.org/rfc/rfc9293.html). | Change to §3.5 and §3.6. Optionally add §3.4.2 (where MSL = 2 minutes is defined). |
| F9 | P3 | 16 / 0016-tcp-reliability.html:131 | "Wireshark highlights duplicate ACKs in black and retransmissions in red." Both match the same default "Bad TCP" colouring rule, so they get the **same** colour: dark text on a light-red background. | Default colorfilters: `@Bad TCP@tcp.analysis.flags && !tcp.analysis.window_update && !tcp.analysis.keep_alive && !tcp.analysis.keep_alive_ack@[4626,10023,11822][63479,34695,34695]` (fg near-black, bg light red) (https://gist.github.com/netravnen/e7309c5ed23eff8943b76298e3ae0016; https://wiki.wireshark.org/ColoringRules). | "Wireshark's default 'Bad TCP' rule shades both (dark text on red); the Info column says which is which: `[TCP Dup ACK …]` or `[TCP Retransmission]`." |
| F10 | P3 | 18 / 0018-tcp-dilemmas.html:58 | "A few years later, RFC 1122 **introduced** … Delayed ACKs". Delayed ACK predates Nagle (RFC 813, 1982); RFC 1122 (1989) standardised it. The sidenote also gives §4.2.3.2 the title "Delayed Acknowledgments", but its real title is "When to Send an ACK Segment". | RFC 1122 table of contents: "4.2.3.2 When to Send an ACK Segment … 96" (https://www.rfc-editor.org/rfc/rfc1122.html). RFC 813 "Window and Acknowledgement Strategy in TCP" (1982) discusses delaying ACKs. | "RFC 1122 (1989) standardised Delayed ACKs"; sidenote: "§4.2.3.2: When to Send an ACK Segment". |
| F11 | P3 | 21 / 0021-dns-architecture.html:38 | The sidenote gives RFC 1034's title to both RFCs: "RFC 1034 & RFC 1035: Domain Names - Concepts and Facilities". | RFC 1035 is "Domain Names - Implementation and Specification" (https://www.rfc-editor.org/rfc/rfc1035.html). | Give each its own title. |
| F12 | P3 | 19 / 0019-tcp-sockets-in-code.html:120 | "A classic platform thread is an OS thread with about 1 MB of reserved stack". On the learner's Mac (Apple Silicon, JDK 25) the default is 2 MB; 1 MB is the Linux x64 default. | `java -XX:+PrintFlagsFinal -version` (JDK 25.0.4.1, macOS 27.3 arm64): `intx ThreadStackSize = 2048 {pd product} {default}`. | "about 1–2 MB of reserved stack (2 MB by default on Apple Silicon)". |
| F13 | P3 | 19 / 0019-tcp-sockets-in-code.html:125 | "Pinning remains **only** when native code (JNI or FFM frames) is on the stack." This overstates it. JEP 491 lists more remaining cases: blocking in a class initializer (a native frame, so arguably covered) and **waiting for another thread to initialise a class**, which the JEP describes as a block in the JVM. | JEP 491 text: "When blocking inside a class initializer … When waiting for a class to be initialized by another thread (JVMS §5.5). This is a special case where the virtual thread blocks in the JVM, thus pinning the carrier." (https://openjdk.org/jeps/491) | "Pinning remains in rare cases: native frames (JNI/FFM) on the stack and class initialisation." |
| F14 | P3 | 17 / 0017-tcp-flow-and-congestion.html:394 | The quiz data-why says ICMP Source Quench is "generated by routers, not TCP receivers". RFC 792 allowed destination hosts to send it too. It is deprecated for everyone (RFC 6633). | RFC 792: "A destination host may also send a source quench message if datagrams arrive too fast to be processed." (https://www.rfc-editor.org/rfc/rfc792.html); RFC 6633 (https://www.rfc-editor.org/rfc/rfc6633.html). | "ICMP Source Quench is deprecated (RFC 6633); flow control is done with TCP's own window, not ICMP." |
| F15 | P3 | 20 / 0020-review-transport.html:171–172 (starter), 246, 252 | The lab's exhaustion rule ("more than 28,000 TIME_WAIT sockets: about all of Linux's 32768–60999 ephemeral range") has two problems. It uses Linux numbers while the same lesson has the learner check the macOS range (49152–65535 = 16,384 ports, line 361). And it says nothing about the fact that a local port is only "used up" per destination IP:port, so 28,000 TIME_WAITs spread over many servers exhaust nothing. | Live: `sysctl net.inet.ip.portrange.first/last` → 49152 / 65535. 4-tuple uniqueness: RFC 9293 §3.4.2 (connection identified by the socket pair). | Add to the comment: "toward a single destination IP:port; macOS has only 16,384 ephemeral ports". No test change needed. |
| F16 | P3 | 20 / 0020-review-transport.html:359–361 | "Count the TIME_WAIT sockets your curl left behind" comes after inspecting Wireshark (step 2) and running a second curl (step 3). macOS keeps TIME_WAIT for only 30 s, so the step-1 socket is usually gone, and the count mostly reflects step 3's HTTPS curl. | Live: `sysctl net.inet.tcp.msl` → 15000 (TIME_WAIT 30 s, as Step 15 says). Running `curl -4 -s -o /dev/null http://example.com` and then netstat immediately showed one `.80 TIME_WAIT` line, so curl was the active closer. | Move the count right after step 1 ("within 30 s"), or say that step 3's curl will be the one you see. |
| F17 | P3 | 17:16, 19:16 | The time estimates are "~90–120 min", but the course convention for Part 1 is 60–90 min, and the brief asks whether 60–90 is realistic. Both lessons fit 60–90 if the Kotlin tab is skipped. | `NOTES.md` "Lessons honestly state 60–90 min (Part 1)"; `CURRICULUM.md:8` "Part 1 steps take 60–90 min". | Either change to "~75–90 min" or note in CURRICULUM that Steps 17 and 19 run long. |
| F18 | P3 | 15 / 0015:345–389; 16 / 0016:304–355 | Minor lab-test gaps. Step 15: the "INVALID" branch in the spec is never tested; a solution that never returns INVALID (or keys only on the event) passes 3/3. Step 16: draining with `if` instead of `while` passes, because only one segment is ever buffered. | Mutant m15 (keys on event only, default returns "ESTABLISHED") → `3/3`. Mutant m16 (`if (buffered.containsKey…)`) → `4/4`. | Step 15: add `nextState("CLOSED", "RCV_FIN")` → "INVALID". Step 16: buffer two out-of-order segments (e.g. 2000 and 2500) before filling the gap, and expect the ACK to jump to 3000. |
| F19 | P3 | 21 / 0021-dns-architecture.html:246 | The practice description promises "Transaction ID, QR bit …, **Opcode**, and Question/**Answer counts**", but the task only asks for `isResponse` and `getQuestionCount`. | Lines 248–260 (starter): two methods only. | Trim the description to what's asked, or add `getOpcode`/`getAnswerCount` with tests (see F3). |

## Uncertain items

- **`dig +trace` block structure (21:107–117) could not be confirmed live.** On this test network DNS is intercepted: `dig com. NS @198.41.0.4 +norec` returned `status: REFUSED`, and `dig +trace` stopped after block 1 with 28 bytes. That is exactly the case the lesson's sidenote (line 117) warns about, so the warning works.
  - The lesson's description matches known `dig +trace` output: root NS list, then a `com.` referral from the gTLD servers, then the example.com NS, then the A record.
  - `dig +short NS example.com` returned `elliott.ns.cloudflare.com` / `hera.ns.cloudflare.com`, which matches line 114.
  - The example line "Received 525 bytes from 198.41.0.4" is illustrative. With DNSSEC records (which `+trace` requests), a real root referral is usually about 1,100+ bytes. Not worth changing.
- **RACK-TLP on Windows (16:99).** Microsoft says RACK and TLP are on by default, but only for connections with RTT > 10 ms (IETF 96/98 slides, https://datatracker.ietf.org/meeting/98/materials/slides-98-tcpm-tcp-improvements-in-windows-01.pdf). The lesson's "Linux, Windows and macOS now default to RACK-TLP" is fine for a learner; the caveat is optional.
- **Apple L4S default (17:131).** I found no Apple source for the 2026 default. The lesson hedges ("it may still be off on your Mac"), and the live Mac shows `net.inet.tcp.l4s: 0`. Acceptable as written.
- **0015:172 Wireshark menu path.** "Right-click the Sequence Number field and uncheck 'Relative Sequence Numbers'". In current Wireshark this toggle sits under right-click → Protocol Preferences, and a `Sequence Number (raw)` field is shown directly. Not verified against the current release (Wireshark is not installed on this Mac).

## What I checked and found correct

- **Step 15:**
  - Header: 20–60 bytes, field layout per RFC 9293 §3.1.
  - Flags, including the PSH behaviour.
  - Handshake seq/ack arithmetic; SYN cookies; Linux `tcp_syncookies`.
  - Teardown state table; CLOSE_WAIT leak.
  - MSL = 2 min (RFC 9293 §3.4.2); Linux 60 s; macOS `net.inet.tcp.msl` = 15000 (live).
  - curl is the active closer for `example.com` (TIME_WAIT on :80, live); example.com still serves plain HTTP 200.
  - `CloseStates.java` was driven with netstat at each pause and showed exactly ESTABLISHED → FIN_WAIT_2/CLOSE_WAIT → TIME_WAIT. Kotlin read through.
  - Quiz answers and data-why; fill-ins; the Step 9 traceroute spaced item matches 0009:116.
- **Step 16:**
  - Byte-counting seq/ack; dup-ACK figure; RFC 2018 "one hole per RTT".
  - RFC 6298: 1 s floor and initial RTO; Linux 200 ms minimum.
  - RACK reordering window RTT/4 and TLP ≈ 2·SRTT (RFC 8985); `net.inet.tcp.rack` = 1 and `net.inet.tcp.sack` = 1 (live).
  - `LossDetection.java` output matches the narrative.
  - Lab spec and tests agree; quiz is sound.
  - The NAT and bufferbloat spaced items match Steps 10 and 1 (0001:367–375).
- **Step 17:**
  - rwnd/cwnd; Window Scale up to 2¹⁴ ≈ 1 GiB (RFC 7323); BDP arithmetic (10 MB; 6.5 Mbps cap).
  - IW10; RFC 5681 timeout behaviour; CUBIC β = 0.7 (RFC 9438).
  - `use_newreno: 0`, `cubic_sockets`, `ecn: 1`, `l4s: 0` (live).
  - BBR: Queue 2016 article. BBRv3 is still not in mainline. draft-ietf-ccwg-bbr is at -07 (2 Nov 2026), I-D only, not an RFC (datatracker).
  - ECN/L4S RFC numbers.
  - `BdpCalculator.java` output (SO_RCVBUF 131072); lab; quiz; IPv6 and L4/L7 spaced items.
- **Step 18:**
  - 97.5% tinygram overhead; RFC 896 (Nagle, 1984).
  - RFC 9293 §3.8.6.3 title and rules ("MUST be less than 0.5 seconds", "at least every second full-sized segment").
  - Linux 40–200 ms delayed ACK and Windows 200 ms; nginx/Netty/gRPC TCP_NODELAY.
  - `keepidle` 7200000 (live); OkHttp 5-min pool; `ExtendedSocketOptions.TCP_KEEPIDLE` (JDK 11+).
  - `NagleDemo.java` run twice: 0.10 / 0.04 / 0.02 ms, consistent with the lesson's "0.11 / 0.03 / 0.03 on macOS 27". HoL explanation; quiz.
  - Spaced items match Steps 12 and 3.
- **Step 19:**
  - BSD socket call table.
  - close-with-unread-data sends RST: confirmed on macOS (the peer's read threw "Connection reset").
  - gRPC 5-byte prefix; JEP 444 (Java 21) and JEP 491 (Java 24); kqueue/epoll.
  - `EchoServer.java`: echo, `quit`, and the 30 s timeout. Under a pty, `nc` exits 30.3 s after connecting, as the lesson says.
  - `StreamDemo.java`: 11 bytes in 1 read; 3 reads for 3000 bytes.
  - Lab: 6 tests. The `split()` and `read()`-instead-of-`readFully` mutants fail, as they should. Quiz; Step 13 and Step 4 spaced items.
- **Step 20:**
  - TCP/UDP comparison; MSS values 1,460 / 1,452 / 1,440 (correct, but see F6); IPv6 no-fragmentation and mandatory UDP checksum.
  - `FailureLab.java` prints exactly: `ConnectException: Connection refused`, `SocketTimeoutException: Connect timed out`, `SocketException: Connection reset`.
  - Ephemeral range 49152–65535 (live).
  - All 8 quiz items (answers and data-why); interview keypoints including the idempotency key.
- **Step 21:**
  - HOSTS.TXT/SRI; RFC 882/883 → 1034/1035; 13 identities and 12 operators; ≈2,000 instances (root-servers.org shows 2,060 today).
  - Verisign `.com`; QNAME minimisation (RFC 9156); RFC 9499 (2024).
  - `dscacheutil -q host -a name` syntax; example.com NS at Cloudflare (live).
  - `DnsQuery.java` sends a 29-byte query and gets a 61-byte reply with header `4e 45 81 80 00 01 00 02 00 00 00 00`. Kotlin `byteArrayOf` literals and `split(".")` are correct.
  - Quiz; Step 15 handshake and Step 6 /22 spaced items (10.8.36.0 / 10.8.39.255 / 1,022).
- **Consistency:**
  - `reference/transport-and-sockets.html` (TIME_WAIT, delayed ACK, keepalive, SO_LINGER) and the glossary entries for TIME_WAIT, Nagle, delayed ACK, BBR, CUBIC and ISN agree with the lessons.
  - No CCNA § badges in this range.
  - `audit_course.py`, `validate_labs.py` (all 7 pass) and `check_starters.py` (no non-ok lines) are clean.
