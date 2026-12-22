# wan / step-91: an MTU black hole and its three fixes

Used by Step 91 (`lessons/0071-outage-autopsy-mtu-black-holes.html`). Different from `base/`:

- **No tunnels.** bh1 (10.1.0.100) reaches ch1 (10.2.0.100) by plain routing across `inet` over WAN-A, so every packet you capture is a plain IP packet. The WireGuard files are left out on purpose.
- **A 1400-byte hop.** WAN-A between `branch` eth2 and `inet` eth1 has MTU 1400 on both ends.
- **The mistake.** `cloud.nft` drops every ICMP message except echo request/reply in the forward chain, so ICMP "fragmentation needed" from `inet` never reaches ch1.
- **Services on ch1.** TCP 8080 sends 200 000 bytes and closes (socat); TCP 5201 is iperf3.

| File | Fix |
|---|---|
| `cloud-fixed.nft` | 1. let ICMP errors through (conntrack `related`): `docker exec clab-wan-cloud nft -f /lab/cloud-fixed.nft` |
| `branch-mss.nft` | 2. MSS clamping on branch: `docker exec clab-wan-branch nft -f /lab/branch-mss.nft` |
| (sysctl) | 3. PLPMTUD on the sender: `docker exec clab-wan-ch1 sysctl -w net.ipv4.tcp_mtu_probing=1` |

```sh
STEP=step-91 clab deploy -t wan.clab.yml --reconfigure
docker exec clab-wan-bh1 sh -c 'timeout 15 socat -u TCP:10.2.0.100:8080 STDOUT | wc -c'   # 0 = black hole
docker exec clab-wan-ch1 ip route flush cache        # forget learned path MTUs between experiments
```

Uploads (bh1 → ch1) work even while downloads hang: `branch` itself sends "fragmentation needed" to bh1, and no firewall is in that path.
