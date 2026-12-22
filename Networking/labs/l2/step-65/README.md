# l2 / step-65: 802.1X, RADIUS and L2 defences (lesson 0080)

Same as `base/`, plus:

- **Fixed host MACs** so filters can name them: hN gets `02:00:00:00:<vlan>:<host>`,
  e.g. h1 = `02:00:00:00:10:11`, h3 = `02:00:00:00:10:13`.
- **`radius/`**: `clients.conf` and `authorize` for a FreeRADIUS 3.2 container that the
  lesson starts next to the lab on Containerlab's management network (`clab`, 172.20.20.0/24):

  ```sh
  docker run -d --name radius --network clab --ip 172.20.20.250 \
    -v "$COURSE/labs/l2/step-65/radius/clients.conf:/etc/raddb/clients.conf:ro" \
    -v "$COURSE/labs/l2/step-65/radius/authorize:/etc/raddb/mods-config/files/authorize:ro" \
    freeradius/freeradius-server:3.2.11 -X
  ```
  Users: alice / wonderland (VLAN 10), bob / builder (VLAN 20). Switch secret `lab-secret-65`.
  Both clients require Message-Authenticator (Blast-RADIUS defence).
- **`l2-guard.sh`**: answer key for the hand-built DHCP snooping / DAI / IP source guard /
  RA guard filters on sw1 eth4 (`docker exec clab-l2-sw1 bash /lab/l2-guard.sh`).

Port locking for 802.1X uses the bridge's `locked` port flag (kernel 5.18+); see the lesson.
Stop the server with `docker rm -f radius` before `clab destroy`.
