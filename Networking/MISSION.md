# Mission: Computer Networking, from Android Developer to Senior-Level Network Engineering

## Why
Move from Junior Android Developer toward senior roles: first a senior software developer who debugs and designs networked systems end to end (sockets → TLS → HTTP/3 → proxies → mobile edge), then a network engineer who can build, automate and troubleshoot production enterprise, data-centre and cloud networks. Seniority itself comes from years of production ownership. This course aims at **senior-level knowledge, interview readiness and a public portfolio** to earn those roles.

## Success looks like
- **Part 1 done (Steps 1–41) by ~end of April 2027.** Explain and debug any request from Android app to backend: delay, TCP, DNS, TLS 1.3, HTTP/1.1–3, client resilience, mobile edge.
- **Capstone 1 published (by ~May 2027).** A Java 25 raw-socket HTTP/1.1 server with virtual threads, static files, `/api/*` reverse proxy, `/healthz` and SIGTERM graceful draining, in a public repo.
- **CCNA 200-301 v2.0 passed (~Q4 2027).** It goes live 2027-02-03 and maps to the first half of Part 2 (switching, VLANs, STP, OSPF, FHRP, NAT/ACLs, wireless, security, automation basics).
- **A public Containerlab repo** with a working EVPN-VXLAN spine-leaf fabric on FRR (BGP, BFD), reproducible on a Mac.
- **Part 2 and Capstone 2 completed (~Q1 2028).** An automated multi-site hybrid fabric with chaos-tested failover.
- **Optional, 2028:** CCNP ENCOR 350-401 or AWS Advanced Networking Specialty, chosen by the job market at that point.

## Constraints
- About **3–5 hours per week**. Realistic lesson length is 60–90 min (Part 1) and 90–180 min (Part 2), about 150–220 hours in total.
- macOS Apple Silicon. OpenJDK 25 and Homebrew. OrbStack/Docker plus Containerlab (in a Linux VM) for Part 2 labs. No paid cloud account assumed; cloud lessons use free local replicas where possible.
- Starts from zero networking knowledge; strong in Kotlin/Java, HTTP clients and REST.

## Out of scope
- Vendor-specific exam cramming beyond CCNA (no CCIE-depth Cisco CLI memorisation).
- Radio/RF engineering beyond what an enterprise network engineer needs for Wi-Fi design.
- Writing production network operating systems or ASIC programming.
