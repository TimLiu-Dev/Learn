# Review 3 — Steps 8–14 (independent)

Reviewer range: Steps 8–14 = lines 8–14 of `scripts/lesson-order.txt`:
`0008-dhcp`, `0009-routing`, `0010-nat`, `0011-ipv6`, `0012-review-link-and-internet`, `0013-ports-and-sockets`, `0014-udp`.
Date: 2026-12-22. macOS 27.3 (Apple Silicon), JDK 25 (`/opt/homebrew/opt/openjdk@25/bin/java`).

## Summary

| Step | File | Verdict | P1 | P2 | P3 |
|---|---|---|---|---|---|
| 8 | 0008-dhcp.html | Needs fixes (lab only) | 0 | 1 | 0 |
| 9 | 0009-routing.html | Needs fixes | 0 | 2 | 1 |
| 10 | 0010-nat.html | Ready | 0 | 0 | 1 |
| 11 | 0011-ipv6.html | Ready | 0 | 0 | 3 |
| 12 | 0012-review-link-and-internet.html | Ready | 0 | 0 | 1 |
| 13 | 0013-ports-and-sockets.html | Needs fixes | 0 | 4 | 3 |
| 14 | 0014-udp.html | Needs fixes | 0 | 1 | 5 |
| **Total** | | | **0** | **8** | **14** |

Overall, Steps 8–12 are accurate and carefully sourced. Every RFC quote I checked matches its text, and every Java example runs on JDK 25 with the output the lesson shows. The weak spots:
- **The graded labs.** Each has only 3 tests, and in Steps 8, 9 and 13 a plausible *wrong* solution passes all of them. In Step 13 a solution that follows the stated spec literally *fails*.
- **Steps 13–14.** These two are written in a different, looser style from Steps 8–12, with more overstatement and less precision. They also contain the two hands-on steps that would mislead a learner on current macOS.

All three check scripts pass: `validate_labs.py` (94/94; Steps 8–14 pass 3/3 each), `check_starters.py` (empty output) and `audit_course.py` (no warnings).

## Findings

