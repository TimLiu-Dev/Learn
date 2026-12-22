#!/bin/bash
# dc: a server in the data centre.
set -e
ip addr add 10.50.1.100/24 dev eth1
ip link set eth1 up
ip route replace default via 10.50.1.1 dev eth1
