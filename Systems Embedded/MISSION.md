# Mission: End-to-End Embedded Systems, Robotics & AOSP Platform Engineering (2027 Roadmap)

## Why
Stack deterministic bare-metal firmware, real-time operating systems, and Embedded Linux underneath an existing BSEE + commercial Android/Kotlin background (physical fitness console hardware, Unix domain sockets, system services, AOSP IME) to become competitive for Mid-Level Embedded / Android Platform / Robotics / Edge Systems roles by Weeks 20–21, then advance to Senior Systems mastery.

## Success looks like
- **Prep (3–4 weeks before Week 1):** Writes, compiles and debugs small C programs without help (`make -C labs learn-c` passes), and has flashed known-good firmware to the STM32F411.
- **Prerequisites Refreshed:** Solid fluency in BSEE bench electronics (1.8V/3.3V/5V logic levels, open-drain pull-ups, decoupling, differential pairs, DMM/oscilloscope probing) and Android/Linux IPC (`AF_UNIX` sockets, `SystemService` boundaries, `adb`/`logcat`, AOSP IME IPC).
- **Phase 1 — Bare-Metal C (`STM32F411CEU6`):** Write zero-HAL register drivers (SPI+DMA `SSD1306` OLED, `BME280`, I2C+EXTI `LSM6DSV16X` into SPSC ring buffer, `EC11` timer quadrature, `FatFs` MicroSD), linker scripts, startup code, and `HardFault` (`CFSR`) decoders verified with `24MHz` logic analyzer & `DSO2512G`.
- **Phase 2 — Modern C++20/23 & Fieldbuses (`2x STM32F103C8T6`):** Zero-overhead C++ abstractions (`constexpr`, `std::span`, CRTP/concepts, `-fno-exceptions -fno-rtti`), 1 Mbps `bxCAN` (`SN65HVD230`) decoded live with a `.dbc` file through the `MKS CANable`, and half-duplex `RS485` / Modbus RTU (`SP3485`).
- **Phase 3 — Embedded Rust (`STM32F411` + `ESP32-C3`):** Cross-architecture `no_std` + `embassy-rs` / `esp-hal` async firmware sharing `embedded-hal` v1.0 crates, RISC-V trap handling (`mtvec`/`mcause`), `probe-rs` + `defmt` RTT logging, and `embedded-hal-mock` tests.
- **Phase 4 — Production RTOS (`nRF54L15-DK` + `ESP32-S3`):** Zephyr RTOS (`west`, `sysbuild`, DeviceTree, BLE GATT, Shell, `native_sim`/Twister) + FreeRTOS SMP (`xTaskCreatePinnedToCore`, `TWAI` CAN, LVGL on `ST7789` TFT via PSRAM DMA) + `PPK2` and `INA226` power profiling. *(Job Search Trigger: Weeks 20–21)*
- **Phase 5A — Embedded Linux (`Raspberry Pi 4 8GB`):** Pi 4 boot chain vs SPL/TF-A/U-Boot, `.dtbo` Device Tree overlays, out-of-tree Linux I2C char driver (`/dev/telemetry_sensor` vs mainline `ina2xx`), CAN-FD on `can0` (`MCP2518FD`), a userspace socket daemon, and reproducible Buildroot (+ Yocto stretch) images.
- **Phase 5B — AOSP 17 Platform (`ROG Flow Z13 Linux` + Cuttlefish):** Build & boot AOSP 17 Cuttlefish, implement `@VintfStability` `vendor.dev.hardware.fitnesstelemetry` AIDL HAL side-by-side in **C++ and Rust**, `init.rc`, `sepolicy`, VINTF, VTS tests, and Kotlin Compose system dashboard.
- **Part B (Phases 6–10, choose one focus first):**
  - **6 Security:** `MCUboot` + `TF-M` + PSA Crypto, BLE DFU that rejects bad images, `ESP32-S3` virtual eFuses.
  - **7 Motor control:** `TIM1` dead-time PWM, closed-loop PID and fault injection, voltage-mode BLDC FOC, smart servo and a 1 kHz CAN-FD joint loop.
  - **8 Robotics:** ROS 2 Lyrical, 1PPS time sync, LiDAR and depth SLAM on a handheld rig, Nav2 and sim-to-real in Gazebo Jetty.
  - **9 Energy and memory:** PPK2 budgets with an absolute µA target, firmware footprint, zero-copy IPC and mJ per frame.
  - **10 Hardware:** `KiCad` 4-layer carrier PCB and a full bring-up report.

## Constraints
- **Pacing:** ~12–15 focused hours/week alongside full-time engineering work (~32 weeks for Part A; Part B afterward).
- **Physical Hardware Lab:** 44-item (51-unit) Taobao kit, plus `RealSense D435i/D435` and `Nordic PPK2` bought in the US, and the existing `Raspberry Pi 4 (8GB)`, `MacBook Pro M5 Max` and `ROG Flow Z13` (128 GB, Linux). Wiring rules and voltage traps are in `reference/0008`; motors, ROS 2 and energy are in `reference/0009`.
- **Engineering Discipline Every Phase:** Host unit tests (Unity/Ceedling, GoogleTest, `cargo test`, `native_sim`/Twister), GitHub Actions CI, GDB/logic-analyzer/scope evidence, and README wiring + pinned version docs.

## Out of scope (for Part A Core Gate)
- Legacy 8-bit microcontrollers (Arduino AVR, 8051, PIC) and deprecated Android HIDL.
- Heavy enterprise Java/Spring Boot backends.
- Optional / Post-Gate specializations (preserved in workspace): AAOS VHAL/Hypervisors (`0030`–`0032`), Cloud MQTT/Go Ingestor (`0028b`–`0028c`), and Kernel Rust (`0027`).
