#!/bin/bash
# r1: router-on-a-stick. One physical port (eth1) carries both VLANs tagged;
# a VLAN subinterface per VLAN gives the router one leg in each subnet.
set -e
ip link set eth1 up
ip link add link eth1 name eth1.10 type vlan id 10
ip link add link eth1 name eth1.20 type vlan id 20
ip link set eth1.10 up
ip link set eth1.20 up
