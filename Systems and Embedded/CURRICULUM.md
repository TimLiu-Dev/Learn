# Full Learning-Ready Master Curriculum: Path B + Path C (2027 Edition)

**Target Identity:** *Embedded Linux / AOSP Platform / Firmware Systems Engineer + On-Device AI Runtime Engineer*
**Career Goal:** Zero → Mid-Level → Senior Embedded & On-Device AI Engineer (qualifying for Firmware, Embedded Software, BSP/Linux Kernel, AOSP/HAL, Automotive/Robotics, and Edge AI Runtime roles).

> **How to read tags (Zero-Deletion Policy):**
> Every item from your original Path B and Path C plans is preserved. Nothing was removed — non-essential or later-stage items are tagged so you can learn **depth-first** without overwhelm.
> - **`[Core]`** — Required path to Mid → Senior. Learn in sequence.
> - **`[2027 Upgrade]`** — Added or version-updated for late-2026 / 2027 technical and regulatory reality.
> - **`[Optional / Later]`** — Kept from your original plan or added as a high-value bonus; tackle after Core milestones.
> - **`[Sim-First]`** — Works on your Mac today with zero hardware purchases.
> - **`[Hardware-Later]`** — Deferred until you decide to buy a minimal bench kit.

---

## Simulation-First Strategy (No Hardware Required Yet)

1. **Stage 1 — Mac Native (Phases 0–1, 3 minutes to set up):** Apple `clang`/`clang++`, `cmake`, `ninja`, `lldb`, `size`/`nm`/`objdump`, sanitizers (`ASan`/`UBSan`/`TSan`), Git. See `reference/setup-and-toolchain.html`.
2. **Stage 2 — Linux VM / Container (Phases 2–3 `[2027 Upgrade]`):** OrbStack / Lima / Docker Linux container (ARM64 or x86_64) for `arm-none-eabi-gcc`, Zephyr `4.5.0` SDK, `QEMU`, `Renode`, Linux `epoll`/`perf`/`eBPF`, and kernel modules.
3. **Stage 3 — Heavy Platform Builds (Phase 3–4):** Yocto `6.0 "Wrynose"` LTS and AOSP 17 `Cuttlefish` (best on 32 GB+ RAM VM or rented Linux cloud build box).

---

## Phase 0 — Computer Architecture & Execution Model `[Core]` `[Sim-First]` `[Lessons 0001–0004]`

*Bridge from Kotlin/Android (managed JVM runtime) to bare-metal hardware reality.*

- **Lesson 0001 — Memory, Addresses, Endianness & Pointers:** binary/hex, two's complement, flat RAM addresses, little-endian byte layout, pointer arithmetic, Kotlin vs. C mental model.
- **Lesson 0002 — Stack, Heap & ELF Memory Sections:** `.text`, `.rodata`, `.data`, `.bss`, stack frames, calling conventions (AAPCS), heap fragmentation vs. static pools (`size`, `nm`, `objdump`).
- **Lesson 0003 — CPU Architectures, Buses, MPU & MMU `[2027 Upgrade]`:**
  - **ARMv7-M / v8-M (Cortex-M):** Thread vs. Handler mode, privileged vs. unprivileged, `NVIC`, **MPU**.
  - **ARMv8-A (Cortex-A):** exception levels (`EL0–EL3`), `GIC`, **MMU**, virtual memory, page tables, TLB.
  - **RISC-V basics:** privilege modes (`M`/`S`/`U`), PMP/MMU, PLIC/CLINT (pairs with `ESP32-C3` & RISC-V Linux).
  - **On-chip bus fabrics:** `AXI` / `AHB` / `APB` and MMIO mental model.
  - **Math for firmware `[Optional / Later]`:** fixed-point arithmetic (Q15/Q16), FPU traps, discrete PID/filters & FSMs.
- **Lesson 0004 — Caches, DMA Coherency & Cortex-M Fault Decoding `[2027 Upgrade]`:**
  - L1 I/D-caches, cache lines, write-back vs. write-through, **D-cache clean (TX) & invalidate (RX)** for DMA.
  - Decoding Cortex-M `HardFault` / `BusFault` / `UsageFault` stacked frames (`CFSR`, `HFSR`, `MMFAR`, `BFAR`, `addr2line`).

---

## Phase 1 — Core Systems Languages, Testing & CI `[Lessons 0005–0010]`

