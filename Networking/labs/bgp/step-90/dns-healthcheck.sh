#!/usr/bin/env bash
# Step 90: the edge DNS health check, modelled on Meta's description (2021-10-05):
# "our DNS servers disable those BGP advertisements if they themselves can not speak to
#  our data centers, since this is an indication of an unhealthy network connection."
#
# Run it in the OrbStack VM (it drives the containers with docker exec):
#   bash "$COURSE/labs/bgp/step-90/dns-healthcheck.sh"           # naive: Meta's 2021 logic
#   bash "$COURSE/labs/bgp/step-90/dns-healthcheck.sh" guarded   # with a circuit breaker
# Every 2 s, h2 (the DNS server) pings 10.99.0.1, the "data centres" behind r4.
# After 3 failures in a row, the naive mode withdraws 192.0.2.0/24 on r4. The guarded mode
# refuses to withdraw the last site that still announces the prefix: it freezes and pages.
# Stop it with Ctrl-C. It re-announces the prefix as soon as the check passes again.
MODE=${1:-naive}
DNS=clab-bgp-h2; EDGE=clab-bgp-r4; PREFIX=192.0.2.0/24; DC=10.99.0.1
SITES_ANNOUNCING=1      # this lab has one edge site; the Java lab generalises to many
fails=0; announced=1; frozen=0

bgp_network() {   # $1 = "" to announce, "no " to withdraw
  docker exec "$EDGE" vtysh -c 'configure terminal' -c 'router bgp 65004' \
    -c 'address-family ipv4 unicast' -c "${1}network $PREFIX" >/dev/null
}

echo "mode=$MODE: checking $DC from $DNS every 2 s (Ctrl-C to stop)"
while true; do
  ts=$(date +%T)
  if docker exec "$DNS" ping -c1 -W1 "$DC" >/dev/null 2>&1; then
    fails=0; frozen=0
    if [ "$announced" = 0 ]; then
      bgp_network ""; announced=1; SITES_ANNOUNCING=1
      echo "$ts backbone OK again -> RE-ANNOUNCE $PREFIX"
    else
      echo "$ts backbone ok"
    fi
  else
    fails=$((fails + 1))
    if [ "$fails" -ge 3 ] && [ "$announced" = 1 ]; then
      if [ "$MODE" = guarded ] && [ "$SITES_ANNOUNCING" -le 1 ]; then
        [ "$frozen" = 0 ] && echo "$ts check failed ${fails}x, but this is the LAST site announcing $PREFIX -> FREEZE (keep announcing) and PAGE a human"
        frozen=1
      else
        bgp_network "no "; announced=0; SITES_ANNOUNCING=0
        echo "$ts check failed ${fails}x -> WITHDRAW $PREFIX"
      fi
    else
      echo "$ts backbone FAIL (${fails} in a row)"
    fi
  fi
  sleep 2
done
