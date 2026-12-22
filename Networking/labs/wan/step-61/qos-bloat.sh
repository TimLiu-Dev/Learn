#!/bin/bash
# (a) A 10 Mbit/s shaper with one big FIFO behind it: the classic bufferbloat setup.
# 1000 packets x 1420 bytes = 1.4 MB of buffer = about 1.1 s of queue at 10 Mbit/s.
tc qdisc del dev wg-a root 2>/dev/null
tc qdisc add dev wg-a root handle 1: htb default 20
tc class add dev wg-a parent 1: classid 1:20 htb rate 10mbit ceil 10mbit
tc qdisc add dev wg-a parent 1:20 handle 20: pfifo limit 1000
tc -s qdisc show dev wg-a
