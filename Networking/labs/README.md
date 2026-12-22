# Part 2 hands-on labs

Everything here runs on your Mac (Apple Silicon) inside **OrbStack**. You do the one-time setup in two parts:

- **Step 42** (Linux networking): §1–§2 below. That gets you OrbStack and an Ubuntu Linux machine.
- **Step 43** (Containerlab): §3. That adds Docker and Containerlab inside that machine.

**Status:** written from the primary docs in 2026-12 (containerlab.dev, docs.orbstack.dev, docs.frrouting.org, iproute2/nftables man pages). Not yet run on your Mac. If a command or its output differs, tell your teacher.

## 0 · Where does a command run?

Every command in the course is labelled with one of these three places:

| Label | Where | Prompt looks like | How you get there |
|---|---|---|---|
| **[Mac]** | macOS Terminal | `tl@MacBook ~ %` | open Terminal |
| **[VM]** | the OrbStack Ubuntu machine `clab` | `tl@clab:~$` | `orb -m clab` from the Mac |
| **[node]** | inside one lab container | `r1#` (vtysh) or `bash-5.2#` | `docker exec -it clab-<lab>-<node> vtysh` (or `bash`) from the VM |

`ip netns`, `nft`, `tc`, Docker and Containerlab need a Linux kernel, so they run in the VM, never on the Mac. Your course folder is visible inside the VM **at the same path** (OrbStack shares `/Users`), so you edit files with your Mac editor and run them in the VM.

## 1 · Install OrbStack (Step 42) [Mac]

