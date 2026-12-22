#!/bin/bash
# (c) The same 10 Mbit/s shaper, but FQ-CoDel behind it instead of a FIFO:
# per-flow queues (flow isolation) + CoDel dropping or ECN-marking when a queue's
# delay stays above 5 ms (target) for 100 ms (interval). No classes, no DSCP needed.
tc qdisc del dev wg-a root 2>/dev/null
tc qdisc add dev wg-a root handle 1: htb default 20
tc class add dev wg-a parent 1: classid 1:20 htb rate 10mbit ceil 10mbit
tc qdisc add dev wg-a parent 1:20 handle 20: fq_codel
tc -s qdisc show dev wg-a
