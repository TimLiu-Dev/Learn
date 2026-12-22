# Independent review 2: Steps 65–71

Reviewer scope: lessons 0080 (Step 65), 0088 (66), 0081 (67), 0093 (68), 0050 (69), 0051 (70) and 0052 (71). Labs: `labs/l2/step-65`, `labs/routing/step-67`, `labs/routing/step-69`, `labs/evpn/step-68`, `labs/cloud-replica/` (README, step-70, step-71).
Date: 2026-12-22. I followed `audit/REVIEW2-BRIEF.md` and did not read the earlier review or fix files.

## Summary

| Step | Lesson | Verdict | P1 | P2 | P3 |
|---|---|---|---|---|---|
| 65 | 0080 802.1X / AAA / L2 defences | **Major problems** (the Blast-RADIUS lab step fails) | 1 | 1 | 1 |
| 66 | 0088 Enterprise wireless | Needs fixes (weak graded tests) | 0 | 1 | 0 |
| 67 | 0081 Multicast | Ready (one minor test gap) | 0 | 0 | 1 |
| 68 | 0093 Network design | Needs fixes | 0 | 2 | 0 |
| 69 | 0050 Mixed review | Ready (minor items) | 0 | 0 | 3 |
| 70 | 0051 SDN | Needs fixes (weak graded tests) | 0 | 1 | 1 (shared with 0052) |
| 71 | 0052 Cloud VPC | **Major problems** (the "your turn" exercise can't be done) | 1 | 2 | 1 |

**Totals: P1 = 2, P2 = 7, P3 = 6.** Plus 4 uncertain items.

`python3 scripts/validate_labs.py`: all 7 lessons pass (0050 10/10, 0051 3/3, 0052 3/3, 0080 7/7, 0081 8/8, 0088 5/5, 0093 11/11). `bash -n` passes on `step-70/ovs-up.sh` and `step-71/vpc-up.sh`. I compiled and ran every Java code example in the range with JDK 25 (`java File.java`). All of them run, and the printed outputs match what the lessons show.

## Findings

| ID | Sev | Step/file:line | Problem | Evidence | Suggested fix |
|---|---|---|---|---|---|
| R65-1 | **P1** | Step 65, `lessons/0080-…html:148`, `:152–156` | Hands-on A runs `radtest`/`radclient` inside `clab-l2-sw1`, which uses `ghcr.io/srl-labs/network-multitool:v0.10.0`. That image is Alpine 3.24, and its `freeradius-utils` is **3.0.27**, not 3.2.11. (1) In 3.0.27, `rad_encode()` always puts Message-Authenticator first in every Access-Request, and radclient has no `!*` (T_OP_CMP_FALSE) handling, so `Message-Authenticator !* ANY` cannot remove it. The "legacy switch" request therefore gets **Access-Accept**, not "No reply from server", and the Blast-RADIUS demonstration fails. (2) 3.0.27 `radtest` doesn't add `Message-Authenticator = 0x00`, so the step-2 note ("radtest always adds it") won't match the output either. | The v0.10.0 Dockerfile is `FROM alpine:3.24.1 … apk add … freeradius-utils` (raw.githubusercontent.com/srl-labs/network-multitool/v0.10.0/Dockerfile). Alpine aports `3.24-stable/main/freeradius/APKBUILD` has `pkgver=3.0.27`. In FreeRADIUS `release_3_0_27/src/lib/radius.c` (rad_encode), the comment says "Always add Message-Authenticator for … Access-Request … It must be the FIRST attribute", and `code2ma[PW_CODE_ACCESS_REQUEST]=true`. `release_3_0_27/src/main/radclient.c` has no `T_OP_CMP_FALSE` branch, while `release_3_2_11/src/main/radclient.c:1079–1096` does; `radtest.in` only gained `echo "Message-Authenticator = 0x00"` in 3.2.x. | Run the client tools from the 3.2.11 image on the same network. Its entrypoint execs a non-flag first argument directly: `docker run --rm -i --network clab freeradius/freeradius-server:3.2.11 radclient -r 1 -t 2 -x 172.20.20.250 auth lab-secret-65`. Do the same for `radtest`. Its address is in 172.20.20.0/24, so `clients.conf` already matches it. Alternatively, use `docker exec radius radclient … 127.0.0.1 auth testing123` (the `localhost` client). Update the "Verified against" callout. |
| R65-2 | P2 | Step 65, `0080…html:174` and Hands-on C | Hands-on B invites the learner to change h3's MAC (`…10:99`) but never restores it. Hands-on C then sends the forged ARP to `Ether(dst='02:00:00:00:10:13')`, and sw3 still holds the static FDB entry for `…10:13`. h3's NIC (now `…10:99`) drops that frame as not addressed to it, so the poisoning "Before/After" never shows the change. | Static read of the commands. Linux drops unicast frames for another MAC (PACKET_OTHERHOST) on a non-promiscuous interface. | Add "then put it back: `docker exec clab-l2-h3 ip link set eth1 address 02:00:00:00:10:13`" (and `docker exec` the MAC-change command, which is shown without it). |
| R65-3 | P3 | Step 65, `0080…html:47` | TEAP is cited as RFC 7170, which **RFC 9930** (Feb 2026) has obsoleted. | rfc-editor.org/rfc/rfc9930.html (header: Obsoletes 7170; datatracker publication 2026-02-27). | Change to "TEAP (RFC 9930, which replaced RFC 7170)". |
| R66-1 | P2 | Step 66, `0088…html` graded lab, harness tests 3–5 | The tests never exercise the roam **trigger**. A solution that drops the `snr ≥ 22 && rssi ≥ −72 → STAY` check entirely still passes 5/5: in test 4 the neighbour is only 5 dB stronger, so the +10 dB hysteresis already returns STAY. | Mutation run: I removed the trigger line from the reference solution and got `SUMMARY:5/5`. | Add a case with a healthy client (SNR ≥ 22, RSSI ≥ −72) and a neighbour ≥ 10 dB stronger, expecting `STAY`. |
| R67-1 | P3 | Step 67, `0081…html:342` (harness) | The hint warns about the Java `-1 << 32` bug for /0 routes, but no test catches it: both RPF tests match the /16. | Mutation run: with `mask = -1 << (32-plen)` for every plen, the result is still `SUMMARY:8/8`. | Add a test where only `0.0.0.0/0` matches (e.g. `passesRpf("8.8.8.8","eth0",fib)` → true). |
| R68-1 | P2 | Step 68, `0093…html:193`, `:242` | The worked answer contradicts the brief. The brief allows a branch to be offline for at most **4 h a year**. The answer assumes "branches 99.9% (about 8.8 h/year, inside the 4-hour-per-site budget…)" and later says "accepted: inside 99.9%". But 8.8 h is more than 4 h, and a 4 h/year budget means ≈ 99.954%. The lesson teaches exactly this arithmetic, so the slip would be learned. | 0.001 × 8,766 h = 8.77 h; 4 / 8,766 = 0.046% → 99.954%. | Assume "branches ≈ 99.95% (4 h/year), which a single router can only meet with a fast spare/restore plan" or similar, and make the failure table consistent. |
| R68-2 | P2 | Step 68, `0093…html:118`, `:239` | Says VRRP failover takes "~1–3 s". Step 50 (0077) teaches that with default timers a priority-100 Backup takes over after ~3.6 s (Master_Down_Interval = 3 × 1 s + skew). | `lessons/0077-…html:65–68` and the fill-in answer 3.61 s; RFC 9568 timers. | "~3.6 s with default timers (sub-second with tuned adverts or BFD tracking)". |
| R69-1 | P3 | Step 69, `0050…html:444/483/524` (graded lab) | `DOWN:SUBNET` is tested on a /31 link. RFC 2328 skips the network-mask and same-subnet check on point-to-point links, which is what the lab's /31s are (`ip ospf network point-to-point`). The lesson's own recall (line ~60) correctly says "subnet/mask (on broadcast links)". | RFC 2328 §10.5 and §8.2 ("except … point-to-point networks and virtual links"). | Note in the spec that the model assumes a broadcast link, or use /24 addresses in the subnet test. |
| R69-2 | P3 | Step 69, `0050…html:335–336` | The "collect evidence" command list targets exactly the faulty interfaces (`r3 … show ip ospf interface eth1`, `r4 ip link show eth1`), which gives the two hidden faults away and undercuts "don't read the configs". | Static. | Give only the neighbour loop and generic `show ip ospf interface` on all routers; let the learner narrow it down. |
| R69-3 | P3 | Step 69, `0050…html:79` | Lists "IPsec ESP roughly 54–73" bytes of overhead. Step 59 (0046) teaches "AES-GCM tunnel overhead 54–57 bytes, +8 with NAT-T". It isn't wrong (73 is CBC+HMAC), but it doesn't match what Step 59 taught. | `lessons/0046-…html` "54–57 bytes". | "54–57 bytes with AES-GCM (up to ~73 with CBC+HMAC)". |
| R70-1 | P2 | Step 70, `0051…html` graded lab (3 tests) | The tests can't tell "highest priority wins" from "most specific wins". The spec's table-miss rule (no match → `DROP`) is never tested either. | Mutation run: a most-specific-match solution that also returns `TO_CONTROLLER` on a miss scores `SUMMARY:3/3`. | Add (a) a lower-priority exact rule against a higher-priority wildcard, expecting the wildcard's action, and (b) a table without a catch-all, expecting `DROP`. |
| R70-2 | P3 | Steps 70–71, `0051…html:145`, `0052…html:185` | `cd labs/cloud-replica/step-NN` uses a relative path with a bare `$` prompt. The README convention and other Part 2 lessons use `vm$` and `cd "$COURSE/labs/…"`. | `labs/cloud-replica/README.md` "Commands assume you `cd $COURSE/labs/cloud-replica/step-NN`". | Use `vm$ cd "$COURSE/labs/cloud-replica/step-70"` (and step-71). |
| R71-1 | **P1** | Step 71, `0052…html:177` | The "Your turn" exercise is impossible and misleading. It asks for 3 tiers × 3 AZs of /21 "inside `10.100.0.0/17`" that don't overlap the office's `10.100.64.0/18`. But the /17 **contains** the office range, so the VPC CIDR itself overlaps it (the "fatal overlap" the lesson warns about). Only 8 non-overlapping /21s exist there, and 9 are needed. | `python3`: `ip_network("10.100.0.0/17").overlaps(ip_network("10.100.64.0/18"))` → `True`; non-overlapping /21s = 8. | Pick a VPC block that doesn't touch the office, e.g. "re-plan for three AZs in `10.101.0.0/16` (or `10.100.128.0/17`) with /21s and prove `vpc.overlaps(office)` is False". |
| R71-2 | P2 | Step 71, `0052…html:204–207` | "New instances and AL2023 AMIs require session tokens … plus a response hop limit of 1 by default". AL2023 AMIs have `ImdsSupport: v2.0`, which sets the hop limit to **2** (so containers *can* reach IMDS). Not all new instances require tokens either: only those using such AMIs or an account default. | AWS EC2 User Guide, "Configure instance metadata options for new instances": "when you set imds-support to v2.0, instances … will also have … http-put-response-hop-limit set to 2"; for no preference, "defaults to 2 if the AMI has ImdsSupport: v2.0; otherwise it defaults to 1". | "AL2023 AMIs (ImdsSupport v2.0) require tokens and default to hop limit 2, enough for one container hop; set it to 1 if no containers need IMDS." |
| R71-3 | P2 | Step 71, `0052…html:342` (graded lab, 3 tests) | The spec's range rule (return 0 outside /16–/28) and the "subnet larger than VPC" case are untested. A solution with neither check passes. | Mutation run: I removed both checks and got `SUMMARY:3/3`. | Add `calcUsableIps(29) == 0` and `isSubnetContained("10.0.0.0/16","10.0.0.0/8") == false`. |
| R71-4 | P3 | Step 71, `0052…html:182` | Says the replica "builds one AZ of the VPC above". But `vpc-up.sh` uses 10.100.1/10/20.0/24 (the diagram), while the Python plan just above uses /20s at 10.100.0/16/32.0. | `labs/cloud-replica/step-71/vpc-up.sh:44–49`. | "one AZ of the diagram's VPC (10.100.1.0/24, 10.100.10.0/24, 10.100.20.0/24)". |

## Uncertain items

1. **Step 67 lab, OrbStack kernel multicast routing.** PIM needs `CONFIG_IP_MROUTE` in the VM kernel, and the lesson already admits preflight doesn't test it. I couldn't verify OrbStack's kernel config. Suggest adding a check to `labs/preflight.sh` (e.g. `/proc/net/ip_mr_vif` exists).
2. **Step 70 lab, OVS in OrbStack.** If the kernel has no `openvswitch` module, the script falls back to `datapath_type=netdev`. Whether Ubuntu's `ovs-vswitchd.service` (`ovs-ctl start`, which tries `modprobe openvswitch`) starts at all on OrbStack's kernel is unverified. If it doesn't, `ovs-vsctl add-br` fails before the fallback matters.
3. **Step 65, `radclient` output formatting.** With R65-1 fixed (3.2.11 tools), the `Tunnel-Private-Group-Id:0 = "10"` tag rendering looks plausible, but I couldn't confirm it without running.
4. **Step 65 step 3 / Step 67 step 6, host-side `tcpdump`.** `sudo ip netns exec … tcpdump` uses the VM's tcpdump, which may not be in the OrbStack Ubuntu image. `docker exec <node> tcpdump …` works for sure, because network-multitool ships tcpdump.

## What I checked and found correct

- **Step 65 (0080):**
  - Facts verified:
    - EAPOL 0x888E / 01:80:c2:00:00:03; RFC 3580 VLAN attributes; CoA RFC 5176.
    - RADIUS UDP 1812/1813; TACACS+ TCP 49 (RFC 8907); RFC 9887 is Dec 2025, Proposed Standard, TCP 300, "MUST NOT use obfuscation with TLS"; RadSec TCP 2083.
    - Blast-RADIUS CVE-2024-3596 mechanics. `draft-ietf-radext-deprecating-radius` (‑10, still I‑D) and `radiusdtls-bis` (RFC Ed Queue, not yet an RFC) match "still a draft".
    - FreeRADIUS 3.2.11 global `require_message_authenticator = yes` (radiusd.conf.in). NTS RFC 8915 / TCP 4460.
  - CCNA v2.0 §4.1 and §4.7 (DHCP snooping, DAI, storm control, RA guard, port security) match the blueprint.
  - IOS commands are valid.
  - Lab: the `freeradius-server:3.2.11` tag exists. The Ubuntu image symlinks `/etc/raddb` → `/etc/freeradius`, and its entrypoint handles `-X`. clab network 172.20.20.0/24. Bridge `locked` flag semantics match bridge(8). The tc-flower `arp_sip/arp_sha`, `icmpv6 type 134` and `src_port 67` syntax is valid. Interface names and addresses are consistent. The ARP locktime is handled by `sleep 2`. scapy is in the image.
  - Quiz answers and whys are correct. The graded lab spec matches its tests. The Java/Kotlin RFC 2865 §5.2 code is correct and runs.
- **Step 66 (0088):**
  - Facts verified:
    - 5 GHz has 25 US channels. DFS 52–144: 60 s CAC / 10 s move / 30 min. 6 GHz: 59 channels, WPA3/OWE + PMF + H2E only, three 320 MHz channels.
    - 1024-QAM is 10 bits (+25%); 4096-QAM is 12 bits (+20%); BSS colour is 6 bits. 802.11be was published 22 Jul 2025 (IEEE 802.11 WG). 802.11bn is a draft, targeting ~2028.
    - The Wi-Fi 7 SSID rules match Cisco's 9800 migration guide (GCMP-256, AKM 24/25, Enterprise AP must offer GCMP-256, PMF + Beacon Protection, WPA3 v3.4).
    - CAPWAP RFC 5415, 5246/5247.
  - macOS commands (`system_profiler SPAirPortDataType`, `sudo wdutil info`; airport removed in 14.4) are current.
  - The Java compiles. The quiz is correct. CCNA §1.5/§1.6 match.
- **Step 67 (0081):**
  - Facts verified: RFC 9776 is IGMPv3, STD 100, March 2025, obsoletes 3376. Well-known groups, GMI 260 s, querier = lowest IP, DR = highest priority/IP, MAC mapping rules.
  - Lab:
    - The step-67 configs differ from base only by `ip pim`, `ip igmp` and the RP. Costs give r2→LAN-B 20 via r4 and 30 via r3 or r1, as stated.
    - mcjoin v2.12 flags (`-s -i -t`, `S,G`, default port 1234) match its README. `clab tools netem set -t … -n r2` is valid per containerlab docs.
    - FRR show commands exist.
  - The Java runs with exactly the printed output. The quiz is correct.
- **Step 68 (0093):**
  - Downtime per nines, oversubscription arithmetic (3:1 → 6:1, 4:1; fill-ins 2 and 2.4), the /19 summary and the addressing plan all check out: the blocks are aligned and don't overlap.
  - The availability program's output matches exactly. RFC 7938/3021/6164 are cited correctly.
  - The evpn step-68 lab is base + `neighbor FABRIC bfd` only. Under `frr defaults traditional` the hold time is 180 s. One-sided netem still kills BFD both ways.
  - Graded tests are correct. Quiz is correct.
- **Step 69 (0050):**
  - I checked the review questions against Steps 47–67: ExStart/MTU, VRRP tracking, ROV vs leaks (ASPA "still a draft" matches Step 54), RD/RT, EVPN type-2, NAT-T UDP 4500, LLQ, RoCE go-back-N, 6 GHz, RPF and idle NAT state. All are consistent.
  - Overhead program: GRE 1476, VXLAN 1450, WG 1440, ESP 1446/1438. Verified by running it.
  - The step-69 lab really contains the three faults the answer key names (`r4.conf` eth4 not in OSPF; `r3.conf` eth1 hello 2/dead 8; `r4.sh` eth1 MTU 1400). Each router has 3 neighbours once fixed.
- **Step 70 (0051):**
  - Facts verified: B4 (SIGCOMM 2013, near-100% links), Orion NSDI 2021, ONF projects merged into LF (announced 14 Dec 2023), Arista bought Big Switch (2020), Intel ended Tofino (2023).
  - CCNA §5.3 matches. OVS commands and the default `priority=0 actions=NORMAL` flow are correct. secure fail-mode semantics are right. The step-70 scripts are syntactically valid.
  - The Java runs.
- **Step 71 (0052):**
  - Facts verified:
    - AWS /16–/28 range; 5 reserved IPs; resolver at VPC base+2 plus 169.254.169.253 and fd00:ec2::253; AZs within 100 km; public IPv4 charge from Feb 2024 at $0.005/h.
    - /56 per VPC; IPv6 subnets /44–/64 in steps of 4, with first four and last reserved.
  - The Python plan's output matches what the lesson shows. The `vpc-up.sh` policy rules and `unreachable default` tables produce the stated `ip rule` and ping output.
  - The Java runs. The quiz is correct.
- **Glossary:** every `glossary.html#…` anchor used in these 7 lessons exists. The entries for RADIUS, TACACS+, RadSec, NTS, ZTNA, MAB, DAI, DHCP snooping, WPA3, OWE, MLO, CAPWAP, IGMP, IGMP snooping, PIM-SM, RPF check, SSM, Clos, oversubscription, shared fate, blast radius, VPC and AZ agree with the lessons.
