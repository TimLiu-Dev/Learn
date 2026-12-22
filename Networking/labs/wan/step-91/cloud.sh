#!/bin/bash
# cloud (Step 91): no tunnels; load the edge firewall with the classic mistake in it.
set -e
nft -f /lab/cloud.nft
