# bgp / step-90: the Meta (Facebook) outage of 4 October 2021, in miniature

Used by Step 90 (`lessons/0070-outage-autopsy-facebook-2021.html`). Same as `base/`, plus:

| Node | Change |
|---|---|
| h2 | authoritative DNS server (dnsmasq) on the anycast address **192.0.2.53**: `www.fb.lab → 203.0.113.100`, TTL 60 s; nginx (image default) on port 80 |
| r4 | routes **192.0.2.0/24** to h2 and announces it (`network 192.0.2.0/24`); carries **10.99.0.1/32** on `lo` as the "data centres behind the backbone" (not announced) |
| VM | `dns-healthcheck.sh` (run in the VM, not in a node): h2 pings 10.99.0.1 every 2 s; after 3 failures it withdraws 192.0.2.0/24 on r4 (`naive`) or freezes and pages (`guarded`) |

```sh
STEP=step-90 clab deploy -t bgp.clab.yml --reconfigure
docker exec clab-bgp-h1 dig +short @192.0.2.53 www.fb.lab          # 203.0.113.100
bash "$COURSE/labs/bgp/step-90/dns-healthcheck.sh"                    # terminal 2, naive
docker exec clab-bgp-r4 vtysh -c 'configure terminal' -c 'interface lo' -c 'no ip address 10.99.0.1/32'   # "the command"
docker exec clab-bgp-r1 vtysh -c 'show bgp ipv4 unicast 192.0.2.0/24'  # % Network not in table
docker exec clab-bgp-r4 vtysh -c 'configure terminal' -c 'interface lo' -c 'ip address 10.99.0.1/32'      # restore
```

Simplifications: at Meta the DNS hosts themselves stopped announcing (they spoke BGP); here a VM script plays that role through r4. Meta had many edge sites announcing the same prefixes; here there is one, so withdrawal equals global disappearance immediately.
