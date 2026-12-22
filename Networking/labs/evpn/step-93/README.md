# evpn / step-93: Capstone 2 (hybrid fabric), the data-centre half

Used by Step 93 (`lessons/0087-capstone-hybrid-network-fabric.html`) together with `labs/wan/step-93/`
(that folder's README has the full deploy sequence, `dci-up.sh`, `acceptance.sh` and `chaos.sh`).

- **Skeleton (`step-93/`)**: the Step 57 fabric (VRF tenant1, L3VNI 50000, anycast gateway
  10.10.100.1 / 10.10.200.1, L2VNI 100 on leaf1-2, L2VNI 200 on leaf3-4) plus BFD on every fabric
  session (from step-68). leaf3 and leaf4 are the **border leaves**: their `.conf` files have a
  `CAPSTONE TODO` block for the eBGP session to the cloud edge inside VRF tenant1.
- **Reference (`step-93/solution/`)**: deploy with `STEP=step-93/solution`. leaf4 is the primary
  interconnect, leaf3 the backup; the preference is set on the cloud router (local-pref and
  AS-path prepend), so the leaves stay identical apart from addresses.
- The interconnect interface `dci0` doesn't exist at deploy time: `labs/wan/step-93/dci-up.sh`
  creates it with `clab tools veth create`, moves it into VRF tenant1 and addresses it.
  FRR picks the neighbour up as soon as the address appears.
