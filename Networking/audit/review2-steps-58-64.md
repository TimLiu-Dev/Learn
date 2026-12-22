# Independent review, Part 2, Steps 58–64

Reviewer: independent pass, 2026-12-22. Range: Step 58 (0045), 59 (0046), 60 (0089), 61 (0048), 62 (0091), 63 (0049), 64 (0092).
Labs: `labs/wan/` (base, image, step-58 to step-61), `labs/evpn/base` as used by Step 62, `labs/auto/` (base, step-64; Step 63 uses `base/`, there is no `step-63/`).

## Summary

| Step | Lesson | Verdict | P1 | P2 | P3 |
|---|---|---|---|---|---|
| 58 | 0045 Perimeter firewalls | Ready | 0 | 0 | 1 |
| 59 | 0046 Enterprise VPNs | Needs fixes | 1 | 2 | 0 |
| 60 | 0089 NGFW, IDS/IPS, SD-WAN | Needs fixes | 1 | 0 | 1 |
| 61 | 0048 QoS | Ready (minor) | 0 | 0 | 2 |
| 62 | 0091 AI/ML fabrics | Ready | 0 | 0 | 0 |
| 63 | 0049 Telemetry | Ready (minor) | 0 | 0 | 1 |
| 64 | 0092 Observability | Ready (minor) | 0 | 0 | 1 |
| **Total** | | | **2** | **2** | **6** |

Uncertain: 4 (listed separately).

## Findings

