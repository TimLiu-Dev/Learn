# Capstone 2: runbook and post-mortem (copy this file into your capstone repo and fill it in)

## 1. Design summary (half a page)
- Diagram: sites, ASNs, links, tunnels, interconnects, which path is primary in each direction.
- Addressing plan (no overlaps): DC 10.10.0.0/16, branch 10.1.0.0/24, VPC 10.2.0.0/24, link nets 169.254.x.
- Failure detection per link: protocol, timers, worst-case detection time (RFC 5880: remote detect-mult x max(local required-min-rx, remote desired-min-tx)).
- MTU plan: fabric MTU, host MTU, tunnel MTU, where MSS is clamped and why.

## 2. Runbook entries (one per failure you tested)
For each: **symptom** (what alarms/users see) · **check** (exact commands) · **expected healthy output** · **action** · **rollback** · **who to page**.
- Tunnel A down
- Tunnel A gray (loss/latency; BFD up, or flapping briefly)
- Tunnel A flapping
- Primary interconnect (dci4) down
- Spine failure

## 3. Chaos results
| Test | Measured outage (ms) | SLO | Pass? | Log file |
|---|---|---|---|---|

## 4. Post-mortem of the gray failure (blameless format)
- Summary (3 sentences) · Impact (what, how long, how measured) · Timeline (UTC) · Detection: why BFD did/didn't fire · Root cause and contributing factors · What went well / badly · Action items (owner, date, type: detect / mitigate / prevent).

## 5. What you'd change for production
- e.g. what the lab can't show: real cloud failover timers (IKE DPD, BGP hold times), separate firewalls per tunnel/AZ, out-of-band access, monitoring and alerting.
