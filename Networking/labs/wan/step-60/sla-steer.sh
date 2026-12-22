#!/bin/bash
# sla-steer.sh: a toy SD-WAN controller for Step 60. Run it on branch:
#   docker exec -it clab-wan-branch bash /lab/sla-steer.sh
# Every few seconds it probes both tunnels (ping to the far tunnel address), compares loss
# and RTT with the realtime SLA, and points routing table 100 (the realtime class) at the
# best tunnel. Real SD-WAN edges do the same with BFD-style probes every second, per path,
# and steer both directions; this one only steers branch -> cloud. Stop it with Ctrl-C.
MAX_LOSS=1      # percent
MAX_RTT=30      # milliseconds
declare -A PEER=([a]=169.254.10.2 [b]=169.254.20.2)
current=""

probe() {   # prints "loss rtt" for one tunnel; works with busybox and iputils ping output
  local out loss rtt
  out=$(ping -c 5 -W 1 -q "${PEER[$1]}" 2>/dev/null)
  loss=$(echo "$out" | grep -o '[0-9.]*% packet loss' | cut -d% -f1)
  rtt=$(echo "$out" | sed -n 's#.*= [0-9.]*/\([0-9.]*\)/.*#\1#p')
  echo "${loss:-100} ${rtt:-9999}"
}

while true; do
  read -r la ra <<<"$(probe a)"
  read -r lb rb <<<"$(probe b)"
  # Prefer A (the "MPLS" link) while it meets the SLA; else B if B meets it; else the lower loss.
  pick=$(awk -v la="$la" -v ra="$ra" -v lb="$lb" -v rb="$rb" -v ml="$MAX_LOSS" -v mr="$MAX_RTT" 'BEGIN {
    okA = (la <= ml && ra <= mr); okB = (lb <= ml && rb <= mr)
    if (okA) print "a"; else if (okB) print "b"; else if (lb < la) print "b"; else print "a" }')
  if [ "$pick" != "$current" ]; then
    ip route replace default via "${PEER[$pick]}" dev "wg-$pick" onlink table 100
    current=$pick
    note="  <- realtime class moved to wg-$pick"
  else
    note=""
  fi
  printf '%s  A: loss %s%% rtt %s ms | B: loss %s%% rtt %s ms | realtime via wg-%s%s\n' \
    "$(date +%T)" "$la" "$ra" "$lb" "$rb" "$current" "$note"
  sleep 1
done