- **Lesson 0005 — Core C Building Blocks: Arrays, Strings, Structs, Callbacks & Headers `[Core]` `[Sim-First]`:**
  - Arrays vs. pointers (pointer decay), C null-terminated strings (`snprintf`/`memcpy`), `struct`/`enum`/`typedef`, **function pointers & HAL callbacks**, `.h`/`.c` translation units, include guards, `static` vs. `extern`, integer promotion & signed overflow UB, plus **C23 / GCC 15** awareness `[2027 Upgrade]`.
- **Lesson 0006 — Bitwise Ops, `volatile`, `const`, Alignment & MMIO `[Core]` `[Sim-First]`:**
  - Bit idioms (`1U << n`), `volatile` vs. `_Atomic` vs. `restrict`, `const volatile` read-only hardware registers, struct padding, alignment & strict aliasing UB.
- **Lesson 0007 — Linker Scripts, Startup Code, Builds & Sanitizers `[Core]` `[2027 Upgrade]` `[Sim-First]`:**
  - `.ld` scripts (VMA vs. LMA), vector table, `Reset_Handler` (`.data` copy, `.bss` zeroing), Make / CMake / Ninja, `cppcheck` / `clang-tidy`, `ASan` / `UBSan` / `TSan`.
- **Lesson 0008 — Host-Side Testing, Simulation & Dockerized CI `[Core]` `[2027 Upgrade]` `[Sim-First]`:**
  - 3-tier test pyramid: `Unity` / `CMock` (C), `GoogleTest` / `Catch2` (C++), `QEMU` / `Renode` / Zephyr `native_sim`, Dockerized cross-build CI pipelines.
- **Lesson 0009 — Modern C++ (`C++20/23`) for Deterministic Firmware `[Core]` `[Sim-First]`:**
  - `-fno-exceptions -fno-rtti`, RAII, `std::unique_ptr`, move semantics, `constexpr`/`consteval`, `std::span`/`std::array`, fixed-size memory pools, `std::atomic` acquire/release lock-free SPSC ring buffers.
- **Lesson 0010 — Embedded Rust `[Optional / Later]` `[Sim-First]`:**
  - `#![no_std]`, ownership/borrowing for DMA safety, `embedded-hal`, `Embassy` async embedded, Zephyr/Linux Rust bindings, C↔Rust FFI.

---

## Phase 2 — Microcontrollers, Protocols & RTOS `[Lessons 0011–0015]`

- **Lesson 0011 — Peripherals, Interrupts (`NVIC`) & DMA `[Core]` `[Sim-First]`:**
  - Target MCU map: **Anchor:** `STM32F411CEU6` · `[Optional / Later]`: `STM32F103C8T6`, `nRF52840-DK`, `nRF54L15-DK`, `ESP32-S3`, `ESP32-C3` (RISC-V).
  - `GPIO`, `PWM`, `ADC/DAC`, timers/watchdogs (multi-task heartbeat WDT), short ISRs, circular DMA HT/TC double-buffering.
- **Lesson 0012 — Hardware Buses & Wireless/IP Protocols `[Core]` `[2027 Upgrade]`:**
  - `UART`, `I2C` (pull-ups, clock stretching, arbitration), `SPI` (`CPOL`/`CPHA`), `CAN / CAN-FD` & `RS-485` (120 Ω termination), `USB` (descriptors/enumeration, CDC/HID), `I3C` / SMBus.
  - `[Optional / Later]` `BLE` / Matter / Thread, TCP/IP fundamentals, `LwIP`, `MQTT`, `CoAP`.
- **Lesson 0013 — Protocol Framing, CRC & Binary Serialization `[Core]` `[2027 Upgrade]` `[Sim-First]`:**
  - Packet framing (`COBS` / `SLIP` / `HDLC`), CRC-8/16/32, sequence numbers, timeout/retry FSMs, **Protobuf / Nanopb** & **CBOR**.
- **Lesson 0014 — Real-Time Theory & Zephyr RTOS `[Core]` `[2027 Upgrade]` `[Sim-First]`:**
  - Determinism, interrupt latency, jitter, **WCET**, RMS, priority inversion (**priority inheritance vs. ceiling**).
  - **Zephyr RTOS (`4.5.0` latest stable Oct 2026; `3.7.0 LTS3` supported to Jul 2029):** `west`, Devicetree `.dts`/`.overlay`, `Kconfig`, threads, mutexes/semaphores/msgq/workqueues, `ztest` + `twister`, `west spdx` SBOM workflow (`CONFIG_BUILD_OUTPUT_META=y`).
  - **FreeRTOS `[Optional / Later]`:** tasks, queues, tickless idle, `heap_4`, stack high-water mark.
