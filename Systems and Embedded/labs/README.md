# Hands-On Mac Coding Labs (`labs/`) — Zero Hardware Required

Six progressive, self-checking C17 and C++20 coding labs that run natively on your Mac with `clang` / `clang++` and `AddressSanitizer` + `UndefinedBehaviorSanitizer` enabled by default.

## Quick Commands
```bash
cd labs
make lab01             # Compile & run Lab 01 (Lesson 0001)
make test              # Run all 6 starter labs to check your current progress
make verify-solutions  # Verify built-in reference solutions pass 100%
make clean             # Clean compiled binaries
```

## Lab Map
1. **`lab01_pointers_endian.c`** *(Lesson 0001)* — Decode little-endian 32-bit telemetry words from raw byte buffers without alignment UB, and compute bounded array pointer sums.
2. **`lab02_bitops_mmio.c`** *(Lesson 0006)* — Set, clear, toggle, and extract multi-bit fields in a simulated MMIO peripheral control register without signed-shift UB.
3. **`lab03_cobs_crc.c`** *(Lesson 0013 — Path B Capstone 1 protocol!)* — Implement CRC-8 (`poly 0x07`) and COBS byte stuffing so `0x00` never collides with frame delimiters.
4. **`lab04_hal_mock_sensor.c`** *(Lessons 0005 & 0008)* — Write a hardware-independent SPI temperature driver using a function-pointer `spi_ops_t` interface and pass host unit tests (including bus-fault injection!).
5. **`lab05_spsc_ring_pool.cpp`** *(Lesson 0009)* — Implement a C++20 (`-fno-exceptions -fno-rtti`) power-of-two lock-free `SpscRing<T, N>` (`acquire`/`release`) and a zero-fragmentation `FixedPool<T, N>`.
6. **`lab06_hybrid_router.cpp`** *(Lessons 0028 & 0029 — Path C)* — Compute exact KV-cache RAM budgets and implement a deterministic Hybrid Local↔Cloud Smart Routing Gate handling offline, PII, ADPF thermals, and OOM fallbacks.

> **How to work each lab:** Open the `.c` or `.cpp` file, locate the `#ifndef USE_REFERENCE_SOLUTION` `TODO` block, replace the stub with your implementation, and run `make lab0X` until every check prints `[PASS]`. Try solving without peeking at the `#ifdef USE_REFERENCE_SOLUTION` block below it!
