# Mission: Embedded Systems & On-Device AI Engineer (Mid → Senior)

## Why
Build strong, durable technical foundations from scratch to qualify for **Mid-Level**, and eventually **Senior-Level**, **Path B** (Embedded Linux / AOSP 17 Platform / Firmware Systems) and **Path C** (On-Device / Android AI Runtime & Hybrid Systems) roles — keeping future career pivots wide open with low applicant competition.

## Success looks like
- Read, write, debug, and test C11/C17 (with C23 awareness) and modern C++20/23 firmware and Linux systems programs without relying on IDE magic or undefined behavior.
- Explain and triage CPU execution, memory maps, linker scripts, caches/DMA coherency, interrupts, and Cortex-M/ARM64 fault registers.
- Build and ship a simulated **MCU → Linux Telemetry & Signed A/B OTA Stack** (Zephyr RTOS + Linux 6.18/7.3 LTS + Yocto 6.0 LTS + `MCUboot` + `RAUC` + SPDX SBOM + CI tests) end-to-end before touching physical boards.
- Implement a custom **AOSP 17 AIDL HAL service** with SELinux policies, 16 KB page-size compliant native C++ service, Kotlin client app (leveraging prior Android experience), and `Perfetto` latency trace on Cuttlefish.
- *(Path C extension)* Benchmark and ship **on-device LLM/ML runtimes** (`LiteRT-LM`, `llama.cpp`, optional `ExecuTorch`/`ORT-GenAI`) with 16 KB NDK compliance, measured TTFT, tok/s, RAM/KV-cache, op fallbacks, thermals, and hybrid local↔cloud routing.
- Design secure, maintainable, **EU CRA (Dec 2027)**-aware embedded architectures (Secure Boot, TF-A/OP-TEE/TrustZone, SBOM, retroactive incident response, fault handling, threat modeling, and automated testing).

## Constraints
- **Starting point:** Beginner in C, Linux internals, electronics, and embedded systems; ~1 year of experience with Kotlin/Android.
- **Hardware:** Simulation-first (`QEMU`, `Renode`, Zephyr `native_sim`, `Cuttlefish`, Docker/Linux VM). No immediate hardware purchases required.
- **Study mode:** English-only, **solo study**, regular sustainable cadence (spaced & interleaved retrieval practice).
- **Zero-deletion policy:** Preserve all Path B and Path C material tagged as `[Core]`, `[2027 Upgrade]`, `[Optional / Later]`, or `[Hardware-Later]`.
- **Host OS:** macOS (Phases 0–1 run natively with `clang`/`cmake`; Linux-only tooling runs inside Docker/OrbStack/Lima VM or cloud build box when reached).

## Out of scope (for right now — parked in Optional, not deleted)
- Buying a full hardware/lab kit before completing simulation-first milestones.
- Mastering secondary ecosystems (FreeRTOS, Embedded Rust, Buildroot, vendor NPU SDKs, ROS 2) before C + Zephyr + Linux + Yocto fundamentals are solid.
