# evpn / step-68: failure analysis for the network-design lesson (0093)

Same fabric as `base/`, plus `neighbor FABRIC bfd` on every spine and leaf, so BGP
drops a dead or frozen neighbour after about 0.9 s (BFD 300 ms x 3) instead of waiting
for the 180 s hold time of `frr defaults traditional`.

The lesson kills spine1's data plane with netem 100% loss on all four of its fabric
interfaces (carrier stays up, like a hung line card or a bad optic) and measures how
long traffic between hosts is lost, once with step-68/ and optionally once with base/.

```sh
STEP=step-68 clab deploy -t evpn.clab.yml --reconfigure
docker exec clab-evpn-leaf1 vtysh -c 'show bfd peers brief'
for i in eth1 eth2 eth3 eth4; do clab tools netem set -t evpn.clab.yml -n spine1 -i $i --loss 100; done
for i in eth1 eth2 eth3 eth4; do clab tools netem set -t evpn.clab.yml -n spine1 -i $i --loss 0; done
```
