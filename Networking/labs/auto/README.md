# auto: automation targets (Nokia SR Linux + FRR)

```
  srl1 e1-1 (ethernet-1/1) --- e1-1 srl2        10.0.12.0/31  (srl1 .0, srl2 .1)
  srl2 e1-2 (ethernet-1/2) --- eth1 frr1        10.0.23.0/31  (srl2 .0, frr1 .1)
  loopbacks: srl1 system0 10.255.0.1/32, srl2 system0 10.255.0.2/32, frr1 lo 10.255.0.3/32
```

| Node | Container | Image | Management |
|---|---|---|---|
| srl1, srl2 | `clab-auto-srl1`, `-srl2` | `ghcr.io/nokia/srlinux:26.7.2` (kind `nokia_srlinux`, default type `ixr-d2l`) | user `admin`, password `NokiaSrl1!`: SSH CLI :22, NETCONF :830, gNMI :57400 (TLS) and :57401 (plain, added by Containerlab), JSON-RPC :80/:443, SNMPv2 `public` |
| frr1 | `clab-auto-frr1` | `quay.io/frrouting/frr:containerlab-10.7.1` (kind `frr`) | `ssh admin@clab-auto-frr1` (vtysh), password `admin` |

Each SR Linux node needs about 1–2 GB of RAM, and both boot in about a minute. Wait until `clab inspect -t auto.clab.yml` shows them `running`, then give them another 30 s before connecting.

**Why SR Linux** (see `../README.md` §5): it's free, arm64-native and has every modern management API. Containerlab's docs still call the arm64 build a "preview". Your automation code runs **in the VM** and reaches the nodes over the management network by name (`clab-auto-srl1`).

## Which library talks to which node

| Tool | srl1/srl2 | frr1 |
|---|---|---|
| Netmiko (SSH CLI) | `device_type="nokia_srl"` | no FRR driver; in the lab use `docker exec clab-auto-frr1 vtysh -c '…'` (on real FRR servers: Netmiko `linux` + vtysh) |
| ncclient (NETCONF) | port 830 | — (FRR has no NETCONF server) |
| gnmic / pygnmi (gNMI) | 57400 with `--skip-verify`, or 57401 `--insecure` | — |
| NAPALM | community `napalm-srlinux` driver (JSON-RPC) | — (no driver) |
| Ansible | `nokia.srlinux` collection (`ansible_connection: ansible.netcommon.httpapi`, JSON-RPC) | not managed by Ansible here: frr1's BGP comes from `step-88/frr1.conf` |

## base/

Interfaces and loopbacks have addresses; there's no routing protocol. The automation steps push the rest: BGP between srl1, srl2 and frr1, descriptions, and so on. SR Linux files (`*.cli`) are partial configs in CLI `set` form. Containerlab applies them on top of the factory config at boot. Capture your own with `info flat`.

## Smoke tests [VM] (tools installed by the automation steps)

```sh
bash -c "$(curl -sL https://get-gnmic.openconfig.net)"            # gnmic installer (gnmic docs)
gnmic -a clab-auto-srl1:57400 -u admin -p 'NokiaSrl1!' --skip-verify -e json_ietf \
  get --path '/interface[name=ethernet-1/1]/oper-state'
ssh admin@clab-auto-srl1                                            # SR Linux CLI: show interface brief
```

```python
# run in the VM, in a virtual environment with netmiko installed (Step 87 sets one up)
from netmiko import ConnectHandler
with ConnectHandler(device_type="nokia_srl", host="clab-auto-srl1",
                    username="admin", password="NokiaSrl1!") as c:
    print(c.send_command("show interface brief"))
```

## Steps that use it

| Step | Lesson | Folder: what it contains |
|---|---|---|
| 63 | 0049 telemetry | `base/`: SNMP and syslog from SR Linux, gNMI subscriptions with gnmic |
| 64 | 0092 observability | `step-64/`: the base configs plus an observability stack run with `docker compose` next to the lab (`compose.yaml`: gnmic → Prometheus, snmp_exporter, Grafana; `prometheus.yml`, `alerts.yml`, `gnmic.yaml`, `grafana/`) |
| 86 | 0082 YANG/NETCONF/gNMI | `step-86/`: base configs plus explicit NETCONF setup (server on 830, AAA role `netconf-lab`, user `ncadmin`) and `nc_desc.py` (ncclient); see `step-86/README.md` |
| 87 | 0083 Python | `step-87/`: Netmiko, NAPALM and Nornir scripts, Nornir inventory, `requirements.txt`; see `step-87/README.md` |
| 88 | 0084 Ansible | `step-88/`: playbooks (`commands.yml`, `site.yml`), inventory and vars for the `nokia.srlinux` collection; frr1 already runs eBGP to srl2 (`frr1.conf`) |
| 89 | 0085 Terraform/GitOps | `step-89/`: runs on the Mac, no lab nodes: a VPC module with `tofu test` tests against a mocked provider (`vpc-module/`) and a Java plan gate (`plan-guard/`); see `step-89/README.md` |
| 92 | 0086 Outage autopsy 3 | `step-92/`: Step 88's end state (eBGP srl1–srl2–frr1) and `canary.yml`: canary rollout, health gate and dead-man timer; see `step-92/README.md` |
