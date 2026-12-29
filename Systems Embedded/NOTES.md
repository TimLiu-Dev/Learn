# Notes & User Preferences

## Learner Profile
- **Background:** BSEE degree + commercial Android/Kotlin software engineering on physical fitness console hardware (Kotlin/Compose, legacy Java, Unix domain socket IPC, Android system services, AOSP IME integration).
- **Refresher Need:** Forgotten or only partially learned parts of BSEE electronics (pull-ups, RC rise time, logic-level safety, differential termination, scope/DMM probing) and low-level Android/Linux IPC (`AF_UNIX` framing, `SystemService` vs HAL boundaries, IME plumbing). Covered explicitly in the **Prerequisites & Refresher** section (`0000a`–`0000b`).
- **Initial Low-Level Gap:** Needs structured ramp-up in C11, C++20/23, Rust (`no_std` / `embassy` / `esp-hal`), bare-metal registers, RTOS internals, Linux kernel drivers, and AOSP 17 platform builds.

## Curriculum Decisions & Preferences
- **Language & Hardware Progression:**
  - *Prep / Language Bridges (Keep Intact):* Track 00 (`0001`–`0004d`), C++ Bridge (`0012a`–`0012d`), Rust Bridge (`0024a`–`0024d`). Prep now opens with `0000c` (first C programs) and ends with `0004e` (first flash); allow 3–4 weeks before Week 1.
  - *Part A (Weeks 1–32, Mid-Level Gate; Job Search at Weeks 20–21):* Phase 1 Bare-Metal C (`STM32F411`) → Phase 2 C++20 + CAN/RS485 (`2x Blue Pill`) → Phase 3 Embedded Rust (`STM32F411` + `ESP32-C3`) → Phase 4 Zephyr (`nRF54L15-DK`) + FreeRTOS SMP (`ESP32-S3`) → Phase 5A Linux (`Pi 4`) → Phase 5B AOSP 17 (`ROG Flow Z13` + Cuttlefish).
  - *Part B (pick one focus first):* Phase 6 Secure boot/OTA (`0028e`, `0037`) → Phase 7 Motors and FOC (`0038`, `0038a`–`b`) → Phase 8 ROS 2 and perception (`0038c`–`f`) → Phase 9 Energy and memory (`0038g`–`h`) → Phase 10 KiCad (`0039`).
- **Hardware Cart Sync:** **44 line items / 51 units** (¥2,094.68 for 43 of them, plus about ¥20–30 for the Blue Pills), plus RealSense and PPK2 bought in the US. Motor power comes from the Mean Well 12 V supply through the XL4015, never from an MB-102.
- **Navigation & Capstone Alignment:** Sequential lesson header/footer navigation follows the 2027 Part A → Part B roadmap order; The Playbook (`0036`) sits at the end of Phase 4, when applications start. Capstone (`0033`–`0035`) aligns directly to `Pi 4 + AOSP 17 Cuttlefish + vendor.dev.hardware.fitnesstelemetry`.
- **Pacing Adjustments Applied:**
  - **Phase 1 Buffer:** Stage Core drivers (`SSD1306`, `LSM6DSV16X`, `EC11`) in Weeks 1–4 and `BME280` + `FatFs` MicroSD in Week 5 so a shared-SPI MicroSD hardware issue doesn't block Phase 2.
  - **Phase 5A Buildroot-First:** Use **Buildroot** for rapid Phase 5A iteration on the Pi 4; treat full **Yocto** (`meta-raspberrypi`) customization as Week 25 stretch / post-Phase 5B polish.
- **Phase 5B AIDL HAL Standard:** Side-by-side **C++ and Rust** implementations for `@VintfStability` `vendor.dev.hardware.fitnesstelemetry` on AOSP 17 Cuttlefish.
- **Preserved Optional / Deferred Tracks (Do Not Delete):**
  - Go Cloud & MQTT (`0028b`, `0028c`, `labs/04_go_cloud_ingestor`, `reference/0007`)
  - AAOS VHAL, ISO 26262 & Hypervisors (`0030`–`0032`)
  - Protobuf (`0028a`), Linux verified boot (`0020d`), signals and udev (`0020h`), cloud capstone (`0035a`)
  - Rust in Linux Kernel (`0027`), `bpftrace` (`0020c`), `PREEMPT_RT` (`0020i`), Android NDK/JNI (`0020e`)
- **Host Split:** macOS (`MacBook Pro M5 Max`) runs firmware toolchains (`arm-none-eabi-gcc`, `probe-rs`, `west`, `esp-idf`, `clang`, `cargo`) and `./labs/` (`make test`); Linux (`ROG Flow Z13`) runs Buildroot/Yocto and AOSP 17 + Cuttlefish KVM.

## Instructional Design Guidelines
- **Zone of Proximal Development (ZPD):** Explain electrical and memory concepts cleanly before hardware wiring; warn explicitly about irreversible hardware traps (e.g., `nRF54L15-DK` 1.8V default I/O, `CP2102` 5V level vs Pi 4, `ESP32-S3` `GPIO35–37` octal PSRAM, real ESP32 eFuses).
- **Quiz Rule:** All multiple-choice options must maintain identical word counts and balanced character lengths so formatting gives no unintended cues.
- **In-lesson code box:** It only matches patterns (67 of 75 solutions still passed with their lines reversed). Judge real skill by `./labs`, bench captures and code the learner explains.
- **Hardware honesty:** No firmware lab (14 to 24) has run on a physical board. Expect small fixes at first bring-up and record them here.

## Version Pins (checked December 2026, re-check at the start of each phase)
- Zephyr/Nordic: nRF Connect SDK `v3.4.x` LTS (Zephyr 4.4), sysbuild + DTS partitions.
- AOSP: `aosp_current` release config (QPR2 = `cp4a`; `cp2a` is the June 2026 release). Android 18 is expected around the start of Phase 5B.
- Robotics: ROS 2 Lyrical + Gazebo Jetty on Ubuntu 26.04. Linux: Yocto 6.0 LTS, Buildroot 2025.02.x LTS. ESP-IDF 6.x, `esp-hal` 1.3.

## Lesson Backlog (write each one when the learner reaches that phase)
- **Phase 5A:** a complete `BR2_EXTERNAL` tree that builds the INA226 driver (Lab 15) and the merge daemon (Lab 20) into one image. Lesson 0020b explains the idea. Number 21 in `labs/` is kept free for it.
- **Phase 7:** firmware for the FOC motor (`0038a`, start from Lab 24) and the two CAN-FD programs (`0038b`). The labs hold only the tested maths. The learner writes the rest, with review.
- **Phases 8 and 9:** have `0038c`, `0038e` to `0038h` checked again before starting them. The other hands-on lessons had a second, independent review in December 2026.
- **After the first bench sessions:** correct any lab that behaves differently on a real board. None of the firmware has run on hardware yet.
