# AegisOS-64: a small ARM64 kernel to build yourself

Starter code for the capstone of the course **Operating Systems Mastery (2027)**.
It boots in QEMU, runs a self-check and stops. The five milestones in
[`capstone.html`](../capstone.html) turn it into a real operating system.

## What is here

| Part | Files | State |
| --- | --- | --- |
| Boot, exception vectors, UART | `arch/arm64/`, `kernel/uart.c`, `kernel/trap.c` | Runs on the (virtual) hardware. Unhandled exceptions print ESR, ELR and FAR |
| Scheduler, futex | `kernel/sched.c`, `kernel/futex.c` | Algorithms with tests. No timer and no real tasks yet (Milestones 1 and 2) |
| Buddy and slab allocator, copy-on-write | `kernel/mm.c` | Works on a model of page tables. The MMU is off (Milestone 3) |
| Binder-style queue | `kernel/ipc_binder.c` | Checks limits and translates file descriptors, and copies only a 64-byte preview (Milestone 2) |
| File system in memory, I/O rings | `kernel/vfs.c`, `kernel/io_ring.c` | Work in memory. No disk yet (Milestone 4) |
| Syscall allowlist | `kernel/trap.c` | Tested, but not connected to a process (Milestone 5) |
| User program | `user/` | Compiled, never started (Milestone 3) |

## Run it

```bash
make test-host     # unit tests, needs only clang
make check-arm64   # compile everything for ARM64

brew install lld qemu             # macOS
sudo apt install lld clang make qemu-system-arm   # Debian or Ubuntu
make run           # boot, quit with Ctrl-A, then X
make test-qemu     # boot and wait for AEGIS_BOOT_SELF_CHECK_PASS
make debug         # then: lldb build/aegis.elf -o "gdb-remote 1234"
```

Your milestones print their own marker: `make test-qemu MARKER=M1_PASS`.

## Reference solutions

`solutions/milestone-1.patch` to `milestone-5.patch` are tested solutions, one for
each milestone. Try it yourself first. They build on each other. To run the first
three in a copy:

```bash
for n in 1 2 3; do patch -p1 < solutions/milestone-$n.patch; done
make test-qemu MARKER=M3_PASS
```