- **Lesson 0015 — Flash Storage, Power Modes & Signed `MCUboot` OTA `[Core]` `[2027 Upgrade]`:**
  - NOR vs. NAND vs. eMMC, erase blocks, wear leveling, **`littlefs`** power-cut safety.
  - Sleep/Stop/Standby, wake sources, Brown-Out Reset (BOR), **`MCUboot`** signed A/B rollback & hardware monotonic anti-rollback counters.

---

## Phase 3 — Embedded Linux, Kernel, `PREEMPT_RT` & Yocto 6.0 `[Lessons 0016–0020]`

- **Lesson 0016 — Linux Systems Programming `[Core]` `[Sim-First]`:**
  - File descriptors & `errno`, `pthreads`, `epoll` + `signalfd`/`timerfd`, `mmap`, IPC (pipes, Unix domain sockets, shared memory), `systemd` (`WatchdogSec=`) & `udev` rules.
- **Lesson 0017 — Boot Chain, Device Tree & Read-Only Rootfs `[Core]` `[2027 Upgrade]` `[Sim-First]`:**
  - Cross-compilation, ROM → (TF-A/OP-TEE) → U-Boot SPL → U-Boot → Linux kernel (**`6.12 LTS`**, **`6.18 LTS`**, **`7.3 LTS`** `[2027 Upgrade]`) → Device Tree (`.dts`/`.dtb`) → read-only `SquashFS` + `OverlayFS` + `dm-verity`.
  - Target SBCs `[Hardware-Later]`: start on `QEMU virt` ARM64; later RK3588, RPi CM/5, or Jetson Orin/Nano.
- **Lesson 0018 — Yocto Project 6.0 "Wrynose" LTS & `RAUC` OTA `[Core]` `[2027 Upgrade]`:**
  - Pin **Yocto 6.0 "Wrynose" LTS** (May 2026 – Apr 2030; Linux 6.18 LTS, GCC 15.2, CRA hardening defaults) + awareness of **5.0 "Scarthgap" LTS** (to Apr 2028). Layers, `.bb`/`.bbappend`, `populate_sdk`, SPDX SBOM + `cve-check`.
  - **`RAUC`** atomic A/B Linux OTA (plus `SWUpdate` / `Mender` comparison) & **`Buildroot`** `[Optional / Later]`.
- **Lesson 0019 — Kernel Drivers, Mainline `PREEMPT_RT` & Real-Time Networking `[Core]` `[2027 Upgrade]`:**
  - Char/platform drivers (`file_operations`, `of_device_id`, `sysfs`/`ioctl`), threaded IRQs/workqueues, DMA mapping (`dma_alloc_coherent`/`dma_map_single`), mainline **`PREEMPT_RT`** (`6.12+` / `6.18 LTS` / `7.3 LTS`), `SCHED_FIFO`/`SCHED_DEADLINE`, `cyclictest`/`hwlatdetect`, Ethernet (`RMII/RGMII`, `MDIO`, PHY) + **TSN / PTP (IEEE 1588)**, `[Optional / Later]` Rust for Linux.
- **Lesson 0020 — Linux Debugging, Kernel Sanitizers & `eBPF` Observability `[Core]` `[2027 Upgrade]`:**
  - `strace`, `perf` flamegraphs, `ftrace`, `ASan`/`valgrind`, kernel sanitizers (**`KASAN`**, **`lockdep`**, `UBSAN`), **`kdump`/`crash`** panic triage, and **`eBPF` (`bpftrace`)** live production probes.

---

## Phase 4 — Android Platform / AOSP 17 & HAL `[Lesson 0021]`