| ID | Sev | Step/file:line | Problem | Evidence | Suggested fix |
|---|---|---|---|---|---|
| R3-08-01 | P2 | Step 8 `0008-dhcp.html:270-300` (lab tests) | A wrong solution passes. The only test packet puts option 53 first at offset 240, so code that never walks the TLV options passes all 3 tests: `return hasMagicCookie(p) ? p[242] : -1`. The lab's whole point (hints: Pad, End, length bytes) goes untested. Also untested: a packet shorter than 240 bytes, and a packet with no option 53. | Ran the harness on that wrong solution in a scratch copy: `SUMMARY:3/3`. | Add tests: (a) option 53 placed after other options, e.g. `1 4 ff ff ff 00`, then `0` (pad), then `53 1 2` → expect 2; (b) no option 53 before `255` → −1; (c) `new byte[100]` → `hasMagicCookie` false, with no exception. |
| R3-09-01 | P2 | Step 9 `0009-routing.html:135`; same claim in `reference/tools.html:201` | Wrong `netstat` shorthand rule. The lesson says "<code>10.1.2</code> would mean 10.1.2.0/24". macOS actually drops the `/n` only when the mask equals the address's old *classful* mask. So a /24 inside 10/8 prints as `10.1.2/24`, never as a bare `10.1.2`. A learner on a 10.x or 172.16.x /24 network will see a `/24` the lesson says isn't there. | Reproducible: on this Mac (mask `255.255.255.0`, a 10.x subnet), `netstat -rn -f inet` prints the subnet route as `10.x.y/24`. On the same machine `127` (/8) and `169.254` (/16) print with no suffix, which is classful behaviour. | Reword: "macOS drops trailing zero octets, and omits <code>/n</code> when the mask is the address's old classful default (/8 for 1–126, /16 for 128–191, /24 for 192–223). So <code>127</code> = 127.0.0.0/8 and <code>192.168.1</code> = 192.168.1.0/24, but a /24 inside 10.0.0.0/8 prints as <code>10.1.2/24</code>." Make the same fix in tools.html. |
| R3-09-02 | P2 | Step 9 `0009-routing.html:302-334` (lab tests) | A wrong solution passes. All test prefixes are octet-aligned (/0, /8, /16, /24), so an octet-string matcher passes 3/3, yet it fails on the lesson's own /25, /12 and /22 examples. "DROP" (no default route) is never tested either. | Scratch copy: an octet-prefix `Map<String,String>` solution → `SUMMARY:3/3`. | Add `addRoute("172.16.0.0/12",…)`, `addRoute("10.20.30.128/25",…)` and assert `172.31.255.1` → the /12, `172.32.0.1` → default, `10.20.30.200` → the /25. Add a second `Solution` with no default route and assert `"DROP"`. |
| R3-09-03 | P3 | Step 9 `0009-routing.html:414-417` (quiz Q3 `data-why`) | The explanations use "control-plane", "data-plane" and "FIB". The lesson never introduces these terms, and the learner meets them only in Part 2. | Read: none of the three terms appears in the lesson body. | Use the lesson's own words ("routing builds the tables; forwarding uses them"), or add a one-line gloss in the Forwarding/Routing section. |
| R3-10-01 | P3 | Step 10 `0010-nat.html:288-315` (lab tests) | Weak tests. Nothing checks that a repeated `(ip, port)` reuses its mapping (hint 3 says it should). Inbound lookup is checked only for host 1. A solution that allocates a new port on every call passes. | Scratch copy, no-reuse solution → `SUMMARY:3/3`. | Add `translateOutbound("192.168.1.10",5000) == ext1` and `translateInbound(ext2).equals("192.168.1.20:5000")`. |
| R3-11-01 | P3 | Step 11 `0011-ipv6.html:101` (sidenote) | The SLAAC quote is cited to the wrong section. | RFC 4862 text: "requires no manual configuration of hosts, minimal (if any) configuration of routers, and no additional servers" is in **§1 Introduction**, not §4–5. https://www.rfc-editor.org/rfc/rfc4862 | Change "§4–5" to "§1". |
| R3-11-02 | P3 | Step 11 `0011-ipv6.html:107`, `:221-223`, step 1 at `:230` | The learner is told to "note its flags", and the lesson explains only `autoconf` and `temporary`. On current macOS, the link-local address and the stable SLAAC address both show `secured` (RFC 7217 stable, opaque interface IDs), which the lesson never explains. | `ifconfig en0 inet6` on macOS 27.3: `inet6 fe80::…%en0 prefixlen 64 secured scopeid 0x10`. | After "temporary ones carry <code>temporary</code>", add: "and stable, random-looking ones carry <code>secured</code> (RFC 7217)". |
| R3-11-03 | P3 | Step 11 `0011-ipv6.html:463` (quiz Q3 `data-why`) | "IPv6 has neither ARP nor Layer 2 broadcast" is inaccurate. Ethernet still has a broadcast address; IPv6 just doesn't use it, since it has no broadcast *addresses* (RFC 4291 §2). | RFC 4291 §2: "There are no broadcast addresses in IPv6." | "IPv6 has no ARP and no broadcast addresses; it uses multicast instead." |
| R3-12-01 | P3 | Step 12 `0012-review-link-and-internet.html:16` | The estimate of "~45–60 min" is optimistic. The page has a free-recall journey, a 10-item ordering task, 14 fill-ins, a subnet sprint, a lab, 12 quiz questions, a 5-step capture with 5 questions and 2 interview answers. NOTES.md says Part 1 lessons state 60–90 min. | Read the page. | Change to "~60–90 min". |
| R3-13-01 | P2 | Step 13 `0013-ports-and-sockets.html:22, 120-121` | The step misleads. The win promises "every listening network service on your Mac" and the step says "List all programs currently listening", but `lsof` without `sudo` lists only the user's own processes. Sockets owned by root or system users are missing. | Same machine, same moment: `lsof -iTCP -sTCP:LISTEN -P -n` gave 27 rows, all owned by one user; `netstat -an -p tcp \| grep -c LISTEN` gave 35. | Say: "Without <code>sudo</code>, lsof shows only your own processes. <code>sudo lsof -iTCP -sTCP:LISTEN -P -n</code> shows them all, and <code>netstat -an -p tcp \| grep LISTEN</code> shows every listening socket, without process names." Soften the win to match. |
| R3-13-02 | P2 | Step 13 `0013-ports-and-sockets.html:271-292` (lab tests) | A wrong solution passes. `isEphemeralPort` is tested only with 54321 (true) and 80/443/22/53 (false), so `return port > 1023` passes 3/3. That confuses *registered* ports with ephemeral ones, the very distinction the lesson teaches. | Scratch copy: `port > 1023` → `SUMMARY:3/3`. | Add assertions: `!isEphemeralPort(8080)`, `!isEphemeralPort(3306)`, `isEphemeralPort(40000)` (Linux range), `isEphemeralPort(65535)`, `!isEphemeralPort(65536)`. |
| R3-13-03 | P2 | Step 13 `0013-ports-and-sockets.html:228/256` (spec) vs `:279-280` (test) | A correct solution fails. The spec gives the format `"srcIp:srcPort->dstIp:dstPort[proto]"` and the test passes `"tcp"`, but the test expects `[TCP]`. A solution that follows the stated format literally fails Test 2. Only hint 3 mentions uppercasing. | Scratch copy using `"["+p+"]"` → `SUMMARY:2/3`, `FAIL: Test 2: expected …[TCP], got …[tcp]`. | Spec comment: "…[PROTO]" with "protocol in upper case, e.g. [TCP]". |
| R3-13-04 | P2 | Step 13 `0013-ports-and-sockets.html:222/250` (lab spec) and `:311` (hint) | Inaccurate range label. The lab spec says "BSD/Linux (32768..60999)", but 32768–60999 is Linux only. The lesson itself (line 77) and the glossary give macOS, the learner's BSD-derived OS, as 49152–65535. The lab's union (32768–65535) also contradicts the glossary's definition of the ephemeral range ("IANA range 49152–65535 (Linux default 32768–60999)"). | `sysctl net.inet.ip.portrange.first/last` → 49152/65535 on macOS 27.3. Lesson line 77; `reference/glossary.html` "Ephemeral port". | Write "IANA/macOS (49152..65535) or Linux (32768..60999)". |
| R3-13-05 | P3 | Step 13 `0013-ports-and-sockets.html:84` | The text calls `0.0.0.0:8080` "a well-known port", but the lesson's own table (line 76) lists 8080 as registered. | Lesson lines 75–76. | "bound to a port (e.g. <code>0.0.0.0:8080</code>)". |
| R3-13-06 | P3 | Step 13 `0013-ports-and-sockets.html:318-322` (quiz Q1) | After Step 10, a learner knows the home router (NAPT) also picks a source port, the one the server sees. The prompt "selects the ephemeral port for an outgoing HTTP client connection" is therefore arguable. The router distractor's `data-why` concedes the point ("only rewrite ports if performing PAT/NAT"). | Step 10 lines 57, 98. | Reword: "Which entity chooses the source port of the client's socket?" |
| R3-13-07 | P3 | Step 13 `0013-ports-and-sockets.html:26-35`; Step 14 `0014-udp.html:26-35` | The warm-ups say "from earlier sessions" and have no "Step N (Title)" link, unlike Steps 8–11. This breaks convention 6 in NOTES.md. | Compare Step 8 lines 26–33. | Add the source links, e.g. Step 13 → Step 2 (Layers and Encapsulation) and Step 10 (NAT); Step 14 → Step 13 (Ports and Sockets). |
| R3-14-01 | P2 | Step 14 `0014-udp.html:134` (hands-on step 5) | Misleading expected output. The lesson says the ICMP Port Unreachable is something `nc -u` "surfaces on the subsequent write". On macOS, `nc` prints nothing: the client simply exits (status 0) right after the first line typed once the listener is gone. A learner waiting for an error message won't see one. | Scripted the step: `nc -u -l 9099` in background, client `nc -u 127.0.0.1 9099`, sent "Hello UDP", killed the listener, sent one more line. The client exited about 0 s after that line, with empty stderr and exit status 0 (`-v` adds only the initial "succeeded!" line). | "…replies with ICMP Port Unreachable. Your connected <code>nc -u</code> gets that back as a 'connection refused' error and quietly exits to the prompt. (Capture <code>icmp</code> on <code>lo0</code> in Wireshark to see the message itself.)" |
| R3-14-02 | P3 | Step 14 `0014-udp.html:86` | "Google's QUIC" is outdated. HTTP/3 runs on IETF QUIC (RFC 9000, 2021), not Google's gQUIC. "Eliminating Head-of-Line blocking" also overstates it: QUIC removes *cross-stream* HOL blocking at the transport. | RFC 9000 / RFC 9114, https://www.rfc-editor.org/rfc/rfc9000 | "…protocols like QUIC (IETF, RFC 9000) … removing TCP's head-of-line blocking between streams". |
| R3-14-03 | P3 | Step 14 `0014-udp.html:85` | "If no answer arrives in 1 second, the client simply asks again" is stated as universal. Resolver retry timers vary, and the DNS spec recommends longer. | RFC 1035 §4.2.1: "the minimum retransmission interval should be 2-5 seconds". glibc's default `timeout` is 5 s. | "If no answer arrives within a few seconds, the client simply asks again (or tries another server)." |
| R3-14-04 | P3 | Step 14 `0014-udp.html:134` | "no TCP <code>FIN</code> packet arrives" uses FIN before Step 15 teaches it, with no forward reference. | Step 14 is the first transport step to mention FIN. | "(TCP would have sent a FIN, a 'goodbye' segment; Step 15 (TCP Connections))". |
| R3-14-05 | P3 | Step 14 `0014-udp.html:138` | "In modern Java (JDK 21+)" implies a recent API. `DatagramSocket` dates from JDK 1.0; the example needs only `var` (JDK 10+). | Read the code. | Drop "(JDK 21+)". |
| R3-14-06 | P3 | Step 14 `0014-udp.html:260, 271/299` (lab) | The description promises "Construct UDP transport headers", but the lab only adds 8 and compares with 65,507. The starter comment "Validate if datagram length exceeds maximum…" reads as "return true if it exceeds", the opposite of `isDatagramValidSize`. | Read; tests 2–3 expect `true` for valid sizes. | Description: "Compute the UDP Length field and check payload limits". Comment: "Return true if 0 ≤ payloadBytes ≤ 65,507". Optionally add a real header-building method, such as `byte[] header(src,dst,len)` checked byte by byte. |

