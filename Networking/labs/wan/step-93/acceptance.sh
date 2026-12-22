#!/usr/bin/env bash
# Step 93 (Capstone 2) acceptance checks. Run in the OrbStack VM with both labs deployed and
# dci-up.sh done:   bash "$COURSE/labs/wan/step-93/acceptance.sh"
# Each check runs one command, compares its output with what a correct build must show, and
# prints PASS/FAIL with the evidence. The last line is SUMMARY:passed/total.
pass=0; total=0
dx() { docker exec "clab-$1" "${@:2}" 2>&1; }
v()  { dx "$1" vtysh -c "$2"; }

# expect NAME OUTPUT REGEX [MIN_COUNT]   - REGEX must match at least MIN_COUNT lines (default 1)
expect() {
  local name="$1" out="$2" re="$3" min="${4:-1}" n
  total=$((total + 1))
  n=$(printf '%s\n' "$out" | grep -cE -- "$re" || true)
  if [ "$n" -ge "$min" ]; then pass=$((pass + 1)); echo "PASS  $name"
  else echo "FAIL  $name   (wanted >= $min line(s) matching /$re/, got $n)"; printf '%s\n' "$out" | head -8 | sed 's/^/      | /'; fi
}
# expect_none NAME OUTPUT REGEX   - REGEX must match no line
expect_none() {
  local name="$1" out="$2" re="$3" n
  total=$((total + 1))
  n=$(printf '%s\n' "$out" | grep -cE -- "$re" || true)
  if [ "$n" -eq 0 ]; then pass=$((pass + 1)); echo "PASS  $name"
  else echo "FAIL  $name   (no line may match /$re/, found $n)"; printf '%s\n' "$out" | grep -E -- "$re" | head -5 | sed 's/^/      | /'; fi
}

echo "== control plane"
expect "branch: BFD up on both tunnels"            "$(v wan-branch 'show bfd peers brief')" ' up ' 2
expect "cloud: BFD up on 2 tunnels + 2 DCI links"  "$(v wan-cloud 'show bfd peers brief')" ' up ' 4
expect "leaf1: fabric BFD up to both spines"       "$(v evpn-leaf1 'show bfd peers brief')" ' up ' 2
# leaf4's cloud session lives in VRF tenant1: ask for it explicitly and drop duplicate lines,
# so the count is right whether or not the plain command also lists VRF sessions.
expect "leaf4: BFD up to spines + cloud"           "$( { v evpn-leaf4 'show bfd peers brief'; v evpn-leaf4 'show bfd vrf tenant1 peers brief'; } | sort -u)" ' up ' 3
echo "== path selection (one primary path, the same in both directions)"
expect "branch -> VPC via tunnel A"                "$(v wan-branch 'show ip route 10.2.0.0/24')" 'via 169\.254\.10\.2'
expect "branch -> DC via tunnel A"                 "$(v wan-branch 'show ip route 10.10.100.0/24')" 'via 169\.254\.10\.2'
expect "cloud -> branch via tunnel A (symmetric)"  "$(v wan-cloud 'show ip route 10.1.0.0/24')" 'via 169\.254\.10\.1'
expect "cloud -> DC via primary leaf4"             "$(v wan-cloud 'show ip route 10.10.100.0/24')" 'via 169\.254\.40\.5'
expect "leaf1 -> VPC via border leaf4 (EVPN)"      "$(v evpn-leaf1 'show ip route vrf tenant1 10.2.0.0/24')" '10\.255\.1\.4'
expect "leaf3 -> VPC via leaf4 too (backup idle)"  "$(v evpn-leaf3 'show ip route vrf tenant1 10.2.0.0/24')" '10\.255\.1\.4'
echo "== policy hygiene"
expect_none "branch: no /32 host routes learned"   "$(v wan-branch 'show ip route bgp')" '/32'
expect_none "cloud: no link nets learned from DC"  "$(v wan-cloud 'show ip route bgp')" '169\.254\.'
expect "branch: MSS clamp on tunnels"              "$(dx wan-branch nft list ruleset)" 'maxseg size set rt mtu'
expect "cloud: MSS clamp on tunnels"               "$(dx wan-cloud nft list ruleset)" 'maxseg size set rt mtu'
echo "== data plane"
expect "bh1 -> ch1 (branch -> VPC)"                "$(dx wan-bh1 ping -c3 -W1 10.2.0.100)" ' 0% packet loss'
expect "bh1 -> h1 (branch -> DC, VNI 100)"         "$(dx wan-bh1 ping -c3 -W1 10.10.100.11)" ' 0% packet loss'
expect "bh1 -> h4 (branch -> DC, VNI 200)"         "$(dx wan-bh1 ping -c3 -W1 10.10.200.14)" ' 0% packet loss'
expect "h1 -> ch1 (DC -> VPC)"                     "$(dx evpn-h1 ping -c3 -W1 10.2.0.100)" ' 0% packet loss'
expect "bh1 <- ch1: 200 kB through a tunnel"       "$(dx wan-bh1 sh -c 'timeout 10 socat -u TCP:10.2.0.100:8080 STDOUT | wc -c')" '^ *200000$'
expect "h2 <- ch1: 200 kB through the interconnect" "$(dx evpn-h2 sh -c 'timeout 10 socat -u TCP:10.2.0.100:8080 STDOUT | wc -c')" '^ *200000$'

echo "SUMMARY:$pass/$total"
[ "$pass" -eq "$total" ]