| ID | Sev | Step/file:line | Problem | Evidence | Suggested fix |
|---|---|---|---|---|---|
| R2-58-01 | P1 | Step 60, `lessons/0089-ngfw-ids-ips-and-sdwan.html:122` | `sleep 2; sudo kill %1` does not stop the capture. `%1` is a shell job spec, and only the shell's built-in `kill` understands it. `sudo` runs the external `/usr/bin/kill`, which rejects `%1`. tcpdump keeps running in the background, and because `tcpdump -w` buffers its output, `tls.pcap` can be empty or cut short when Suricata reads it in step 3. | Reproduced: `bash -c 'sleep 5 & env kill %1'` → `kill: illegal process id: %1`, rc=2, and the job is still running. A built-in `kill %1` works. procps `kill` on Ubuntu rejects job specs in the same way. | Use the built-in kill without sudo (`kill %1`; sudo passes the SIGTERM on to tcpdump), or `sudo pkill -INT -x tcpdump`. Also add `-U` (packet-buffered) to the tcpdump command so the file is flushed. |
| R2-58-02 | P1 | Step 59, `lessons/0046-enterprise-vpns.html:220-230` (steps 7–8); `labs/wan/step-59/branch-swanctl.conf` | Step 8 says the tunnel "comes back by itself (`dpd_action = restart`)". That will often not happen. After DPD declares the peer dead, `restart` makes **one** re-establish attempt, because swanctl's `keyingtries` defaults to 1. With the lab's `retransmit_timeout=2.0` and `retransmit_tries=3`, that attempt gives up about 24 s later. Nothing re-initiates after that: no trap policy (`start_action = start`), and the cloud uses `dpd_action = clear`. Rough timeline: netem at T0, DPD sent at T0+10–20 s, peer declared dead at T0+34–44 s, restart attempt gives up at about T0+58–68 s. The learner runs `sleep 45`, reads the log and the route, then clears netem, very likely after that point. Then `sleep 20; swanctl --list-sas` shows no new IKE SA and the pings stay dead. | docs.strongswan.org swanctl.conf: `keyingtries` default `1`, "Number of retransmission sequences to perform during initial connect… A value of 0 initiates a new sequence until the connection establishes". `dpd_action = restart` "immediately tries to re-negotiate the CHILD_SA under a fresh IKE_SA" (a single try). Retransmit arithmetic: 2 + 3.6 + 6.48 + 11.66 ≈ 23.7 s (the lab's own strongswan.conf comment says ~24 s). | Add `keyingtries = 0` to the branch connection, so it keeps retrying until the path returns, and say so in the step-8 text. An alternative is `dpd_action = trap` plus `start_action = trap`, but that changes the narrative. |
| R2-58-03 | P2 | Step 59, `0046:40`, `0046:103`, `0046:225` | Wrong cross-reference. The lesson says the black-holing static route is fixed "with BGP and BFD in Step 76" and "Step 76 solves this with BGP and BFD over both tunnels". Step 76 (0057) uses a different lab (`labs/cloud-replica/step-76`, plain links, "The VPN is a plain link here"), with BFD on the DX link only. BGP + BFD over the two `wan` tunnels is built in Step 93 (`labs/wan/step-93/solution/branch.conf`: "eBGP … over both WireGuard tunnels, with BFD"). | `lessons/0057-hybrid-cloud-interconnect.html:155`; `labs/wan/step-93/solution/branch.conf:2,61-67`. | Say: "Step 76 shows BGP + BFD failover between DX and VPN; in Step 93 you add eBGP + BFD over both of these tunnels." |
| R2-58-04 | P2 | Step 59, `0046:50` | "the receiver keeps a sliding window (64 packets or more)". RFC 4303 §3.4.3 requires support for a minimum window of 32 packets and recommends 64 as the default. Linux with strongSwan, the lab's own stack, defaults to `replay_window = 32`. A learner would carry away a wrong minimum. The Java lab's fixed 64 window is fine as an exercise. | RFC 4303 §3.4.3: "a minimum window size of 32 packets MUST be supported … a window size of 64 is preferred and SHOULD be employed as the default". strongswan.conf `charon.replay_window` default 32. | "(at least 32 packets; 64 is the recommended default, and strongSwan uses 32 unless configured)". |
| R2-58-05 | P3 | Step 58, `labs/wan/step-61/branch.conf:6` | The IOS-equivalent comment says `ip route 10.2.0.0 255.255.0.0 …`, a /16. Every other step's copy says `255.255.255.0` for 10.2.0.0/24. | `diff labs/wan/step-58/branch.conf labs/wan/step-61/branch.conf` | Change to `255.255.255.0`. |
| R2-58-06 | P3 | Step 61, `0048:262` (recall prompt) | "why EF marking alone did nothing in step 3 of the lab". Step 3 is the capture step. The step where EF-marked pings still sit behind the bloated FIFO is step 5, "(a) Bufferbloat". | Lab step list, `0048` lines ~205–250. | "in step 5 of the lab". |
| R2-58-07 | P3 | Step 60, `0089:43` (table) and recall keypoints | "It must fail open … or a crash cuts the network" is overstated. Fail-open vs fail-closed is a policy choice. High-security sites deliberately run IPS fail-closed, trading availability for never passing uninspected traffic. | Vendor docs present both options (e.g. Cisco Secure Firewall "Fail Open/Fail Safe" settings). | "usually fails open (bypass) so a crash doesn't cut the network; high-security sites may choose fail-closed". |
| R2-58-08 | P3 | Step 64, `0092:281` | The Java example's "Example output of curl" omits the `# HELP` lines that `exposition()` actually prints (`# HELP probe_total …`, `# HELP probe_rtt_seconds …`). The Kotlin version prints no HELP lines, so the two tabs differ too. | Code at `0092` ~263–266 appends `# HELP …` before each `# TYPE`; compiled with `javac -Xlint:all` (OK, not run, because it starts a server). | Add the two HELP lines to the sample output, or drop them from the Java code to match the Kotlin. |
| R2-58-09 | P3 | Step 63, `0049:124,207,247` | YANG is used ("encoded according to YANG models", "supported YANG models") with only a glossary link. YANG is taught in Step 86. There is no forward reference. | `scripts/lesson-order.txt`: Step 86 = 0082 NetDevOps: YANG… | Add "(YANG, the data-modelling language you'll study in Step 86)". |
| R2-58-10 | P3 | `reference/glossary.html#mtu-black-hole` | The glossary tags the term "Step 59", but it is first linked and used in Step 58 (0045:105). | `grep -A2 'id="mtu-black-hole"' reference/glossary.html` | Tag it "Step 58" (or leave it if tags mean "main treatment"). |

## Uncertain items (not counted above)

1. **Step 61 step 4 baseline** ("RTTs of a few milliseconds at most" with no qdisc while iperf3 runs through WireGuard): WireGuard's internal per-peer staging and encryption queues can add tens of ms when encryption is CPU-bound in a VM. This needs a real run to confirm.
2. **Step 64 metric names**: the lesson and dashboard expect `gnmic_interface_statistics_in_octets`, etc. With `encoding: json_ietf`, gnmic may carry YANG module prefixes (`srl_nokia-interfaces:`) into names in some versions. I couldn't confirm the exact names for gnmic 0.50 with SR Linux 26.7 without running it. Lesson step 4 lists the names, so a mismatch would show up early.
3. **Step 59 step 7 log timing**: with `dpd_delay 10s`, DPD can start up to ~20 s after netem is applied, so "giving up after 3 retransmits" may only just appear in `charon.log` after `sleep 45`. This is borderline, not wrong.
4. **SR Linux SNMP by default (Steps 63/64)**: I couldn't confirm against the 26.7.2 image that Containerlab's default config enables SNMPv2c `public`. Both lessons already hedge this and give a fallback.

## Checked and found correct (one line per lesson)

- **Step 58 / 0045**:
  - ACL number ranges, wildcard masks, placement rules, IOS ZBFW/ASA commands.
  - conntrack states and Linux defaults: SYN_SENT 120 s, ESTABLISHED 432000 s, TIME_WAIT 120 s, UDP 30/120 s, ICMP 30 s.
  - pf `tcp.established` 86400 s, `tcp.closing` 900 s; macOS socketfilterfw; RFC 4890 / BCP 38.
  - CCNA v2.0 §4.6 badge matches the official PDF.
  - All 5 quiz answers and why-texts; 11/11 graded tests match the spec; AclMatch output reproduced exactly.
  - `step-58` nft syntax (`ct state new tcp flags & (fin|syn|rst|ack) != syn`, `reject with icmpx type admin-prohibited`, `trace_pre` raw chain) and step expectations, including counters, reject → "No route to host", and stateless loss.
  - Interface/IP consistency across clab.yml, FRR confs and shell scripts.
  - Image tags exist: `quay.io/frrouting/frr:containerlab-10.7.1` (Alpine 3.22.5, arm64), `ghcr.io/srl-labs/network-multitool:v0.10.0` (has iperf3, iputils, tcpdump, procps). Alpine 3.22 packages: strongswan 5.9.14, nftables 1.1.3, conntrack-tools 1.4.8, iperf3 3.19.1.
- **Step 59 / 0046**:
  - ESP/AH protocol numbers; ESP tunnel overhead 54–57 (+8 NAT-T); WireGuard 60/80 + padding.
  - TunnelOverhead output reproduced exactly (1446/1438/1440).
  - IKEv2 exchanges (RFC 7296 §1.2–1.4), PFS on first rekey, NAT-T (RFC 3948).
  - RFC 9242/9370; draft-ietf-ipsecme-ikev2-mlkem is in "RFC Ed Queue" (datatracker, rev 09); strongSwan 6 `ke1_mlkem768` syntax.
  - WireGuard facts; CCNA §4.5 badge; all 6 quiz answers; 12/12 anti-replay tests.
  - swanctl/strongswan.conf syntax, including connection-level `if_id_in/out`; Alpine charon path `/usr/lib/strongswan/charon` (pkgs.alpinelinux.org); XFRM-interface commands; cloud.nft IKE/ESP rules.
  - Retransmit arithmetic; DF-ping MTU numbers (1372/1373 → 1400).
- **Step 60 / 0089**:
  - ECH = RFC 9849 (March 2026, rfc-editor.org); QUIC Initial keys (RFC 9001 §5.2); JA4 format/licensing; Chrome 110 shuffle.
  - MEF 70.2 (Oct 2023) / Mplify / MEF 117.1 (June 2025).
  - `jasonish/suricata:8.0.9` exists. Its entrypoint runs Suricata as root without `--cap-add`, so `/work/out` is writable.
  - Suricata 8 `ja3-/ja4-fingerprints` keys, `tls.sni … endswith`, and `ja4.hash` rule syntax.
  - Fingerprints output reproduced exactly; 8/8 SD-WAN tests match the spec; all 5 quiz answers.
  - step-60 fwmark/`ip rule`/table-100 logic; `sla-steer.sh` parses both busybox and iputils ping; brownout RTT expectations (80 ms → <1 ms, because the replies return on A); rp_filter=2.
- **Step 61 / 0048**:
  - DSCP/TOS math, AFxy = 8x + 2y, RFC 4594 classes, RFC 8622 LE; ECN codepoints; CoDel 5 ms / 100 ms; PIE / DOCSIS 3.1; L4S RFCs 9330–9332.
  - WireGuard outer TOS 0 with only ECN copied; LLQ policing; HQoS IOS config; macOS `ping -z` / `-Q`.
  - CCNA v2.0 has no QoS objective (confirmed in the PDF).
  - Dscp output reproduced; 7/7 token-bucket tests hand-traced; all 5 quiz answers.
  - `step-61` HTB/u32 (`dsfield 0xb8 0xfc`), fq_codel, bufferbloat sizing (1000 × 1420 B ≈ 1.1 s at 10 Mbit/s), trust-boundary nft rules.
- **Step 62 / 0091**:
  - Ring all-reduce and busbw formulas and all three pen-and-paper answers.
  - 8!/8⁸ ≈ 0.24%, and EcmpCollisions output reproduced.
  - RoCEv2 UDP 4791 and UET UDP 4793 (IANA registry).
  - UEC dates 1.0 11 Jun 2025 … 1.1 12 Oct 2026 (ultraethernet.org); PFC/ETS standard numbers.
  - DCQCN / Microsoft 2016 / Meta 2024 claims; DGX H100 8 × 400G.
  - 11/11 simulator tests hand-traced; all 6 quiz answers.
  - `evpn` lab addressing, interfaces and VTEP IPs. The stock FRR image contains `/sbin/tc`, full iproute2 and bash (checked in the layer's apk db); the tc commands are valid.
- **Step 63 / 0049**:
  - Syslog severities, PRI math, RFC 5424/5425; Counter32/64 wrap times; RFC 2863 20 Mb/s rule.
  - SNMPv3 levels and RFC 3826/7860. The AES-256 draft is draft-blumenthal-aes-usm-04, Nov 2002 (datatracker).
  - IPFIX 4739 / sFlow 6343 / NetFlow v9 RFC 3954; gNMI modes; IOS snmp/FNF syntax.
  - CCNA v2.0 §5.4 and §5.6 badges match the PDF.
  - SyslogDecode output reproduced; 10/10 counter tests; all 5 quiz answers.
  - auto-lab addressing (srl2 e1-2 10.0.23.0 ↔ frr1 eth1 10.0.23.1) and the ~620 kB/10 s estimate.
  - `ghcr.io/nokia/srlinux:26.7.2` exists with an arm64 build.
- **Step 64 / 0092**:
  - Prometheus model and PromQL rules; native histograms stable in 3.8 with `scrape_native_histograms` (3.8.0 release announcement).
  - Error budget 43.2 min; burn rate 14.4 × 1 h = 2%; OTLP 4317/4318; OTel receiver stability levels; IOS XE dial-out config.
  - Image tags exist with arm64: `prom/prometheus:v3.17.0`, `grafana/grafana:13.4.0`, `prom/snmp-exporter:v0.31.0`, `ghcr.io/openconfig/gnmic:0.50.0`.
  - compose/prometheus/alerts/gnmic/Grafana provisioning are consistent with each other (job names, `if_mib` / `public_v2`, relabeling, datasource uid `prom`, dashboard path); step-64 router configs are identical to base.
  - 11/11 PromQL tests hand-checked; all 5 quiz answers; TinyExporter compiles.

Also run: `python3 scripts/validate_labs.py` (all 7 lessons pass), `scripts/audit_course.py` and `scripts/check_starters.py` (no output for this range), `bash -n` on every lab script in scope (clean). YAML files were not machine-parsed because PyYAML isn't installed; I reviewed them by eye.