- **Lesson 0021 — AOSP 17, Binder, Stable AIDL HAL, 16 KB Pages & SELinux `[Core]` `[2027 Upgrade]` `[Sim-First]`:**
  - `repo`, Soong (`Android.bp`), Treble partitions (`system`/`vendor`/`product`/`boot`/`apex`), `Cuttlefish` (`trunk_staging` & `pgagnostic`).
  - Binder IPC, Stable AIDL HALs (C++ & Rust backends), HIDL → AIDL migration awareness, VINTF manifests & compatibility matrices, JNI/NDK bridges.
  - **`[2027 Upgrade]` Android 16 KB Page Size (Feb 1, 2027 Google Play cutoff):** `NDK r28+` / `-Wl,-z,max-page-size=16384`, `sysconf(_SC_PAGESIZE)`, `llvm-readelf -l`, `PRODUCT_MAX_PAGE_SIZE_SUPPORTED := 16384`.
  - **`[2027 Upgrade]` Android 17 QPR2 `app_memory_budgets` / `MemoryBudgetManager`** (cgroup v2 soft limits & CUJ calibration).
  - SELinux `.te` policies (`avc: denied`), Verified Boot (AVB), `adb`/`logcat`/`dumpsys`, `Perfetto`, `gdbserver` tombstones.

---

## Phase 5 — Lab Instrumentation, Co-Design & Automated HIL `[Lesson 0022]`

- **Lesson 0022 — Workbench Skills, HW/SW Co-Design & Automated HIL `[Hardware-Later]` `[2027 Upgrade]`:**
  - Multimeter, 24 MHz+ logic analyzer, oscilloscope (signal integrity, rise time, ripple), SWD/JTAG (`OpenOCD` + `GDB`), SMD rework basics.
  - HW/SW co-design: silicon **errata**, schematics, pin-mux conflict planning, power budgets, DFM/DFT test pads.
  - Automated HIL: **`pytest` + `labgrid`** (starting against `Renode`/`QEMU`, later physical boards) + Zephyr `twister`.

---

## Phase 6 — Senior Security, EU CRA 2027 & Path B Capstones `[Lessons 0023–0024]`

- **Lesson 0023 — Security-by-Design, EU CRA (2027) & Industry Standards `[Core for Senior]` `[2027 Upgrade]`:**
  - **EU CRA (Reg. 2024/2847):** Sept 11, 2026 Art. 14 reporting (**retroactive / no grandfathering**, 24h / 72h / 14d ENISA SRP); **Dec 11, 2027** full compliance, CE marking, SBOM, disabled prod debug ports, ≥5-yr expected support period.
  - Chain of Trust: Hardware RoT → **TF-A** → **OP-TEE / TrustZone** → signed U-Boot FIT → `dm-verity` (and `TF-M` / `PSA Crypto` / `Mbed TLS` / `MCUboot` / Secure Elements on MCUs). `ECDSA P-256`/`Ed25519` + `AES-GCM`.
  - SWO/ITM/ETM trace, `SEGGER SystemView`, crash ring buffers, FMEA, **STRIDE** threat modeling.
  - `[Optional / Later]` `ISO 26262`, `IEC 62304`, `IEC 61508`, `ISO/SAE 21434`, `IEC 62443`, MISRA-C; Edge AI cross-link to Path C.
- **Lesson 0024 — Path B Interview Drills & Portfolio Capstones `[Core]` `[2027 Upgrade]`:**
  - **Capstone 1 (MCU-to-Linux Telemetry, Signed OTA & CRA Stack):** `Renode` + Zephyr 4.5 + `MCUboot` ↔ `QEMU` ARM64 + Yocto 6.0 "Wrynose" + C++20 `epoll` daemon + char driver/DT + `SquashFS`/`dm-verity` + `RAUC` A/B OTA + SPDX SBOM + Docker CI + `cyclictest`.
  - **Capstone 2 (AOSP 17 Custom AIDL HAL Service):** `Cuttlefish` + Stable AIDL HAL + VINTF + 16 KB-aligned native C++ service + least-privilege SELinux `.te` + STRIDE threat model + Kotlin client app + `Perfetto` trace.

---

# Path C Extension — On-Device & Android AI Runtime & Hybrid Systems `[Lessons 0025–0030]`

**Target Identity:** *On-Device / Edge AI Runtime & Hybrid Systems Engineer* (stacks directly on Path B as **C-over-B**, or on Python/Kotlin/Cloud as **C-over-A**).

