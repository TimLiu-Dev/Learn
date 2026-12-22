# l2: switching, VLANs, STP, LACP and router-on-a-stick

Three Linux-bridge "switches" in a triangle with a doubled sw1–sw2 link, four hosts in two VLANs, and an FRR router doing inter-VLAN routing over an 802.1Q trunk.

```
  sw1 eth1 ==== eth1 sw2      two parallel links (STP blocks one; LACP can bundle them)
  sw1 eth2 ==== eth2 sw2
  sw1 eth3 ---- eth1 sw3      sw2 eth3 ---- eth2 sw3      (the triangle is an L2 loop)
  sw1 eth4 - h1  VLAN 10  10.0.10.11/24     sw2 eth4 - h2  VLAN 20  10.0.20.12/24
  sw3 eth3 - h3  VLAN 10  10.0.10.13/24     sw3 eth4 - h4  VLAN 20  10.0.20.14/24
  sw1 eth5 - r1 eth1  trunk; r1 eth1.10 = 10.0.10.1/24, eth1.20 = 10.0.20.1/24 (hosts' gateways)
```

| Node | Container | Image |
|---|---|---|
| sw1–sw3, h1–h4 | `clab-l2-sw1` … `clab-l2-h4` | `ghcr.io/srl-labs/network-multitool:v0.10.0` (kind `linux`) |
| r1 | `clab-l2-r1` | `quay.io/frrouting/frr:containerlab-10.7.1` (kind `frr`) |

## base/

- **Switches:** each one is a single VLAN-aware bridge `br0` (`vlan_filtering 1`) with kernel STP on (`stp_state 1`, classic 802.1D).
  - sw1 has bridge priority 4096, so it becomes the root bridge.
  - Trunk ports carry VLANs 10 and 20 tagged, plus VLAN 1 untagged (the native VLAN).
  - Access ports carry one VLAN untagged.
- **Router:** r1 routes between the VLANs. Its VLAN subinterfaces are created in `r1.sh`; their addresses are set in `r1.conf`.
- **Expected:**
  - About 30 s after deploy (STP listening + learning), h1 pings h3 within VLAN 10, through two switches.
  - h1 pings h2 (VLAN 20) through r1.
  - `bridge link show` on sw2 shows one of eth1/eth2 in state `blocking`.
- **Linux STP is 802.1D only.** The kernel has no RSTP, PVST+ or MST. Use Cisco Packet Tracer (free with a Cisco NetAcad account) for IOS RSTP/PVST+ practice.

## Linux ↔ Cisco IOS

| Intent | Linux (this lab) | Cisco IOS |
|---|---|---|
| Access port in VLAN 10 | `bridge vlan add dev eth4 vid 10 pvid untagged` | `switchport mode access` / `switchport access vlan 10` |
| Trunk with VLANs 10, 20 | `bridge vlan add dev eth1 vid 10` (and 20) | `switchport mode trunk` / `switchport trunk allowed vlan 10,20` |
| Show VLAN membership | `bridge vlan show` | `show vlan brief`, `show interfaces trunk` |
| MAC table | `bridge fdb show br br0` | `show mac address-table` |
| STP state | `bridge link show`, `ip -d link show br0` | `show spanning-tree` |
| Make root bridge | `ip link set br0 type bridge priority 4096` | `spanning-tree vlan 1 priority 4096` |
| Subinterface | `ip link add link eth1 name eth1.10 type vlan id 10` | `interface g0/0.10` / `encapsulation dot1Q 10` |

## LACP (for a step-NN/ sw1.sh and sw2.sh)

Kernel bonding docs; `preflight.sh` checks that bonding exists. In the step's script, put eth1/eth2 into `bond0` **instead of** `br0`. Ports must be down before they join a bond.

```sh
ip link add bond0 type bond mode 802.3ad miimon 100 lacp_rate fast
for p in eth1 eth2; do ip link set "$p" down; ip link set "$p" master bond0; done
ip link set bond0 master br0 && ip link set bond0 up
bridge vlan add dev bond0 vid 10 && bridge vlan add dev bond0 vid 20
cat /proc/net/bonding/bond0          # "802.3ad", partner MAC, both members "up"
```

On Cisco IOS the same is `channel-group 1 mode active` on both members, then `show etherchannel summary`.

## Steps that use it

| Step | Lesson | Folder | What it contains |
|---|---|---|---|
| 45 | 0037 switching/CAM | `step-45/` | one flat LAN: plain learning bridges without VLANs (STP still on, sw1 root), hosts in 10.0.0.0/24, r1 unused |
| 46 | 0038 VLANs | `step-46/` | switches as in `base/`; r1 has only its trunk port up, no subinterfaces, so nothing routes between VLANs |
| 47 | 0039 inter-VLAN routing | `step-47/` | same as Step 46: you build r1's subinterfaces yourself (`base/` is the answer key) |
| 48 | 0040 STP and EtherChannel | `base/`, then `step-48/` | Part A uses `base/` STP; `step-48/` bundles the two sw1–sw2 links into an 802.3ad (LACP) `bond0` |
| 65 | 0080 802.1X and L2 defences | `step-65/` | fixed host MACs, FreeRADIUS container on the `clab` network (`radius/`), locked bridge port, hand-built DHCP snooping/DAI/IP source guard/RA guard with `tc` (`l2-guard.sh` is the answer key); see `step-65/README.md` |
