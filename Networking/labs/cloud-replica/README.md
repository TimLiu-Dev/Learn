# cloud-replica: cloud networking without a cloud account

Local stand-ins for the AWS constructs in Steps 70–77. Everything runs inside the OrbStack
Linux VM (`clab`, set up in `labs/README.md` §1–§3). Steps 70–75 are plain Linux network
namespaces, veths, bridges, policy routing and nftables built by shell scripts (run with `sudo`).
Steps 76–77 are small Containerlab topologies with FRR. None of this needs Docker on the Mac
or an AWS account.

Verified against docs 2026-12; not yet run on your Mac. If a step's output differs from the lesson, tell your teacher.

| Step | Lesson | Folder | Build / tear down | What it imitates |
|---|---|---|---|---|
| 70 | 0051 SDN | `step-70/` | `sudo ./ovs-up.sh` / `sudo ./ovs-down.sh` (needs `openvswitch-switch`) | You act as the OpenFlow controller for one OVS bridge |
| 71 | 0052 VPC | `step-71/` | `sudo ./vpc-up.sh` / `sudo ./vpc-down.sh` | One VPC (10.100.0.0/16): public, app and db subnets, per-subnet route tables |
| 72 | 0053 egress | `step-72/` | after step 71: `sudo ./nat-up.sh`; tear down with `step-71/vpc-down.sh` | Internet gateway (1-to-1 NAT) and NAT gateway (PAT) |
| 73 | 0054 SG/NACL | `step-73/` | after steps 71–72: `sudo ./sg-nacl-up.sh`; tear down with `step-71/vpc-down.sh` | Stateful security group vs stateless NACL, in nftables |
| 74 | 0055 peering/TGW | `step-74/` | `sudo ./peering-up.sh`, `sudo ./peer-ac.sh`, `sudo ./tgw-up.sh` / `sudo ./down.sh` | Non-transitive peering; a Transit Gateway with association/propagation tables |
| 75 | 0056 PrivateLink | `step-75/` | `sudo ./privatelink-up.sh` / `sudo ./down.sh` | Interface endpoint with overlapping CIDRs (one-way NAT through "Hyperplane") |
| 76 | 0057 DX + VPN | `step-76/` | `clab deploy -t dxvpn.clab.yml`, `./vpn-latency.sh` / `clab destroy -t dxvpn.clab.yml --cleanup` | TGW route priority (DX over VPN), BFD vs the 90 s hold timer, more-specific trap |
| 77 | 0058 anycast | `step-77/` | `clab deploy -t anycast.clab.yml` / `clab destroy -t anycast.clab.yml --cleanup` | Two PoPs announcing one prefix; drain and prepend |

Conventions:

- Each lesson's hands-on starts with a `cd "$COURSE"` or `cd "$COURSE/labs/cloud-replica/step-NN"`, so its commands work from a fresh VM shell; the paths after it are relative to that directory (`$COURSE` is defined in `labs/README.md`).
- Namespace names (`pub-a`, `app-a`, `vpc-a`, `cons`, …) are listed at the top of each script. Run a command in one with `sudo ip netns exec <name> <command>`.
- Steps 71–73 build on each other; each lesson says which earlier scripts to run first.
- Steps 76–77 follow the Containerlab layout of the shared labs (FRR `containerlab-10.7.1`, network-multitool hosts) but keep their configs in this folder, because they're single-step topologies.