- **Lesson 0025 — Languages, Build Systems, 16 KB NDK & Android AI Bridge `[Core]` `[2027 Upgrade]`:**
  - C++ zero-copy tensor buffers, ARM `NEON` / `KleidiAI`, `CMake` + `Bazel`, **16 KB page-size NDK r28+ compliance** (Feb 2027 cutoff), Python export/eval harnesses.
  - Kotlin `2.5.0` bridge: `DirectByteBuffer` JNI, Coroutines/Flow, `onTrimMemory()`, **`MemoryBudgetManager`** (Android 17 QPR2), **`ADPF` / `PowerManager` thermal listeners**, `CameraX`/`ImageAnalysis`.
  - Layer 1 turnkey prototyping: `ML Kit GenAI` (**Gemini Nano** / AICore / `AgentRunner`), `Apple Foundation Models`, `MediaPipe Tasks`.
- **Lesson 0026 — On-Device Inference Runtimes `[Core + Optional Anchors]` `[2027 Upgrade]`:**
  - `[Core #1]` **LiteRT & LiteRT-LM:** `.litertlm`/`.tflite` (Gemma 3n/4, Phi-4-mini, Qwen3), `CompiledModel` (ML Drift GPU / NPU), MTP speculative decoding, `FunctionGemma`, `LLGuidance` constrained decoding.
  - `[Core #2]` **`llama.cpp` & `GGUF`:** `Q4_K_M` (~4.85 bpw), KV-cache sizing, `mmap` loading, official Android bindings.
  - `[Optional Secondary]` **`ExecuTorch 1.0+`** (`torch.export` → `.pte`, XNNPACK + Arm KleidiAI/SME2, Core ML, QNN, Ethos-U) & **`ONNX Runtime` + `ORT-GenAI`** (Execution Providers).
- **Lesson 0027 — Vendor Accelerators, NPU Delegates & TinyML `[Vendor + Path B Crossover]` `[2027 Upgrade]`:**
  - **Qualcomm QAIRT/QNN:** Hexagon HTP (`SM8450`–`SM8850` / 8 Elite Gen 5), AOT vs. on-device compilation, **op fallback debugging**.
  - **NVIDIA TensorRT / TensorRT-LLM / `Dynamo-Triton`:** layer fusion, auto-tuning, FP16/INT8/FP8 calibration, edge ensembles.
  - **Intel OpenVINO:** IR conversion & INT8 optimization for x86 edge PCs/cameras.
  - **TinyML (`<256 KB–2 MB RAM`):** `TFLu` + `CMSIS-NN` + Arm Ethos-U.
- **Lesson 0028 — Quantization, KV-Cache Math & Device Profiling `[Core Differentiator]` `[2027 Upgrade]`:**
  - PTQ vs. QAT, symmetric vs. asymmetric, per-channel vs. per-tensor, `FP16`/`FP8`/`INT8`/`INT4`/`Q4_K_M`, perplexity/F1/exact-match evals.
  - Exact KV-cache math, **GQA / sliding-window attention / prefix caching**, Flash Attention, compute-bound prefill vs. memory-bandwidth-bound decode, speculative decoding, pruning & distillation.
  - 7 mandatory benchmark metrics: TTFT, decode tok/s, peak PSS/RAM, cold load time, NPU % vs. CPU fallback ops, J/inference / battery drain, 15–30 min sustained thermal throttling (`edge-llm-bench` pattern).
- **Lesson 0029 — Hybrid Routing, On-Device RAG, Safety & Perception `[Core]` `[2027 Upgrade]`:**
  - Deterministic Smart Routing Gate (offline, privacy/PII scrubbing, complexity, latency SLA, battery/`ADPF` thermal state, API budget).
  - Local RAG (`sqlite-vec`/ObjectBox), prompt-injection guardrails & tool allowlists, CRA-aligned signed model OTA + delta patching + encrypted storage.
  - `[Optional C-over-B Bonus]` CV/Perception: OpenCV, lightweight object/pose/VLM models, `IMU + RGB/depth` sensor fusion, **ROS 2**.
- **Lesson 0030 — Path C Capstones & Cross-Engine Benchmarks `[Core]` `[2027 Upgrade]`:**
  - **Capstone A (Path C-over-B):** Multimodal vision/voice agent on ARM64 Linux/Android benchmarking 2+ runtimes (`LiteRT-LM` vs. `ExecuTorch` vs. `llama.cpp`/`ORT`) with reproducible TTFT, tok/s, RAM, fallback %, power, and 15-min thermal curves.
  - **Capstone B (Path C-over-A):** Hybrid Local↔Cloud Android SDK (Kotlin 2.5 + Python FastAPI) proving p50/p95 latency savings + cloud API cost reduction % at equal task accuracy.
