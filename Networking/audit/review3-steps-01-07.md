# Review 3: Steps 1–7 (independent review of Part 1)

Reviewer range: lines 1–7 of `scripts/lesson-order.txt` = `0001`–`0007`. Date: 2026-12-22. Machine used for the checks: macOS 27.3 (Apple Silicon), JDK 25.

## Summary

| Step | File | Verdict | P1 | P2 | P3 |
|---|---|---|---|---|---|
| 1 | 0001-packets-and-delay.html | Needs fixes (minor) | 0 | 1 | 4 |
| 2 | 0002-layers-and-encapsulation.html | Ready (two nits) | 0 | 0 | 2 |
| 3 | 0003-review-foundations.html | Ready (one lab nit) | 0 | 0 | 1 |
| 4 | 0004-mac-addresses-and-frames.html | Ready | 0 | 0 | 0 (covered by F-05 and F-14) |
| 5 | 0005-ipv4-and-icmp.html | Ready (one nit) | 0 | 0 | 1 |
| 6 | 0006-subnets-and-cidr.html | Ready (one nit) | 0 | 0 | 1 |
| 7 | 0007-arp.html | Needs fixes (minor) | 0 | 1 | 1 |
| range-wide | Steps 1–4 labs; Steps 4–7 badges | | 0 | 0 | 2 |

**Totals: P1 = 0, P2 = 2, P3 = 12.** I found no wrong fact a learner would carry away as core knowledge, no broken quiz and no broken lab. All seven labs pass with their solutions. All seven starters fail their tests. Every quiz `data-answer` points at the right option. Every Java example compiles and runs on JDK 25, and its output matches the output the lesson shows.

## Findings

