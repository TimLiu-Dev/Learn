#!/bin/bash
# ch1 (Step 93): a VM in the cloud VPC with two test services for the acceptance checks:
#  - TCP 8080: socat sends 200000 bytes to anyone who connects, then closes (a "download").
#  - TCP 5201: iperf3 server.
set -e
ip addr add 10.2.0.100/24 dev eth1
ip link set eth1 up
ip route replace default via 10.2.0.1 dev eth1
setsid nohup socat TCP-LISTEN:8080,reuseaddr,fork SYSTEM:'head -c 200000 /dev/zero' >/dev/null 2>&1 &
iperf3 -s -D
