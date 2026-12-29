# Systems & Embedded Engineering Resources

## Knowledge

### Core Architecture, C/C++/Rust & RTOS
- [Guide: _Beej's Guide to C Programming_ — Brian "Beej" Hall](https://beej.us/guide/bgc/)
  Free and friendly first C text for someone who already programs. Use for Lessons 0000c to 0004d.
- [Book: _Computer Systems: A Programmer's Perspective (3rd Edition)_ — R. Bryant & D. O'Hallaron](https://csapp.cs.cmu.edu/)
  Gold-standard systems textbook for memory hierarchy, linking, assembly, and virtual memory.
- [Reference: _ST RM0383 (STM32F411) & RM0008 (STM32F103) Reference Manuals_ — STMicroelectronics](https://www.st.com/resource/en/reference_manual/rm0383-stm32f411xce-advanced-armbased-32bit-mcus-stmicroelectronics.pdf)
  Primary register-level truth for RCC, GPIO, SPI, I2C, TIM1/quadrature, DMA, and bxCAN.
- [Reference: _ARM Cortex-M4 Generic User Guide (HardFault / CFSR / SCB)_ — Arm](https://developer.arm.com/documentation/dui0553/latest/)
  Authoritative specification for exception frame stacking, `CFSR`, `HFSR`, `MMFAR`, and `BFAR`.
- [Book: _Mastering the FreeRTOS Real Time Kernel_ & _ESP-IDF FreeRTOS SMP Guide_](https://docs.espressif.com/projects/esp-idf/en/stable/esp32s3/api-reference/system/freertos_idf.html)
  Primary references for single-core RTOS primitives, dual-core `xTaskCreatePinnedToCore`, and `TWAI`.
- [Documentation: _Zephyr Project, nRF Connect SDK (nRF54L15-DK) & MCUboot / TF-M_](https://docs.nordicsemi.com/bundle/ncs-latest/page/nrf/index.html)
  Official documentation for `west`, `sysbuild`, DeviceTree, BLE GATT, `native_sim`/Twister, `MCUboot`, and `PSA Crypto`.
- [Documentation: _The Embedded Rust Book, `embassy.dev`, `esp-hal` & `probe-rs`_](https://probe.rs/docs/)
  Authoritative guides for `no_std`, `embedded-hal` v1.0, async executors, RISC-V `esp-hal`, and `defmt` RTT debugging.

### Hardware Datasheets, Buses & PCB Design
- [Datasheets: _Bosch BME280, ST LSM6DSV16X, TI INA226, TI SN65HVD230 & Modbus RTU Over Serial Line_](https://www.modbus.org/file/secure/modbusoverserial.pdf)
  Primary sensor/transceiver specs (`WHO_AM_I` registers, compensation formulas, 120Ω termination, 3.5-char silence timing).
- [Documentation: _KiCad Documentation & OpenOCD User's Guide_](https://docs.kicad.org/)
  Official references for 4-layer PCB schematic/layout, DFM exports, SWD flashing, and `CPUTAPID` overrides.

### Embedded Linux, AOSP 17 & Cuttlefish
- [Documentation: _The Linux Kernel Documentation (I2C, Char Devices, hwmon, DMA)_ — kernel.org](https://docs.kernel.org/)
  Primary kernel API reference alongside Raspberry Pi 4 bootloader/Device Tree docs.
- [Book: _The Linux Programming Interface_ — M. Kerrisk](https://man7.org/tlpi/)
  Authoritative POSIX reference for `AF_UNIX` sockets, `epoll`, `shm_open`/`mmap`, signals, and daemons.
- [Documentation: _The Buildroot User Manual & Yocto Project Mega-Manual_](https://buildroot.org/docs.html)
  Primary guides for reproducible custom Embedded Linux images (`meta-raspberrypi` for Yocto stretch).
- [Documentation: _AOSP Architecture, AIDL HALs, Cuttlefish & VTS_ — Google](https://source.android.com/docs/core/architecture/aidl/aidl-hals)
  Official specification for AOSP builds, Cuttlefish virtual devices, `@VintfStability` C++/Rust AIDL HALs, `sepolicy`, and VTS.

### Robotics, Perception & Energy (Phases 7–9)
- [Documentation: _ROS 2 Lyrical_ — Open Robotics](https://docs.ros.org/en/lyrical/)
  Official tutorials for nodes, QoS, TF2 and bags. Use for Phase 8.
- [Documentation: _Nav2_](https://docs.nav2.org/) & [_Gazebo Jetty_](https://gazebosim.org/docs/jetty/)
  First-party guides for navigation and simulation.
- [Documentation: _SimpleFOC_](https://docs.simplefoc.com/)
  Clear explanation of FOC and the exact driver board in the kit. Use to check your own maths in Phase 7.
- [Course: _Nordic Developer Academy_](https://academy.nordicsemi.com/)
  Free courses on nRF Connect SDK, Bluetooth LE and PPK2 power measurement. Use for Phases 4, 6 and 9.

### Optional / Extended Tracks (Preserved)
- [Documentation: _Android Automotive OS (AAOS) & VHAL_ — Google](https://source.android.com/docs/automotive/vhal)
- [Documentation: _Eclipse Mosquitto / MQTT v5 & TimescaleDB_](https://mosquitto.org/documentation/)

## Wisdom (Communities)
- [Open Robotics Discourse](https://discourse.openrobotics.org/) — ROS 2 and Gazebo announcements and design discussion.
- [Robotics Stack Exchange](https://robotics.stackexchange.com/) — Specific ROS 2, SLAM and Nav2 questions.
- [r/embedded](https://reddit.com/r/embedded) — Hardware triage, schematic/PCB reviews, and firmware career advice.
- [Nordic DevZone](https://devzone.nordicsemi.com/) — Official Q&A for `nRF54L15-DK`, nRF Connect SDK, MCUboot, and TF-M.
- [ESP32 Forum & `esp-rs` Matrix](https://esp32.com/) — Practical help for `ESP32-S3`/`C3`, PSRAM constraints, and `esp-hal`.
- [Rust Embedded Matrix (`#rust-embedded:matrix.org`)](https://matrix.to/#/#rust-embedded:matrix.org) — `probe-rs`, `defmt`, and `embassy` troubleshooting.
- [AOSP Building Google Group](https://groups.google.com/g/android-building) — AOSP builds, Cuttlefish, SELinux, and AIDL HALs.