| ID | Sev | Step/file:line | Problem | Evidence (quote + source URL or check run) | Suggested fix |
|---|---|---|---|---|---|
| F-01 | P2 | Step 1, 0001:80–84 (callout "The Fundamental Law of Fiber Propagation") | It says nothing can ever beat 200 km/ms: "No software engineering, no cloud provider, and no routing protocol can ever beat this speed-of-light physical floor." That is true only for standard solid-glass fibre. The physical floor is c in vacuum (≈300 km/ms, which the lesson's own sidenote gives). One cloud provider already runs faster fibre in production, and microwave and free-space links also beat glass. A learner will repeat this as a law. | Microsoft Azure says its hollow-core fibre gives "approximately 33% lower latency compared to conventional Single Mode Fiber" and is deployed between Azure DCs (two metro routes, each >20 km): https://techcommunity.microsoft.com/blog/azurenetworkingblog/the-deployment-of-hollow-core-fiber-hcf-in-azures-network/4395340 ; https://azure.microsoft.com/en-us/blog/how-hollow-core-fiber-is-accelerating-ai/ . Sidenote 0001:77: "Vacuum: 3.0 × 10⁸ m/s". | Reword: "Signals in standard glass fibre travel ≈200 km/ms (5 µs/km). For ordinary fibre paths, no software can beat this; only a different medium (hollow-core fibre, microwave, laser links), each still capped by c ≈ 300 km/ms, gets closer to the vacuum limit." The quiz (Q3, "over fibre") is fine as written. |
| F-02 | P2 | Step 7, 0007:74 (also `reference/lan-protocols.html:137`) | "Entries time out, typically after 15–20 minutes" is presented as the general rule. It is true of macOS (and of Systems Approach's example) but not of the other platforms the learner will meet. On Linux, an entry stays valid for 15–45 s before it goes stale. Cisco IOS keeps dynamic ARP entries for 4 hours by default. A CCNA candidate (blueprint §4.7.b DAI, §2.4 troubleshooting) needs the Cisco figure, and an Android/Linux developer will see Linux behaviour. | `man 4 arp` (macOS 27.3): "normally 20 minutes after validated"; `sysctl net.link.ether.inet.max_age` → 1200. Linux `arp(7)`: "base_reachable_time … valid for at least a random value between base_reachable_time/2 and 3*base_reachable_time/2 … Defaults to 30 seconds" (https://man7.org/linux/man-pages/man7/arp.7.html). Cisco IOS command reference, `arp timeout`: "the configured default value, which is 4 hours" (https://www.cisco.com/c/en/us/td/docs/ios-xml/ios/ipaddr/command/ipaddr-cr-book/ipaddr-a1.html). | "Entries time out, and the timeout varies a lot by OS: macOS about 20 min, Linux tens of seconds before an entry is re-checked, Cisco IOS routers 4 hours." Make the same change in the LAN reference sheet. |
| F-03 | P3 | Step 1, 0001:89 | The worked example says "Chicago … Dallas (d ≈ 1,600 km)" and treats d as the distance for the propagation floor. The great-circle distance is about 1,295 km. Elsewhere the lesson uses great-circle distance for floors, e.g. step 5 of the hands-on. | Haversine check (Chicago 41.88N 87.63W to Dallas 32.78N 96.80W) = 1,295 km. Frankfurt–Ashburn 6,549 km, London–Ashburn 5,917 km and NYC–Chicago 1,144 km all match the lesson's figures. | Either "d ≈ 1,300 km (straight line; real fibre routes are longer)", or call 1,600 km "fibre route length". |
| F-04 | P3 | Step 1, 0001:339 | "hundreds of terabits per second: ~40,000 drives = 4 EB delivered in 3 days". 4 EB in 3 days is about 123 Tb/s: just over one hundred, not "hundreds". | 4×10¹⁸ B × 8 ÷ 259,200 s = 1.23×10¹⁴ b/s. | "over 100 terabits per second". |
| F-05 | P3 | Steps 1–4 labs: 0001:188 vs 0001:223; 0002:189 vs 0002:221; 0003:118 vs 0003:143; 0004:191 vs 0004:229 | The `<textarea>` starter carries the spec as comments: the formulas in Steps 1–3, and "excluding broadcast" in Step 4. `code-practice.js` replaces it on load with `script.starter-code`, which has no comments, so the learner never sees them. Steps 5–7 have the comments in both places. | `assets/code-practice.js:80,96–97`: `starterCode = starterScript.textContent…; editor.value = starterCode;`. | Copy the commented textarea text into `script.starter-code` for Steps 1–4. |
| F-06 | P3 | Step 1 lab, 0001:247–272 | Each method has one test, and it uses exact-integer inputs. A truncating solution (`packetBytes*8*1_000_000/linkBps`, `linkBps*(long)rttMillis/1000/8`) passes all 3 tests. The rounding rule is unspecified. | Scratch run of the wrong solution against the lesson harness: `SUMMARY:3/3`. | Add a case with a non-integer result, e.g. `calcBdpBytes(1_000_000_000L, 70.5)` → 8,812,500, and `calcTransmissionDelayMicros(1500, 100_000_000)` = 120 (and one that needs rounding). Then state "round to nearest". |
| F-07 | P3 | Step 1 hands-on, 0001:364–366 | Both "opposite sides of the planet" targets are CDN-fronted. `www.ox.ac.uk` → `www.ox.ac.uk.cdn.cloudflare.net`, and `www.unimelb.edu.au` → a Squiz cloud edge. From one location both answered with a min RTT of about 16–19 ms. The anycast observation question still works, but the learner never gets a real far-away RTT to compare with the speed-of-light floor (steps 5–6). | `dig +short`: CNAMEs above; `ping -c 3`: min 16.4 ms (unimelb) and 19.2 ms (ox). | Add one target the learner can confirm is a single, far-away unicast host, or say plainly that both are expected to be CDN edges and that the floor comparison is the lie-detector proof. |
| F-08 | P3 | Step 2 lab, 0002:265–272 | Tolerance 0.05 lets integer-percentage arithmetic pass (`payloadBytes*100/total` → 41.0 vs 41.0256). The lesson's own hint 3 warns about exactly this mistake. | Scratch run: `SUMMARY:3/3`. | Tighten to `< 0.001`, or add a case where truncation is off by more than 0.05 (e.g. 1-byte TCP: 1.6949%). |
| F-09 | P3 | Step 2 quiz Q3, 0002:367 (`data-why` on the L4 option) | "Layer 4 load balancers route based on … 5-tuples … without terminating TLS". L4 LBs can terminate TLS: AWS NLB has TLS listeners with server certificates. Not parsing HTTP is the defining point. | AWS: "When you create a secure listener for your Network Load Balancer, you must deploy at least one certificate on the load balancer." https://docs.aws.amazon.com/elasticloadbalancing/latest/network/tls-listener-certificates.html | Drop "without terminating TLS"; keep "without parsing HTTP URL paths". |
| F-10 | P3 | Step 3 lab, 0003:159–184 | A solution that uses round-trip propagation (2·d/s) instead of one-way passes all three tests. Test 3 lands exactly on the strict-inequality boundary, so it still returns BALANCED. Using `>=` instead of `>` also passes. | Scratch runs of both wrong solutions: `SUMMARY:3/3`. | Add `classifyBottleneck(100_000, 100_000_000L, 2000.0)` → `"BALANCED"`. Here trans = 8 ms and one-way prop = 10 ms, so the answer is BALANCED; a solution using RTT (20 ms > 16) returns LATENCY_BOUND. Optionally add one exact-boundary case to pin the strict `>`. |
| F-11 | P3 | Step 5, 0005:112 | "An ICMP error carries a copy of the offending packet's IP header plus its first 8 bytes of data." That is the RFC 792 minimum. Routers SHOULD quote as much as possible (RFC 1812 §4.3.2.3), and the learner's own capture in hands-on step 4 will show the whole echo request quoted. | RFC 1812 §4.3.2.3: "the ICMP datagram SHOULD contain as much of the original datagram as possible…" (https://www.rfc-editor.org/rfc/rfc1812#section-4.3.2.3). Check run: `ping -c 1 -m 1 1.1.1.1` → "92 bytes from <gateway>: Time to live exceeded" (8 ICMP + the full 84-byte original). | "…the IP header plus at least the first 8 bytes of data (modern routers quote more, up to 576 bytes in total)". |
| F-12 | P3 | Step 6, 0006:100 | "Until 1993, the prefix length wasn't written down. It was implied by the first bits of the address." Subnet masks predate CIDR (RFC 950, 1985), and the lesson's own primary source teaches pre-CIDR subnet masks. What classes fixed was the size of *allocations* and of routes between networks. | Systems Approach §3.3.5 (pre-CIDR subnetting): "…a subnet mask. With simple IP addresses, all hosts on the same network must have the same network number. The subnet mask enables us to…" https://book.systemsapproach.org/internetworking/basic-ip.html#subnetting-and-classless-addressing | "Until 1993, the size of an organisation's network, and of routes between networks, was implied by the first bits… (sites could already split their own network with subnet masks, RFC 950)." |
| F-13 | P3 | Step 7 lab, 0007:251–279 | The tests never re-learn an IP that is already cached. A cache that ignores updates (`putIfAbsent`) passes, as does one that doesn't uppercase. Yet the lesson's key teaching is RFC 826's "the new hardware address supersedes the old one", which is what makes ARP spoofing (and gratuitous ARP after failover) work. | Scratch run with `putIfAbsent` and no uppercase: `SUMMARY:3/3`. | Add a test: `processArp("192.168.1.1","de:ad:be:ef:00:01")`, then expect `lookup` → `"DE:AD:BE:EF:00:01"` (newest claim wins, stored uppercase). |
| F-14 | P3 | Steps 4–7 headers (e.g. 0006:16, 0007:16) | No CCNA v2.0 § badges, although Part 2 lessons carry them and these steps teach blueprint topics. Badges would show the learner where CCNA prep starts. | Blueprint (official PDF, fetched today): "1.3 Troubleshoot IPv4 address configuration, assignment, and subnetting (public and private)"; "1.6 Troubleshoot wired and wireless client connectivity (IP configuration, network reachability, … on Windows, MacOS, and Linux)"; "2.4 … ping, extended ping, trace route, and packet capture output"; "4.7.b Dynamic ARP inspection". | Optional: Step 6 → §1.3, §1.6; Step 5 → §2.4; Steps 2/4 → §2.4 (packet capture); Step 7 → §1.6 (and pointer to §4.7.b at Step 65). Note that §1.3 also covers private ranges and subnet design (no VLSM/"design N subnets" mode in the trainer). |

## Uncertain items

- None I'd hold against a lesson. Two notes that need no change:
  - **Step 2:** the expected `ls -l /dev/bpf0` line shows `0x…` for the device number, which matches macOS output (`crw------- 1 root wheel 0x17000000 …` before ChmodBPF). I couldn't see the post-install `access_bpf` state because Wireshark isn't installed and I didn't install it. The ChmodBPF postinstall script does run `dseditgroup … -a "$USER" -t user access_bpf` and bootstraps the daemon, so the lesson's description holds (https://gitlab.com/wireshark/wireshark/-/raw/master/packaging/macosx/ChmodBPF/install-scripts/postinstall).
  - **Step 7:** `arp -l -a -n` prints a different table layout (`Neighbor  Linklayer Address  Expire(O)  Expire(I)  Netif Refs Prbs`). The lesson's "adds an Expire column" is close enough.

## What I checked and found correct

- **Step 1:**
  - Verified: delay table and formulas; fibre/copper/vacuum speeds (SA §1.5.1 quote); worked example (12 + 8 ms); BDP 87.5 MB; Netflix 4K "15 Mbps or higher" (help.netflix.com/node/306); G.114 150 ms; L4S = RFC 9330–9332.
  - macOS hands-on: `ping` output shape; `route -n get default | grep gateway`; `networkQuality -v` labels ("Idle Latency", "Responsiveness … RPM", "Transport-layer info … ECN/L4S").
  - Code, quiz and drills: all 7 quiz answers and their `data-why`s; fill-in answers (12, 6, 50); Java output matches; Kotlin compiles by reading (literal-to-Long, `roundToLong` import).
  - Sources: SA "packet or a message" quote; HPBN "Last-Mile Latency" section exists.
- **Step 2:**
  - Layer table; RFC 1122 §1.1.3 quote; SA §1.3.4 "no OSI-based network running today" quote; AWS NLB "fourth layer" and ALB "seventh layer" quotes.
  - Wireshark install: `wireshark-app` cask (installs both pkgs; 5.0.1 on macOS ≥ Monterey); Wireshark 5.0.1 current (DMG dated 16 Dec 2026); WSUG §2.5 quote, §3.19, §6.4.
  - Hands-on, quiz and code: `curl -4 http://example.com` returns 200 with "Example Domain" over plain HTTP (now Cloudflare-served); RFC 2606 §3; all 7 quiz answers (EtherType/protocol numbers correct); Java output 58/1518/1.69%/96.18%; Kotlin fine.
  - Cross-reference step numbers 4, 10, 11, 32, 37, 39, 78 match titles.
- **Step 3:**
  - Java output 1045/887/337/205 matches the stated numbers.
  - Lab arithmetic for all three cases; all 8 quiz answers.
  - Sources and timing: Roediger & Karpicke 2006 and its DOI; all four K&R interactive URLs return 200; Singapore–Oregon ≈13,100 km vs "~12,800" (close enough); 45–60 min is appropriate for a review.
- **Step 4:**
  - Address structure: I/G and U/L bit rules and the worked examples; RFC 9542 §2.1/§2.1.1/§2.1.4 and RFC 9724 §2.1/§2.2 section numbers and content; SA "address belongs to the adaptor" quote; Wireshark wiki "fake Ethernet" quote.
  - macOS specifics: Apple 102509 (Off/Fixed/Rotating, macOS Sequoia 15+); `ifconfig en0` and `networksetup -getmacaddress en0` behave as described (on this Mac, ifconfig shows a locally administered address and networksetup the universal hardware address).
  - Facts and code: Docker 28 random MACs (release notes, moby#48808); DC:A6:32 = Raspberry Pi Trading (Wireshark manuf); EtherTypes; all 7 quiz answers; Java output.
- **Step 5:**
  - RFC quotes: RFC 791 §1.4 and §2.3; RFC 792 "integral part of IP"; RFC 1812 §5.3.1; RFC 2923 §2.1 "Black Hole Detection"; RFC 8900/1191.
  - Address-pool fact: NRO "fully depleted" (Feb 2011).
  - macOS `man ping` text for -m/-D/-s, verbatim; `sysctl net.inet.ip.ttl` = 64; `ping -m 1` prints the "Vr HL TOS Len…" row with Len in raw byte order; `-D -s 1472` works and 1473 gives "sendto: Message too long" locally; 1.1.1.1 answers a fragmented `-s 3000` ping.
  - Lab, code and quiz: checksum 0xB1E6 → 0xB2E6; Java/Kotlin header reader output; all 6 quiz answers.
- **Step 6:**
  - Subnet facts: binary in the SVG; /21 table; RFC 4632 §3.1 quote and /0–/32 table; RFC 1122 §3.2.1.3 and §3.3.1.1; RFC 3021.
  - macOS: `ipconfig getoption en0 subnet_mask` and the `ifconfig … 'inet '` hex netmask.
  - Code and quiz: Java output incl. non-contiguous mask; Kotlin `-1 shl n` precedence; all 6 quiz answers.
  - Subnet trainer: tested 60,000 generated problems in Node for self-consistency, with no failures.
- **Step 7:**
  - ARP protocol facts: RFC 826 opcodes and "(new) target hardware address" / "supersedes" quotes; SA §3.3.6 "on the order of every 15 minutes" and "ultimate destination or to a router" quotes; RFC 5227 Probe/Announcement (hint correct: Probe sender IP 0.0.0.0).
  - macOS commands: `man 4 arp` 20 min and 20 s / EHOSTDOWN; `arp -a -n` line format; `man arp` -d/-l/-n.
  - Code and quiz: Java output (zero-padding); all 6 quiz answers.
  - Cross-references and review: Step 65 cross-reference (title and DAI content), Step 11 NDP; the spaced-review box (From Step 1, link correct, key points accurate, not a duplicate of the warm-up); Cepeda 2008 DOI.

Checks run: `validate_labs.py` (Steps 1–7 pass 3/3, 3/3, 3/3, 4/4, 4/4, 3/3, 3/3); `check_starters.py` (all fail as required); `audit_course.py` (clean); all 7 Java examples run on JDK 25; 7 wrong-solution runs against the harnesses (F-06, F-08, F-10, F-13).
