# Operating Systems Engineering Resources

## Knowledge

- [Book: _Operating Systems: Three Easy Pieces (OSTEP)_ — Remzi & Andrea Arpaci-Dusseau](https://pages.cs.wisc.edu/~remzi/OSTEP/)
  Primary foundational textbook covering Virtualization, Concurrency, and Persistence. Use for: core mental models before mapping to Linux/ARM64.
- [Official Docs: Linux Kernel Documentation](https://docs.kernel.org/)
  Authoritative reference for EEVDF scheduling, `futex`, `mm/`, VFS, `io_uring`, cgroups v2, `seccomp`, and eBPF. Use for: exact kernel subsystem semantics.
- [Source Cross-Reference: Bootlin Elixir Linux Source](https://elixir.bootlin.com/linux/latest/source)
  Navigable Linux kernel C/ASM source (`arch/arm64`, `kernel/sched`, `drivers/android/binder.c`). Use for: inspecting real kernel implementations.
- [Official Docs: Android Open Source Project (AOSP) Architecture & Kernel](https://source.android.com/docs/core/architecture)
  Primary source for Android Binder, `bionic`, 16KB page sizes, Scudo, MTE, `lmkd`, Perfetto, and pKVM / Android Virtualization Framework.
- [Official Docs: ARM64 Architecture Reference Manual & Programmer's Guide](https://developer.arm.com/documentation)
  Reference for `EL0–EL3`, `SVC`/`ERET`, `VBAR_EL1`, `TTBR0/TTBR1`, `LDXR/STXR`, and Memory Tagging Extension (MTE).
- [Official Docs: eBPF & Perfetto Tracing](https://ebpf.io/what-is-ebpf/)
  Authoritative guides for eBPF verifier/maps/CO-RE and system-wide Linux/Android observability.
- [Official Docs: Rust for Linux Kernel Documentation](https://docs.kernel.org/rust/index.html)
  Primary reference for kernel Rust `Pin`, `Arc`, `Mutex<T>`, `UserSlice`, and fallible `GFP_KERNEL` abstractions.
- [Official Docs: Linux Power Management & Thermal Framework](https://docs.kernel.org/admin-guide/pm/sleep-states.html)
  Reference for `s2idle`, `cpuidle`, `wakeup_source`, `schedutil`, and Intelligent Power Allocation (IPA).
- [Reference: man7 signal-safety(7) & ELF / Bionic Linker Docs](https://man7.org/linux/man-pages/man7/signal-safety.7.html)
  Authoritative list of async-signal-safe primitives, `rt_sigreturn`, and `bionic` ELF/RELRO linker rules.
- [Book: _The Linux Kernel Module Programming Guide_](https://sysprog21.github.io/lkmpg/)
  Small modules for current kernels, step by step. Use for: Lesson 21 and the practice modules.
- [Official Docs: Generic Kernel Image and Android Common Kernels](https://source.android.com/docs/core/architecture/kernel/android-common)
  Which kernel branches Android uses and how long they are supported. Use for: GKI, KMI, `android17-6.18`.
- [Official Docs: Kernel Development Tools](https://docs.kernel.org/dev-tools/index.html)
  KASAN, KCSAN, KUnit, lockdep and others. Use for: Lesson 22.
- [Official Docs: Submitting Patches](https://docs.kernel.org/process/submitting-patches.html)
  The rules for a patch that maintainers accept. Use for: Lesson 22 and the first contribution.
- [Brendan Gregg: Linux Performance](https://www.brendangregg.com/linuxperf.html)
  Method and tools for performance work. Use for: Lessons 15 and 16.

## Wisdom (Communities)

- [LWN.net (Linux Weekly News)](https://lwn.net/Kernel/)
  Deep, peer-reviewed journalism on Linux kernel patches (EEVDF, MGLRU, `io_uring`, `sched_ext`, Rust-in-Linux). Use for: understanding *why* kernel designs evolved.
- [OSDev Wiki and forum](https://wiki.osdev.org/)
  Active systems/kernel-building practitioner community. Use for: QEMU bare-metal bring-up, ELF loading, linker scripts, and `AegisOS-64` debugging.
- [Linux kernel mailing lists (lore.kernel.org)](https://lore.kernel.org/)
  Primary Linux kernel patch review archive for reading real senior maintainer code reviews.