1. Install OrbStack: `brew install --cask orbstack` (or download it from https://orbstack.dev). Open it once and accept the prompts. It is free for personal use.
2. Create an arm64 Ubuntu 24.04 LTS machine called `clab`:

   ```sh
   orb create ubuntu:noble clab
   orb list                      # clab  running  ubuntu  noble  arm64
   ```

   On Apple Silicon, machines are arm64 by default.
3. Open a shell in it with `orb -m clab`. Inside the machine your user has the same name as on the Mac, and `sudo` needs no password.

## 2 · Prepare the VM for Linux networking (Step 42) [VM]

```sh
uname -m                                  # aarch64
sudo apt-get update
sudo apt-get install -y iproute2 nftables tcpdump iputils-ping traceroute curl ethtool python3
echo 'export COURSE=/Users/$USER/Documents/Learns/Networking' >> ~/.bashrc
source ~/.bashrc && ls "$COURSE/labs"     # you should see this README's folder
sudo bash "$COURSE/labs/preflight.sh"     # checks the kernel features the labs need
```

`preflight.sh` creates a throwaway network namespace and tries each feature: veth, bridge with VLAN filtering, 802.1Q, bonding (LACP), VXLAN, VRF, macvlan (FRR VRRP), WireGuard, GRE, netem, nftables, IPsec XFRM and MPLS. Every line should say `ok`. OrbStack ships its own kernel and doesn't publish its config, so this check is the only way to know. If a line says `MISSING`, tell your teacher which lab needs that feature (see the table in §5).

## 3 · Install Docker + Containerlab (Step 43) [VM]

```sh
export CLAB_ADMINS=true SETUP_SSHD=false
curl -sL https://containerlab.dev/setup | sudo -E bash -s "all"
exit                                       # log out so your new groups apply…
```

The script installs Docker Engine, Containerlab, `make` and `gh` from their official repositories. `CLAB_ADMINS=true` adds you to `clab_admins`, so you can run `clab` without `sudo`. `SETUP_SSHD=false` leaves the VM's SSH settings alone.

```sh
orb -m clab                                # [Mac] …and back in
id | tr ',' '\n' | grep -E 'docker|clab_admins'   # both groups listed
docker run --rm hello-world                # Docker works; image is arm64
clab version                               # 0.83 or newer (it needs the frr kind)
echo 'export CLAB_LABDIR_BASE=$HOME/clab-runs' >> ~/.bashrc && source ~/.bashrc
mkdir -p ~/clab-runs
```

`CLAB_LABDIR_BASE` keeps Containerlab's generated per-lab state (`clab-<lab>/`) on the VM's own disk. Your topology and config files stay in the course folder. This avoids file-ownership and ACL problems on the folder shared from the Mac.

**Two Docker engines.** OrbStack also has a Docker engine of its own that the **Mac's** `docker` command talks to; the Kubernetes labs (`labs/k8s/`) use that one. Containerlab needs Docker running **inside the same Linux machine**, because it moves container interfaces between network namespaces of that kernel. So the Containerlab labs always use the `docker` command **in the VM**. `docker ps` on the Mac won't show Containerlab nodes, and that's expected.

## 4 · Daily use [VM]

```sh
cd "$COURSE/labs/routing"
clab deploy -t routing.clab.yml                  # start (first run pulls images: ~1 min)
clab inspect -t routing.clab.yml                 # table of nodes, images, mgmt IPs
docker exec -it clab-routing-r1 vtysh            # FRR's Cisco-like CLI on router r1
docker exec -it clab-routing-h1 bash             # a shell on host h1
ssh admin@clab-routing-r1                        # same CLI over SSH (FRR containerlab image)
clab destroy -t routing.clab.yml --cleanup       # stop and delete the lab
```

- **Names:** a lab called `routing` with a node `r1` runs as container `clab-routing-r1`. That is also the name of its network namespace on the VM (`sudo ip netns exec clab-routing-r1 tcpdump -nni eth1`) and its hostname in the VM's `/etc/hosts`.
- **Interfaces:** `eth0` in every container is the management network (172.20.20.0/24 by default, used for SSH and gNMI from the VM). Lab links are `eth1`, `eth2`, … (SR Linux names them `e1-1` → `ethernet-1/1`).
- **Per-step configs:** every topology reads its configs from a folder chosen by the `STEP` variable. With no variable it uses `base/`. A lesson that needs a different starting point says, for example:

  ```sh
  STEP=step-49 clab deploy -t routing.clab.yml --reconfigure
  ```

  `--reconfigure` throws away the running lab and its saved configs and starts again from the files in `step-49/`. Without it, a redeploy keeps whatever you saved with `write memory`.
- **Break a link without unplugging it:** `clab tools netem set -t routing.clab.yml -n r1 -i eth3 --loss 100`, then undo it by setting the same link to `--loss 0`. Unlike `ip link set eth3 down`, this keeps the carrier up, so the routing protocol has to notice by itself, which is what BFD is for.
- **Capture into Wireshark on the Mac** [Mac]: `orb -m clab sudo ip netns exec clab-routing-r1 tcpdump -U -nni eth2 -w - | /Applications/Wireshark.app/Contents/MacOS/Wireshark -k -i -`
- **Clean up everything:** `clab destroy --all --cleanup`, then `docker image prune` to reclaim disk.

## 5 · The labs

All images below are multi-arch with a native **arm64** build (checked in the registries' manifests 2026-12). A lab is about 30–60 MB of RAM per FRR or Linux node; SR Linux needs about 1–2 GB per node.

| Lab (folder) | Nodes | Images | What it's for | Steps |
|---|---|---|---|---|
| `routing` | r1–r4 (FRR), sw1 (Linux bridge), h1, h2 | FRR `containerlab-10.7.1`, network-multitool `v0.10.0` | OSPF, IS-IS, BFD, ECMP, FHRP (FRR `vrrpd`), PIM multicast, Containerlab basics, a break-fix review | 43, 49, 50, 51, 67, 69 |
| `l2` | sw1–sw3 (Linux bridges), h1–h4, r1 (FRR router-on-a-stick) | network-multitool, FRR | MAC learning, VLANs/802.1Q, inter-VLAN routing, STP, LACP bonds, 802.1X with FreeRADIUS, L2 attacks and defences | 45, 46, 47, 48, 65 |
| `bgp` | r1–r4 (FRR, AS 65001–65004), h1, h2, rpki (StayRTR) | FRR, network-multitool, `rpki/stayrtr:0811b64a` | eBGP, path selection, policy, hijack + RPKI ROV, route leaks, VRF-lite and MPLS L3VPN (`step-55`, `step-55-vrflite`), the 2021 Facebook withdrawal | 52, 53, 54, 55, 90 |
| `evpn` | spine1–2, leaf1–4 (FRR), h1–h4 | FRR, network-multitool | eBGP unnumbered underlay (RFC 7938), static VXLAN, EVPN-VXLAN with symmetric IRB and anycast gateway (multihoming is taught, not built), VXLAN capture, tc incast/ECN demo, BFD and gray failure | 56, 57, 62, 68, 93 |
| `wan` | branch, cloud (FRR + WireGuard/nftables/strongSwan), inet (the Internet), bh1, ch1 | `neteng/frr-edge:10.7.1` (built locally from `wan/image/`), FRR, network-multitool | WireGuard/IPsec VPNs, nftables stateful firewall, netem impairment, QoS, MTU black holes, failover over real tunnels | 58, 59, 60, 61, 91, 93 |
| `auto` | srl1, srl2 (Nokia SR Linux), frr1 | `ghcr.io/nokia/srlinux:26.7.2`, FRR | SNMP/syslog, gNMI streaming into Prometheus/Grafana, NETCONF, JSON-RPC, Netmiko/NAPALM/Nornir, Ansible, GitOps checks, canary-rollout drill | 63, 64, 86, 87, 88, 89, 92 |
| `cloud-replica` | netns scripts (Steps 70–75: Linux namespaces, OVS, nftables) + small Containerlab FRR topologies (Steps 76–77: `dxvpn.clab.yml`, `anycast.clab.yml`) | FRR, network-multitool | SDN, VPC, IGW/NAT, security groups/NACLs, peering/TGW, PrivateLink, Direct Connect + VPN, anycast PoPs | 70–77 |
| `k8s` | kind clusters on OrbStack's Mac-side Docker | see `k8s/README.md` | Kubernetes networking | 79–84 |

Kernel features by lab (from `preflight.sh`): `l2` needs bridge, 802.1Q and bonding; `routing` needs macvlan for VRRP and IPv4 multicast routing (`CONFIG_IP_MROUTE`) for PIM in Step 67; `evpn` needs VXLAN (and VRF for L3VNIs); `wan` needs WireGuard, netem, nftables and XFRM (for strongSwan); `bgp` needs VRF for Step 55, plus kernel MPLS (`mpls_router` and `mpls_iptunnel` modules) for its MPLS L3VPN variant.

### Why these images

- **FRR, kind `frr`.** Containerlab's `frr` kind writes FRR's `daemons` and `vtysh.conf` files for you and takes the node's `frr.conf` from `startup-config:`. It needs the `quay.io/frrouting/frr:containerlab-<version>` images, which add SSH (`ssh admin@<node>` lands in vtysh). 10.7.1 is the first and newest such tag (Oct 2026). Plain `10.x` tags work only with the `linux` kind and have no SSH. The FRR image strips the management default route on purpose, so lab routers carry only the routes your configuration produces.
- **network-multitool** (`ghcr.io/srl-labs/network-multitool`) for hosts and Linux-bridge switches: it ships iproute2 (`ip`, `bridge`, `tc`), tcpdump, tshark, iperf3, mtr, scapy, lldpd, bonding tools, WireGuard tools, `mcjoin` (multicast) and `radtest` (FreeRADIUS 3.0.27 from Alpine; Step 65 runs the 3.2.11 image's `radtest`/`radclient` instead, because 3.0.27 always adds Message-Authenticator). It has no nftables; nftables lives in the `wan` edge image.
- **SR Linux for automation.** It is the best-supported **free, arm64-native** network OS with every modern management interface enabled out of the box:
  - SSH CLI: Netmiko device type `nokia_srl`.
  - NETCONF on port 830: ncclient. NETCONF is on by default since 24.7.1.
  - gNMI on 57400 (TLS), plus 57401 without TLS added by Containerlab: gnmic and pygnmi.
  - JSON-RPC: the Ansible `nokia.srlinux` collection.
  - Containerlab's own docs still label the arm64 image "preview" (not fully qualified), so treat odd behaviour as a possible image issue. The image is free to pull with no account.
  - FRR has no NETCONF/gNMI server and no Netmiko or NAPALM driver, so it's the wrong first automation target.
  - Arista cEOS needs an Arista account to download. Its arm64 build appeared in 2025 as an early-field-trial image. Cisco IOL/XRd are x86-only here: they run under Rosetta, or not at all.
- **StayRTR** serves a local list of ROAs (`bgp/rpki/vrps.json`) over the RTR protocol. That gives you offline, deterministic RPKI route-origin validation instead of depending on the live global RPKI.

## 6 · For lesson authors: adding a step

Each lab folder has the same layout:

```
labs/<lab>/
  <lab>.clab.yml      the topology. Never copy it per step.
  README.md           addressing plan, what base/ does, which Steps use it
  base/               the default configs (deployed when STEP is unset)
  step-NN/            your step's configs (Step NN from scripts/lesson-order.txt)
```

- `step-NN/` must contain **the same file names as `base/`**: `<node>.conf` (FRR `frr.conf`), `<node>.cli` (SR Linux) and `<node>.sh` (run once at deploy inside every node that has `exec`). Start with `cp -r base step-NN` and edit only what the step changes.
- Each step folder is mounted read-only at `/lab` inside the nodes, and the topology runs `bash /lab/<node>.sh` there. Put Linux-side plumbing in that script: bridges, VLAN subinterfaces, VXLAN, WireGuard, nftables and macvlans. Routing config goes in `<node>.conf`.
- Never write to the step folder from a node; it's read-only.
- In lessons, write commands with their place label and the real container name, e.g. **[VM]** `docker exec -it clab-routing-r1 vtysh -c 'show ip ospf neighbor'`.

## 7 · Troubleshooting

| Symptom | Likely cause and fix |
|---|---|
| `permission denied` from `clab` or `docker` | Your shell predates the group change. `exit`, then `orb -m clab` again. As a stopgap use `sudo -E clab …`; `-E` keeps `STEP` and `CLAB_LABDIR_BASE`. |
| `no matching manifest for linux/arm64` | That image has no arm64 build. Every image in §5 does. Don't add `--platform linux/amd64` unless your teacher says so: x86 NOS images under Rosetta are slow and often fail. |
| Image pull is slow or times out | First pulls are about 50–700 MB per image. Retry; `docker pull <image>` in the VM shows progress. |
| `clab deploy` says the lab already exists | `clab destroy -t <file> --cleanup`, or redeploy with `--reconfigure`. |
| A node's interfaces have no IPs | Its `/lab/<node>.sh` failed. Containerlab prints the output of each `exec:` command in the `clab deploy` output, not in `docker logs`. Rerun the script by hand to see the error: `docker exec clab-<lab>-<node> bash /lab/<node>.sh`. |
| FRR config didn't apply | Check `docker exec clab-<lab>-<node> vtysh -c 'show running-config'`. If you changed `step-NN/<node>.conf`, redeploy with `--reconfigure`. |
| Pings fail for the first ~30 s in `l2` | That's STP: ports spend 15 s listening and 15 s learning before they forward. |
| BGP unnumbered sessions stuck in `Idle` (evpn) | The interfaces need IPv6 link-local addresses: `docker exec clab-evpn-leaf1 ip -6 addr show dev eth1`. |
| `preflight.sh` shows `MISSING` | The OrbStack kernel lacks that feature. Tell your teacher which line; there is usually a user-space fallback (e.g. `wireguard-go`). |
