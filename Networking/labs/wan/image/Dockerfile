# FRR edge-router image for the wan lab: FRR's containerlab image plus the Linux tools
# an Internet edge needs. Build it once inside the OrbStack VM before the first deploy:
#   docker build -t neteng/frr-edge:10.7.1 "$COURSE/labs/wan/image"
# Alpine 3.22 packages (the FRR image is Alpine 3.22, arm64 and amd64).
FROM quay.io/frrouting/frr:containerlab-10.7.1
# iproute2 = full ip/tc/ss (Steps 58-61); conntrack-tools = conntrack -L (Step 58).
# strongswan is 5.9.x on Alpine 3.22: IKEv2 + XFRM interfaces, but no ML-KEM (that needs 6.x).
RUN apk add --no-cache wireguard-tools nftables strongswan tcpdump iperf3 iproute2 conntrack-tools
