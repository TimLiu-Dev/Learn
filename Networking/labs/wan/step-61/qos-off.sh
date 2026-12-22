#!/bin/bash
# Remove any queueing discipline from the tunnel: back to WireGuard's default (no queue).
tc qdisc del dev wg-a root 2>/dev/null
tc qdisc show dev wg-a