## Uncertain items

- **Step 12 Q4 (`:320-327`) and Step 7's "sendto: Host is down".** In my environment, `ping` to an unused on-subnet address printed `sendto: No route to host`, and `ping6 -I en0 ff02::1` also failed with "No route to host". My shell runs inside a sandbox, with a Tailscale network extension installed, which very likely causes both, so I could not confirm macOS's real message. `man 4 arp` (quoted in Step 7) supports EHOSTDOWN. Not reported as a finding. Have the learner note what their ping prints in the Step 12 capture exercise.
- **Step 11 `:130`, "recent Apple systems do [CLAT] too", and Step 8 `:91`, "Current macOS and iOS request [option 108]".** These are consistent with secondary sources: an APNIC/RIPE capture found most clients requesting option 108, and a v6ops thread discusses option 108 on Mac and iOS. I found no Apple primary doc stating the versions. Low risk.
- **Step 13 `:75`, "Docker sets [ip_unprivileged_port_start] to 0 inside containers".** Docker forum and nerdctl issue discussions support this. I found no Docker release note confirming it. Low risk, and the lesson names no version.

## What I checked and found correct

- **Step 8 (DHCP).**
  - Correct, checked against RFC text:
    - ports 67/68 and the 0.0.0.0 → 255.255.255.255 broadcast;
    - DORA, the Request broadcast declining other offers, and the ARP check with Decline (RFC 2131 §3.1);
    - message-type codes;
    - option codes 1, 3, 6, 51, 54, 108 and 114 (RFC 2132, 8910, 8925);
    - the RFC 8925 §3.2 quote and the 300 s minimum in §3.4;
    - T1 = 0.5 and T2 = 0.875 (§4.4.5);
    - the ciaddr / option 50 / option 54 / destination table (§4.3.2);
    - INIT-REBOOT.
  - macOS:
    - `ipconfig getpacket` output shape, including hex `lease_time`, `renewal_t1_time_value` and `rebinding_t2_time_value`;
    - `getoption` prints decimal;
    - option names `ipv6_only_preferred` and `captive_portal_url` exist in the macOS IPConfiguration binaries;
    - the `man ipconfig` link-local quote and the temporary-service note;
    - the Apple Renew-DHCP support URL is live;
    - Wireshark's `dhcp` filter.
  - Code and quiz:
    - LeaseTimers runs and prints 24.00 / 12.00 / 21.00 h as stated;
    - quiz answer indexes and explanations are correct;
    - the spaced-review question (Step 2) is answerable, with the right link.
