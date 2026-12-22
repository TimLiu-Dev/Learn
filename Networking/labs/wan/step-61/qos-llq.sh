#!/bin/bash
# (b) Hierarchical shaping + an LLQ-style priority class.
# Parent 1:1 = the 10 Mbit/s contract (the "sub-rate handoff"). Children share it:
#   1:10 EF   prio 0, guaranteed 2 Mbit/s and capped at 2 Mbit/s (like IOS "priority", which polices)
#   1:20 rest prio 1, 8 Mbit/s guaranteed, may borrow up to 10 Mbit/s, still a big FIFO
tc qdisc del dev wg-a root 2>/dev/null
tc qdisc add dev wg-a root handle 1: htb default 20
tc class add dev wg-a parent 1:  classid 1:1  htb rate 10mbit ceil 10mbit
tc class add dev wg-a parent 1:1 classid 1:10 htb rate 2mbit ceil 2mbit prio 0
tc class add dev wg-a parent 1:1 classid 1:20 htb rate 8mbit ceil 10mbit prio 1
tc qdisc add dev wg-a parent 1:10 handle 10: pfifo limit 50
tc qdisc add dev wg-a parent 1:20 handle 20: pfifo limit 1000
# DSCP EF = 46 = TOS byte 0xb8; the mask 0xfc ignores the two ECN bits.
tc filter add dev wg-a parent 1: protocol ip prio 1 u32 match ip dsfield 0xb8 0xfc flowid 1:10
tc -s class show dev wg-a
