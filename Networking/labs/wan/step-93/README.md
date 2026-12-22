# wan / step-93: Capstone 2 (hybrid fabric), the WAN and cloud-edge half

Used by Step 93 (`lessons/0087-capstone-hybrid-network-fabric.html`) together with `labs/evpn/step-93/`.

```
 bh1 -- branch AS65010 ==wg-a (primary)== inet ==wg-a== cloud AS64512 -- ch1 (VPC 10.2.0.0/24)
 10.1.0.0/24          ==wg-b (backup) ==      ==wg-b==        |  dci4 (primary)  -> evpn leaf4 AS65004
                                                              |  dci3 (backup)   -> evpn leaf3 AS65003
 DC (evpn lab): spine1-2 AS65000, leaf1-4, tenant VRF tenant1 (L3VNI 50000), 10.10.100.0/24 + 10.10.200.0/24
```

| Path | What it is |
|---|---|
| `step-93/` | **skeleton**: base/ + test services on ch1 + TODO blocks in `branch.conf`, `cloud.conf`, `cloud.nft` |
| `step-93/solution/` | reference answer (deploy with `STEP=step-93/solution`) |
| `dci-up.sh` | creates the two interconnect veths between the labs (run after every deploy) |
| `acceptance.sh` | 20 scripted checks with expected outputs; last line `SUMMARY:x/20` |
| `chaos.sh` | netem chaos tests: `tunnel-a`, `dci4`, `spine1`, `gray-a`, `flap-a`, `clear` |
| `RUNBOOK-TEMPLATE.md` | the written deliverable |

Work in copies so the skeleton stays clean:

```sh
cd "$COURSE/labs/wan"  && cp -r step-93 capstone && rm -rf capstone/solution
cd "$COURSE/labs/evpn" && cp -r step-93 capstone && rm -rf capstone/solution
cd "$COURSE/labs/evpn" && STEP=capstone clab deploy -t evpn.clab.yml --reconfigure
cd "$COURSE/labs/wan"  && STEP=capstone clab deploy -t wan.clab.yml --reconfigure
bash "$COURSE/labs/wan/step-93/dci-up.sh"
bash "$COURSE/labs/wan/step-93/acceptance.sh"
```

Needs WireGuard, nftables, netem, VXLAN and VRF in the OrbStack kernel (`labs/preflight.sh`). Both labs together are about 15 containers.
