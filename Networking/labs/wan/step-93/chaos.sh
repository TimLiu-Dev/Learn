#!/usr/bin/env bash
# Step 93 (Capstone 2) chaos tests with netem. Run in the OrbStack VM, one test at a time:
#   bash "$COURSE/labs/wan/step-93/chaos.sh" <test>
# Tests (all impairments are removed at the end of each test):
#   tunnel-a  hard failure: 100% loss both ways on WAN-A for 8 s     (SLO: outage <= 2 s each way)
#   dci4      hard failure: 100% loss on the primary interconnect     (SLO: outage <= 2 s)
#   spine1    hard failure: spine1 drops everything on all 4 links    (SLO: outage <= 2 s)
#   gray-a    gray failure: 20% loss + 30 ms +-10 ms on WAN-A for 30 s (no SLO: you decide)
#             BFD may or may not flap. At 20% loss, 3 BFD packets lost in a row happen
#             about once per direction in 30 s, so most runs see a brief flap (reroute to B and back).
#             The test compares BFD session-down events before and after and tells you which.
#   flap-a    flapping:     WAN-A dies for 3 s, recovers for 5 s, x5   (no SLO: you decide)
#   clear     remove every impairment this script can set
# A probe pings every 200 ms from bh1 (branch) to h1 (DC) and saves the log to
# ~/capstone-chaos-<test>-<time>.log: paste it into the Java grader of Step 93 and your post-mortem.
# A netem qdisc shapes what LEAVES an interface, so each link is impaired at both ends.
set -uo pipefail
T="${1:-}"
ne() { clab tools netem set -n "$1" -i "$2" "${@:3}" >/dev/null; }    # container-name form
wan_a() { ne clab-wan-inet eth1 "$@"; ne clab-wan-inet eth3 "$@"; }  # WAN-A, both directions
dci4()  { ne clab-evpn-leaf4 dci0 "$@"; ne clab-wan-cloud dci4 "$@"; }
spine1(){ for i in eth1 eth2 eth3 eth4; do ne clab-evpn-spine1 "$i" "$@"; done; }
clear_all() { wan_a; dci4; spine1; }

probe() {   # $1 = seconds; runs in the background, writes $LOG
  LOG="$HOME/capstone-chaos-$T-$(date +%H%M%S).log"
  docker exec clab-wan-bh1 ping -i 0.2 -W1 -c $(( $1 * 5 )) 10.10.100.11 > "$LOG" 2>&1 &
  PROBE=$!
}
report() {
  wait "$PROBE"
  tail -2 "$LOG"
  # longest run of missing icmp_seq numbers x 200 ms = longest outage seen by the probe
  awk -F'icmp_seq=' '/bytes from/ {split($2,a," "); got[a[1]]=1}
       /packets transmitted/ {n=$1+0}
       END {run=0; best=0; gaps=0; for(i=1;i<=n;i++){ if(!(i in got)){run++; if(run==1)gaps++; if(run>best)best=run} else run=0 }
            printf "longest outage: %d ms (%d missing in a row), separate gaps: %d\n", best*200, best, gaps}' "$LOG"
  echo "log: $LOG"
}
bfd_counts() { docker exec clab-wan-branch vtysh -c 'show bfd peers counters' 2>&1 | grep -E 'peer|Session (up|down)' ; }
bfd_downs() { docker exec clab-wan-branch vtysh -c 'show bfd peers counters' 2>&1 | awk '/Session down events/ {s+=$NF} END {print s+0}' ; }

case "$T" in
  tunnel-a) probe 20; sleep 3; echo "WAN-A: loss 100%"; wan_a --loss 100; sleep 8; echo "WAN-A: restored"; wan_a; report
            docker exec clab-wan-branch vtysh -c 'show bfd peers brief' ;;
  dci4)     probe 20; sleep 3; echo "dci4: loss 100%"; dci4 --loss 100; sleep 8; echo "dci4: restored"; dci4; report
            docker exec clab-wan-cloud vtysh -c 'show ip route 10.10.100.0/24' ;;
  spine1)   probe 20; sleep 3; echo "spine1: loss 100% on eth1-4"; spine1 --loss 100; sleep 8; echo "spine1: restored"; spine1; report ;;
  gray-a)   bfd_counts; d0=$(bfd_downs); probe 40; sleep 3; echo "WAN-A: 20% loss, 30 ms +-10 ms"; wan_a --delay 30ms --jitter 10ms --loss 20
            docker exec clab-wan-bh1 iperf3 -c 10.2.0.100 -R -t 10 2>&1 | tail -4
            sleep 19; echo "WAN-A: restored"; wan_a; report; bfd_counts; d1=$(bfd_downs)
            if [ "$d1" -gt "$d0" ]; then
              echo "BFD flapped $((d1 - d0))x: 3 packets in a row were lost, traffic moved to B and came back. Common at 20% loss; still a gray failure."
            else
              echo "BFD stayed up the whole time: routing never saw the loss. Still a gray failure."
            fi ;;
  flap-a)   probe 45; sleep 3
            for i in 1 2 3 4 5; do echo "flap $i: down"; wan_a --loss 100; sleep 3; echo "flap $i: up"; wan_a; sleep 5; done
            report; docker exec clab-wan-branch vtysh -c 'show bgp neighbors 169.254.10.2' | grep -E 'Connections established|Last reset' ;;
  clear)    clear_all; echo "all impairments cleared" ;;
  *)        sed -n '2,16p' "$0"; exit 1 ;;
esac
