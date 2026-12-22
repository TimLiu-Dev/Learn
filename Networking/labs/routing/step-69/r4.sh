#!/bin/bash
# r4: Linux-side setup for the Step 69 break-fix exercise.
set -e
ip link set eth1 mtu 1400