- **Step 9 (Routing).**
  - Sources: the RFC 4632 §5.1 quotes are verbatim; the Systems Approach §3.3.4 / §3.3.5 "IP Forwarding Revisited" / §3.4.3 / §4.1.2 numbering is correct; RFC 1812 §4.3.2.8 is the rate-limiting section.
  - macOS traceroute defaults per `man traceroute`: 3 probes, 5 s wait, max TTL = `net.inet.ip.ttl` (64), base port 33434, `-I`. The header line "N hops max, 40 byte packets" matches.
  - `brew install mtr`: the Homebrew caveat does say to run `sudo mtr`.
  - `route -n get` shows a `gateway:` line off-subnet and none on-subnet.
  - The LPM fill-in answers are all correct.
  - RouteLookup runs: en0 / lo0 as described.
  - Quiz is correct. The spaced-review question (Step 3, delay) is covered there.
- **Step 10 (NAT).**
  - RFC references:
    - RFC 1918 ranges;
    - RFC 3022 §2.2 "statically mapped", §4.1–4.2 (checksum adjustment) and §6 (NAT limitations);
    - RFC 4787 REQ-5 (2 min, 5 min recommended);
    - RFC 5382 REQ-5 ("2 hours 4 minutes");
    - RFC 4864 §2.2 and §4.2 quotes, verbatim;
    - RFC 5128 "most reliable, but least efficient" (§3.1);
    - RFC 6598 and RFC 5737.
  - "Be the router" answers are correct.
  - NatHopClassifier runs and its output matches the text.
  - `dig -4 … TXT o-o.myaddr.l.google.com @ns1.google.com` and `curl -4 icanhazip.com` work. My run even showed the DNS-proxy disagreement case the lesson describes.
  - Forward references to Step 36 and Step 58 match the titles.
  - Quiz and spaced review (Step 4) are correct.
