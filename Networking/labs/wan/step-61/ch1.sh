#!/bin/bash
# ch1 (Step 61): a VM in the cloud VPC, running an iperf3 server on TCP 5201.
set -e
ip addr add 10.2.0.100/24 dev eth1
ip link set eth1 up
ip route replace default via 10.2.0.1 dev eth1
iperf3 -s -D                                 # background iperf3 server
