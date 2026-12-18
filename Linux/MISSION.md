# Mission: Senior Linux Engineer (2027)

## Why
Transition from a Junior Android Developer to a job-ready **Senior Linux Engineer** in 2027 capable of designing, hardening, automating, and debugging production Linux infrastructure across Ubuntu 24.04/26.04 LTS and RHEL/Rocky 9–10—and proving it with a resume-grade, end-to-end platform project.

## Success looks like
- Navigate, inspect, and troubleshoot any unfamiliar Linux server over SSH using only the CLI (`ip`, `ss`, `journalctl`, `jq`, `systemctl`, `lsblk`, `lsof`, `strace`, `coredumpctl`, `tcpdump`).
- Build and operate hardened `systemd` services (with `cgroups v2` quotas and capabilities), atomic `nftables` firewalls, Post-Quantum/CA-backed OpenSSH bastions, LVM/LUKS2 storage with verified backup/restore drills, and enforcing SELinux/AppArmor security policies.
- Diagnose kernel, virtual memory (`PSI` / `systemd-oomd` / kernel OOM), filesystem, and network bottlenecks using `procfs`/`sysfs`, `perf`, and eBPF (`bpftrace`).
- Complete and publish the **AegisOps** end-to-end capstone (automated 3-node Linux infrastructure with Ansible, WireGuard, observability, chaos drills, and SRE incident runbooks) ready for Senior technical interviews.

## Constraints
- Starting background: Junior Android Developer (familiar with `adb shell`, `logcat`, basic Git/Gradle, and Android's Linux-based runtime, new to server-side GNU/Linux operations).
- Host environment: macOS laptop pairing offline in-browser interactive labs with local real-kernel Linux VMs (OrbStack, Lima, or Multipass).
- Target timeline: Structured mastery from December 2026 through mid-2027 (~28–30 weeks).
- Learning format: Self-contained interactive HTML lessons with runnable in-browser labs, realistic privilege/redirection enforcement (`sudo tee`), automated checks/hints/answers, balanced diagnostic quizzes, and printable reference sheets.

## Out of scope
- Desktop Linux customization ("ricing" window managers, gaming on Linux, audio/GUI tweaks).
- Managed Kubernetes-only abstractions before mastering the underlying Linux kernel primitives (`namespaces`, mandatory `cgroups v2`, `overlayfs`, rootless Podman Quadlets, and `bootc` image mode).
- Legacy SysVinit scripting, removed `cgroups v1`, or memorizing deprecated tools (`ifconfig`, `netstat`, `iptables`, `at`) except to recognize historical output.