- **Step 11 (IPv6).**
  - Notation and addressing: the canonical-form drill a–e; RFC 5952 §4/§6; zone index (RFC 4007 §11); prefixes table; solicited-node multicast; NDP types 133–137.
  - Address lifetimes and transition: RFC 8981 defaults (1 day / 2 days); RFC 8200 §4.5 and §8.1; Happy Eyeballs 250 ms (RFC 8305 §5); the NAT64 example `64:ff9b::c000:201`; RFC 8925 default 1800 s (§3.4, consistent with Step 8's 300 s minimum); the Android DHCPv6-PD blog URL (Sept 2025) is live.
  - Hands-on: `ipv6.icanhazip.com` is AAAA-only and `ipv4.` is A-only (checked over DNS-over-HTTPS).
  - ListAddresses and LocalhostTrap run as described, including `0:0:0:0:0:0:0:1` and "refused" for ::1. The Kotlin compiles by reading (`Stream.toList()` member, `if` as an expression, `use`).
  - The lab is correct.
  - Quiz and spaced review (Step 5) are correct.
- **Step 12 (Review).**
  - All fill-ins are correct: 10.0.4.0, 198.51.100.0, TTL 63/54, MACs, the order 1–10.
  - `ping -m`, `-D` and `-s` match Step 5. The 1,428–1,499 PMTU bound and the Tokyo 93 ms floor are correct. The 2-hour-lease T2 = 105 min and the canonical form `2001:db8::a0:0:0:1` are correct.
  - Roediger & Karpicke 2006 and Cepeda 2006 (317 experiments) are described accurately.
  - All Kurose interactive URLs return 200.
  - NextHopDecision output matches.
  - No spaced review, which is correct for a review session.
- **Step 13 (Ports).**
  - Correct:
    - port ranges and RFC 6335 §6;
    - the macOS sysctl 49152–65535 (16,384 ports) and Linux 32768–60999 (28,232 ports);
    - the Mojave low-port claim, reproduced: non-root bind to `0.0.0.0:1001` and `[::]:1001` succeeds, and `127.0.0.1:1001` gives "Permission denied";
    - `EADDRNOTAVAIL` → `BindException`;
    - the `netstat -an -p tcp` output format.
  - DemuxExample runs and its output matches.
  - The spaced-review question (Step 7, 15–20 min ARP timeout) matches Step 7. `net.link.ether.inet.max_age` is 1200.
- **Step 14 (UDP).**
  - Correct:
    - the RFC 768 quote;
    - RFC 8200 §8.1 (checksum mandatory over IPv6);
    - the 8-byte header;
    - the 65,507 / 1,472 / 1,452 arithmetic;
    - the QUIC 1,200-byte floor;
    - the RFC 8085 pointer;
    - consistency with Step 10's NAT timeouts.
  - UdpBoundaries runs: 2, 11 and 27 bytes, then truncation to "0123", as stated. UdpSend runs.
  - The lab's arithmetic is correct.
  - Quiz and spaced review (Step 8) are correct.
- **CCNA v2.0 § badges.** None of Steps 8–14 carries a CCNA badge, and `CURRICULUM.md` maps the blueprint only from Part 2. There was nothing to check against the blueprint wording.
