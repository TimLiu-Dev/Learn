# Linux Engineering Resources (2027 Edition)

## Knowledge

- [Roadmap: roadmap.sh/linux](https://roadmap.sh/linux)
  Baseline checklist for core Linux navigation, permissions, processes, storage, networking, containers, and Bash automation. Use for: verifying foundational coverage.
- [Reference: Linux man-pages (man7.org) — Michael Kerrisk](https://man7.org/linux/man-pages/)
  Authoritative online Linux manual pages covering commands (Section 1), syscalls (Section 2), `/proc` & config formats (Section 5), and kernel subsystems (`namespaces(7)`, `capabilities(7)`, `cgroups(7)`). Use for: exact flag semantics and syscall behavior across Lessons 0001–0030.
- [Specification: Filesystem Hierarchy Standard (FHS 3.0) — Linux Foundation](https://refspecs.linuxfoundation.org/FHS_3.0/fhs-3.0.html)
  Official standard defining `/etc`, `/var`, `/usr`, `/opt`, `/srv`, `/tmp`, and `/run`. Use for: Lesson 0001 directory placement rules.
- [Manual: GNU Bash Reference Manual](https://www.gnu.org/software/bash/manual/bash.html)
  Canonical specification for Bash builtins, quoting, globbing, brace expansion, FD redirections, startup files, and `set` strict flags. Use for: Lessons 0001, 0003, 0004, and 0021.
- [Manual: jq Official Manual (jqlang.org)](https://jqlang.org/manual/)
  Authoritative query language guide for slicing, filtering, and aggregating structured JSON logs (`journalctl -o json`, `ip -j`, `lsblk -J`). Use for: Lesson 0006 structured log forensics.
- [Documentation: systemd Official Docs (systemd.io)](https://systemd.io/)
  Primary reference for unit files, `systemctl`, `journalctl`, timers, `systemd-run`, `run0`, `systemd-oomd`, `coredumpctl`, `systemd-cryptenroll`, and unit sandboxing. Use for: Phase 2, Lesson 0023, Lesson 0025, and Capstone service architecture.
- [Documentation: The Linux Kernel Documentation (docs.kernel.org)](https://docs.kernel.org/)
  Upstream kernel docs for `/proc`, `/sys`, mandatory `cgroups v2`, Pressure Stall Information (`PSI` — `/proc/pressure/*`), virtual memory tunables, and `sched_ext`. Use for: Phase 6 kernel internals (Lessons 0023–0027).
- [Documentation: Netfilter & nftables Wiki (wiki.nftables.org)](https://wiki.nftables.org/)
  Canonical syntax reference for atomic `nftables` tables, stateful `ct state` chains, sets, and maps. Use for: Lesson 0019, Lesson 0030 War Games, and AegisOps firewalling.
- [Documentation: OpenSSH Manual Pages (openssh.com/manual.html)](https://www.openssh.com/manual.html)
  Upstream `ssh(1)`, `sshd_config(5)`, and `ssh-keygen(1)` docs covering Post-Quantum key exchange (`mlkem768x25519-sha256`), FIDO2 keys (`ed25519-sk`), `ProxyJump`, and SSH CA certificates. Use for: Lesson 0018 and Bastion hardening.
- [Security: CIS Linux Benchmarks (cisecurity.org)](https://www.cisecurity.org/benchmark/distribution_independent_linux)
  Industry compliance baselines for Ubuntu LTS and Enterprise Linux (RHEL/Rocky) covering PAM, `sudo`/`sudo-rs`, `auditd`, MAC (SELinux/AppArmor), and sysctl hardening. Use for: Lessons 0007, 0024, and Capstone verification.
- [Containers & Image Mode: Podman Quadlets & bootc Docs](https://docs.podman.io/en/latest/markdown/podman-systemd.unit.5.html)
  Official specification for rootless Podman `.container` systemd Quadlets (`pasta` networking) alongside [bootc Bootable Containers](https://containers.github.io/bootc/) for RHEL 10 / Fedora image-mode OS deployments. Use for: Lessons 0027 and 0028.
- [Performance: Linux Performance & eBPF — Brendan Gregg](https://www.brendangregg.com/linuxperf.html)
  Industry-standard methodology (USE Method, CPU FlameGraphs, `perf`, `bpftrace`) for Senior Linux performance forensics. Use for: Lesson 0026 observability and Lesson 0030 triage.
- [Guide: ArchWiki (wiki.archlinux.org)](https://wiki.archlinux.org/)
  High-signal practitioner reference for LVM, LUKS2, GRUB2/`chroot` rescue, WireGuard, `chrony`, and `systemd-resolved`. Use for: Phases 3 and 4 operational recipes.

## Wisdom (Communities)

- [r/linuxadmin](https://www.reddit.com/r/linuxadmin/)
  Professional enterprise Linux system administrators and SREs. Use for: production architecture critique, 2027 Ubuntu 26.04 / RHEL 10 migration discussions, and career advice.
- [Unix & Linux Stack Exchange](https://unix.stackexchange.com/)
  High-signal technical Q&A for POSIX shell edge cases, FD plumbing, permissions, `systemd`, and kernel behavior. Use for: debugging subtle CLI and OS quirks.
- [LWN.net](https://lwn.net/)
  Deep Linux kernel, security, eBPF, `sched_ext`, and Rust-in-Linux (`sudo-rs`/coreutils) engineering journalism. Use for: staying current on 2027 kernel and distro developments.
