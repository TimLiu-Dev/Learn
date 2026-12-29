# Embedded Systems (Path B) & On-Device AI (Path C) Resources

Curated primary documentation verified live for 2026/2027. Only trustworthy, authoritative primary sources are listed here.

## Knowledge

### Phase 0–1 — Architecture, C, C++ & Optional Rust
- [Guide: _Beej's Guide to C Programming_](https://beej.us/guide/bgc/) — [Pointers](https://beej.us/guide/bgc/html/split/pointers.html)
  Clear, modern C17 fundamentals (pointers, arrays, strings, structs, function pointers, headers, undefined behavior) for developers coming from managed languages. Use for: Lessons 0001–0007.
- [Reference: _cppreference.com_](https://en.cppreference.com/) — [C Pointer Arithmetic](https://en.cppreference.com/w/c/language/operator_arithmetic) · [C `volatile`](https://en.cppreference.com/w/c/language/volatile)
  Definitive reference for C11/C17/C23 and C++20/23 semantics, atomics, memory ordering, and standard library. Use for: looking up exact language rules instead of guessing.
- [Manual: _Armv7-M Architecture Reference Manual_](https://developer.arm.com/documentation/ddi0403/latest)
  Official Cortex-M instruction set, NVIC, MPU, and fault register specification (`CFSR`, `HFSR`, `MMFAR`, `BFAR`). Use for: Lessons 0003, 0004, 0007.
- [Blog: _Interrupt_ by Memfault](https://interrupt.memfault.com/)
  Production firmware engineering deep dives (linker scripts, Cortex-M HardFault debugging, DMA, watchdogs, CI/testing, OTA). Use for: Lessons 0002–0015 & 0023–0024.
- [Framework: _Unity_](https://github.com/ThrowTheSwitch/Unity), [_CMock_](https://github.com/ThrowTheSwitch/CMock) & [_GoogleTest_](https://google.github.io/googletest/)
  Industry-standard host-side unit testing and mocking frameworks for C and C++. Use for: Lesson 0008.
- [Book: _The Embedded Rust Book_ — Rust Embedded Working Group](https://docs.rust-embedded.org/book/)
  Official bare-metal Rust guide covering `#![no_std]`, ownership for hardware registers, and peripherals. Use for: Lesson 0010 (`[Optional / Later]`).

### Phase 2 — RTOS, Protocols, Simulation & MCU Bootloaders
- [Docs: _Zephyr Project Documentation_](https://docs.zephyrproject.org/) & [Getting Started](https://docs.zephyrproject.org/latest/develop/getting_started/index.html)
  Primary source for `west`, Devicetree, `Kconfig`, threads, `ztest`/`twister`, and Zephyr `4.5.0` / `3.7.0 LTS3` (including `west spdx` SBOM tooling). Use for: Lesson 0014.
- [Docs: _Renode Documentation_](https://renode.readthedocs.io/)
  Antmicro's open-source multi-node simulation framework for STM32/nRF/ARM/RISC-V firmware and virtual sensors. Use for: simulation-first Phase 2 & Path B Capstone 1.
- [Docs: _Nanopb_](https://nanopb.github.io/) & [Spec: _CBOR (RFC 8949)_](https://www.rfc-editor.org/info/rfc8949)
  Lightweight binary serialization formats for MCU↔Linux wire protocols. Use for: Lesson 0013.
- [Repo: _littlefs_](https://github.com/littlefs-project/littlefs)
  Fail-safe, wear-leveled flash filesystem designed for power-loss-resilient MCUs. Use for: Lesson 0015.
- [Docs: _MCUboot Documentation_](https://docs.mcuboot.com/)
  Official secure bootloader specification for 32-bit MCUs (signed images, A/B swap, rollback protection). Use for: Lessons 0015 & 0023.
- [Docs: _FreeRTOS_](https://www.freertos.org/)
  Official FreeRTOS portal. Use for: Optional/Later FreeRTOS comparison in Lesson 0014.

### Phase 3 — Embedded Linux, Kernel, Yocto, OTA & Observability
- [Training: _Bootlin Embedded Linux, Kernel & Yocto Training Materials_](https://bootlin.com/docs/) ([GitHub](https://github.com/bootlin/training-materials))
  Free, open-source industry-standard slides and labs covering Linux systems programming, U-Boot, Device Tree, kernel drivers, and Yocto. Use for: Lessons 0016–0020.
- [Docs: _Yocto Project Documentation_](https://docs.yoctoproject.org/)
  Official docs for layers, BitBake recipes, SDKs, SPDX SBOMs, and LTS branches (`6.0 "Wrynose"` LTS to Apr 2030; `5.0 "Scarthgap"` LTS to Apr 2028). Use for: Lesson 0018.
- [Docs: _RAUC Documentation_](https://rauc.readthedocs.io/)
  Official docs for atomic A/B slot-based Linux OTA updates with U-Boot fallback integration. Use for: Lesson 0018 & Capstone 1.
- [Docs: _Linux Kernel Locking & RT-Mutex Types_](https://www.kernel.org/doc/html/latest/locking/locktypes.html) & [Realtime-Linux.org](https://realtime-linux.org/)
  Authoritative mainline `PREEMPT_RT` documentation (`Linux 6.12 LTS`, `6.18 LTS`, `7.3 LTS`). Use for: Lesson 0019.
- [Docs: _bpftrace_](https://bpftrace.org/)
  Official high-level eBPF tracing language guide for low-overhead live Linux observability. Use for: Lesson 0020.

### Phase 4–5 — AOSP 17, 16 KB Pages, Perfetto & Automated HIL
- [Docs: _Android Open Source Project (AOSP)_](https://source.android.com/) — [Setup](https://source.android.com/docs/setup/build/initializing) · [Build](https://source.android.com/docs/setup/build/building) · [Cuttlefish](https://source.android.com/docs/devices/cuttlefish)
  Primary source for building AOSP 17 and running the Cuttlefish virtual device locally. Use for: Lesson 0021 & Capstone 2.
- [Docs: _AOSP Architecture: HAL_](https://source.android.com/docs/core/architecture/hal) & [AIDL Overview](https://source.android.com/docs/core/architecture/aidl/overview)
  Authoritative specs for Stable AIDL HALs, versioning, VINTF, and IPC backends (C++, Java/Kotlin, Rust). Use for: Lesson 0021.
- [Docs: _Android 16 KB Page Size Guide_](https://developer.android.com/guide/practices/page-sizes)
  Official NDK r28+ and AOSP guide for the Feb 1, 2027 Google Play 16 KB page-size mandate. Use for: Lessons 0021 & 0025.
- [Docs: _Perfetto Tracing_](https://perfetto.dev/docs/)
  Production tracing for Linux kernel (`ftrace`) and Android platform latency. Use for: Lessons 0020, 0021 & Capstones.
- [Docs: _Labgrid Documentation_](https://labgrid.readthedocs.io/)
  Python-based embedded board/CI Hardware-in-the-Loop test automation controller. Use for: Lesson 0022.

### Phase 6 — Security, EU CRA 2027 & Safety Standards
- [Official EU Portal: _Cyber Resilience Act (CRA)_](https://digital-strategy.ec.europa.eu/en/policies/cyber-resilience-act) & [Regulation (EU) 2024/2847](https://eur-lex.europa.eu/eli/reg/2024/2847/oj)
  Primary legal source for Sept 11, 2026 retroactive Art. 14 reporting and Dec 11, 2027 full compliance / CE marking. Use for: Lesson 0023.
- [Docs: _Trusted Firmware-A (TF-A)_](https://trustedfirmware-a.readthedocs.io/) & [_OP-TEE Documentation_](https://optee.readthedocs.io/)
  Official Arm Cortex-A Chain of Trust and TrustZone TEE docs. Use for: Lesson 0023.
- [Site: _MISRA C_](https://misra.org.uk/)
  Official portal for safety-critical C coding guidelines. Use for: Lesson 0023.

### Path C — On-Device & Android AI Runtimes
- [Docs: _Kotlin Language_](https://kotlinlang.org/) & [ML Kit GenAI / Gemini Nano](https://developer.android.com/ai/gemini-nano)
  Official Android/Kotlin references (Kotlin `2.5.0`) and turnkey AICore / `AgentRunner` APIs. Use for: Lesson 0025.
- [Docs: _Google AI Edge / LiteRT_](https://ai.google.dev/) & [LiteRT-LM on GitHub](https://github.com/google-ai-edge/LiteRT-LM)
  Official docs for LiteRT (`CompiledModel`, ML Drift GPU), `.litertlm`, Gemma 4, MTP speculative decoding, `LLGuidance`, and FunctionGemma. Use for: Lessons 0025–0026.
- [Repo: _llama.cpp_](https://github.com/ggml-org/llama.cpp)
  Official portable C/C++ LLM inference engine (`GGUF`, `Q4_K_M`, `mmap`, Android bindings). Use for: Lessons 0026 & 0028.
- [Docs: _PyTorch ExecuTorch 1.0_](https://pytorch.org/executorch/)
  Official GA docs covering `torch.export` → `.pte`, XNNPACK + Arm KleidiAI/SME2, Qualcomm QNN, Core ML, and Arm Ethos-U. Use for: Lesson 0026.
- [Docs: _ONNX Runtime_](https://onnxruntime.ai/docs/)
  Cross-platform interchange format and Execution Providers (`ORT-GenAI`, CUDA, TensorRT, OpenVINO, QNN). Use for: Lesson 0026.
- [Docs: _NVIDIA TensorRT-LLM_](https://nvidia.github.io/TensorRT-LLM/) ([Developer Portal](https://developer.nvidia.com/tensorrt-llm)) & [_OpenVINO Toolkit_](https://docs.openvino.ai/)
  Vendor edge accelerator docs for Jetson/GPU (`Dynamo-Triton`) and Intel x86 edge platforms. Use for: Lesson 0027.

## Wisdom (Communities)

*User preference: **solo study**. Do not actively suggest joining communities unless the user asks for external feedback or career reviews.*

- [r/embedded](https://www.reddit.com/r/embedded/) *(parked — passive reference archive only)*

## Gaps

- **Vendor Bus Specs & Paid Standards** — Official NXP I2C / Bosch CAN-FD / USB 2.0 PDFs, Qualcomm QAIRT/QNN SDK portal, and non-paywalled `ISO 26262`/`IEC 62304`/`IEC 61508`/`ISO/SAE 21434`/`IEC 62443` primers can be added when starting those deep dives.
