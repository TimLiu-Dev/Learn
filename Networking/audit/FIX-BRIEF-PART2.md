# Fix brief: Part 2 (Steps 42–94)

Read `audit/FIX-BRIEF.md` first: every rule there applies. This file adds the Part 2 rules and overrides it where they differ.

## Order and labels
- Learner order is `scripts/lesson-order.txt` (line N = Step N) and the readable table `audit/lesson-order.md`.
- Part 2 is Steps 42–94. Five **new** sessions exist in the order:
  - 0090 MPLS L3VPN, VRFs & route policy (Step 55)
  - 0091 AI/ML DC fabrics (Step 62)
  - 0092 Observability (Step 64)
  - 0093 Network design (Step 68)
  - 0094 Gateway API & NetworkPolicy (Step 82)
- Use the new Step numbers in prose cross-references.
- Breadcrumb: `Networking · Part 2 — Senior Network Engineer · Step N`. `<title>`: `Step N · Title`.
- **Leave `<nav class="lesson-nav">` hrefs alone.** Nav is regenerated from the order file at the end. New lessons need a `<nav class="lesson-nav">` with prev/next placeholders copied from a neighbour.

## Hands-on: real labs instead of reading vendor show-output
- The learner's Mac has **no Docker/OrbStack yet**. They install OrbStack (Ubuntu machine `clab`) at Step 42, then Docker and Containerlab inside it at Step 43 (see `labs/README.md`).
  - Write every lab from primary docs (containerlab.dev, docs.frrouting.org, kernel/iproute2 man pages, vendor docs).
  - Label each lab section with a small note: `Verified against docs 2026-12; not yet run on your Mac — tell your teacher if any step's output differs.`
  - Never claim a lab was run.
- Use the shared topologies in `labs/` (see `labs/README.md` once it exists). Prefer an existing topology plus per-step startup configs under `labs/<topology>/step-NN/` over new topologies. Lab node names follow the topology; containers are `clab-<lab name>-<node>`. Commands run inside the OrbStack Linux VM.
- **Keep Cisco IOS equivalents** next to FRR commands. CCNA tests IOS CLI; FRR's vtysh is IOS-like.
  - Format: a small two-column table or "On Cisco IOS:" line.
  - Mention Cisco Packet Tracer (free with a Cisco NetAcad account) once, in the first switching lesson, for IOS practice.
- Each lesson keeps its graded Java lab (code-practice widget, LabRunner). Automation lessons add real Python/Ansible/Terraform steps the learner runs in the VM, with expected output.

## Certification mapping
Where a lesson covers CCNA 200-301 v2.0 topics, add a meta badge: `<span class="badge interview">CCNA v2.0 §N.N</span>`. Section numbers come from the blueprint PDF: https://learningcontent.cisco.com/documents/marketing/exam-topics/200-301_CCNA_v2.0_Exam_Topics_PDF.pdf. Verify; don't guess.

## New sessions (if your group has one)
- Copy the structure and widget markup of a strong fixed lesson (e.g. `lessons/0030-crypto-foundations.html` or `lessons/0069-project-raw-socket-http-server-2.html`):
  - why-first opening and one clear win
  - concept sections with citations
  - hands-on lab, fill-in, quiz (4–6 questions), free recall
  - graded Java lab with a `SUMMARY:x/y` harness (solution passes, starter fails)
  - code example tabs, primary source, "Ask your teacher" box
- Realistic time; link 2–3 glossary terms (`../reference/glossary.html#id`).
- Filename exactly as listed in `scripts/lesson-order.txt`.
- **Glossary:** if your lessons introduce terms missing from `reference/glossary.html` (or tagged to the wrong Step), list them in your report with one-line definitions. Don't edit the glossary.

## Report additions
- New lessons created (file, title, one-line description, CCNA sections).
- `labs/` files added.
- Glossary additions or corrections.
- Index and CURRICULUM descriptions.

## Shared topologies (built 2026-12-21, read each `labs/<lab>/README.md`)
- **Naming and switching:**
  - Containers are `clab-<lab>-<node>`.
  - Each lab reads `base/` by default. `STEP=step-NN clab deploy -t <lab>.clab.yml --reconfigure` switches to `labs/<lab>/step-NN/`, which holds `<node>.conf` (FRR) or `.cli` (SR Linux) plus `<node>.sh`, mounted at `/lab`.
- **Images:** FRR is `quay.io/frrouting/frr:containerlab-10.7.1` (kind `frr`). Hosts and Linux switches are `ghcr.io/srl-labs/network-multitool:v0.10.0`.

| Lab | Nodes | base/ | Steps |
|---|---|---|---|
| `routing` | r1–r4, sw1 (bridge), h1, h2 | OSPF area 0, ECMP; 10.0.10.1 free for VRRP | 43, 49, 50, 51, 67, 69 |
| `l2` | sw1–sw3 (VLAN-aware bridges, STP, sw1 root), h1–h4, r1 (router-on-a-stick) | VLANs 10/20; LACP snippet | 45–48, 65 |
| `bgp` | r1–r4 (AS 65001–65004), h1, h2, rpki (StayRTR) | plain eBGP; local ROAs | 52–55 |
| `evpn` | spine1–2 (AS 65000), leaf1–4 (AS 65001–65004), h1–h4 | eBGP unnumbered underlay, L2VNI 100 | 56, 57, 62, 68, 93 |
| `wan` | branch, cloud, inet, bh1, ch1 | two WireGuard tunnels, nftables on cloud, netem | 58–61, 91, 93 |
| `auto` | srl1, srl2 (SR Linux 26.7.2, arm64 preview), frr1 | addresses only | 63, 64, 86–89 |

- **Gotchas:**
  - `bgp` r1 uses the `linux` kind (bgpd `-M rpki`), so `write memory` fails there; copy `show running-config` into the step file.
  - `wan` needs a one-time `docker build -t neteng/frr-edge:10.7.1 "$COURSE/labs/wan/image"`.
  - strongSwan is not configured yet; it's yours if your lesson needs it.
  - OrbStack kernel features (VXLAN, VRF, bonding, WireGuard, netem, XFRM, MPLS) are checked by `labs/preflight.sh`. Say so where your lab depends on one.
