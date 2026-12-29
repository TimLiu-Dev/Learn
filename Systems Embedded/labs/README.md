# Local Systems & Embedded Labs (Real Compilers & Hardware Algorithms)

The HTML lessons give you quick conceptual checks and retrieval quizzes. **This `./labs/` workspace is where you verify real C11, C++20, and Rust systems code** on your MacBook Pro (`clang`, `clang++`, `rustc`/`cargo`, `make`) with `-Wall -Wextra -Werror -Wconversion` and ASan/UBSan before flashing physical boards.

## Your first C (Lesson 0000c)

```bash
make learn-c      # tests YOUR code in 00_first_c/first.c, so it fails until you finish
```

## Core Lab Suite

```bash
cd labs
make test
```

| Lab | Stack & Compiler Flags | What It Teaches |
| :--- | :--- | :--- |
| `00_first_c` | C11 (`-Wall -Wextra -Werror -Wconversion -fsanitize=address,undefined`) | Functions, arrays, strings and returning a value through a pointer |
| `01_c_bridge` | C11 (`-Wall -Wextra -Werror -Wconversion -fsanitize=address,undefined`) | CRC-16-CCITT, big-endian 16-byte wire framing, safe buffer bounds |
| `02_cpp20_telemetry` | Modern C++20 (`-std=c++20 -fno-exceptions -Wall -Wextra -Werror`) | `constexpr` register bitfields, `std::span`, cache-aligned SPSC atomic ring buffer |
| `03_rust_gateway` | Rust (`cargo test`, `#![no_std]` core parser + host tests) | Zero-copy slice parsing, `Option`/`Result`, CRC verification |
| `06_linux_posix_ipc` | C11 POSIX (`-fsanitize=address,undefined`) | `shm_open`/`mmap`, non-blocking `AF_UNIX` `EAGAIN`/`poll()`, `sigaction` |
| `07_arm_cortex_m_boot` | C11 + GNU `.ld` (`arm-none-eabi-gcc` optional) | ARM Cortex-M4 vector table, `cortex_m4.ld` linker script, `.data`/`.bss` `crt0` |
| `08_hardfault_decoder` | C11 (`-fsanitize=address,undefined`) | Cortex-M stacked exception frame (`PC`) & `CFSR` fault-bit decoding |
| `09_modbus_rtu` | C11 (`-fsanitize=address,undefined`) | Modbus RTU CRC-16 (`0xA001`) + little-endian frame verification |
| `10_bme280_compensation` | C11 (`-fsanitize=address,undefined`) | Bosch BME280 datasheet 32-bit fixed-point temperature and pressure compensation |
| `11_pid_controller` | C11 (`-fsanitize=address,undefined`) | Closed-loop anti-windup PID step + `INA226` overcurrent kill-switch |
| `12_foc_svpwm` | C11 (`-fsanitize=address,undefined`) | Inverse Park, SVPWM and a voltage-limited virtual spring |
| `13_gnss_servo_frames` | C11 (`-fsanitize=address,undefined`) | UBX, NMEA and Feetech servo checksums |
| `14_f411_flight_recorder` | C11 host tests + `arm-none-eabi-gcc` firmware | UART, SPI+DMA OLED, I2C+EXTI IMU, encoder and ring buffer from registers |
| `16_rust_sensor_hub` | Rust workspace (`cargo test --locked`) | Portable async IMU driver with bus tests, plus STM32 and ESP32-C3 firmware |
| `17_fieldbus_node` | C++20 host tests + ARM firmware | bxCAN driver and a Modbus RTU slave for the Blue Pill |
| `20_pi_merge_daemon` | C11 POSIX (`-fsanitize=address,undefined`) | `poll()` loop, frame recovery and a TCP server |
| `24_motor_safety` | C11 host tests + ARM firmware | Encoder speed loop, INA226 `ALERT` and the TIM1 break input |

## Labs with their own toolchain

| Lab | Needs | Try it without a board |
| :--- | :--- | :--- |
| `18_freertos_on_mac` | Only `clang`. The first run downloads the FreeRTOS kernel | `make -C 18_freertos_on_mac run` |
| `19_zephyr_node` | Zephyr 4.4 | Unit test in QEMU (Lesson 0012e) |
| `22_s3_dashboard` | ESP-IDF v6.1 | Build only (Lesson 0011b) |
| `23_signed_telemetry` | Zephyr 4.4 | Runs completely in QEMU (Lesson 0037a) |
| `25_dfu_client` | Your Android app | Compile only (Lesson 0037b) |

**Copy the Zephyr and ESP-IDF labs to a path without spaces before you build,** for example `cp -R 19_zephyr_node ~/zephyr_node`. This course folder has a space in its name, and those tools cannot handle that.

## Hardware Labs (need a board)

```bash
make -C 14_f411_flight_recorder flash    # STM32F411 over CMSIS-DAP (Lesson 0004e)
make -C 15_ina226_driver                 # on the Raspberry Pi 4 (Lesson 0019a)
```

**Tested so far:** All host tests pass. The firmware in Labs 16, 17, 19, 22, 23 and 24 compiles. Labs 23 and 24 also ran in QEMU, and Lab 24 stopped correctly at its missing sensor. Lab 14 builds without warnings, and its boot, UART and missing-sensor paths ran in QEMU. Lab 15 compiles against Linux 6.12 arm64 headers, and its overlay passes `dtc`. **Nothing in this folder has run on a physical board yet.** You will be the first.

## Optional / Archived Cloud Labs
If you also explore the optional Cloud/Go extension (`0028b`–`0028c`, `0035a`), run:
```bash
make test-go test-e2e
```

## Target Hardware Toolchains (macOS vs ROG Flow Z13 Linux)
- **macOS (`MacBook Pro M5 Max`):** `brew install --cask gcc-arm-embedded`, then `brew install open-ocd tio probe-rs-tools cmake qemu`. (Use the cask: the plain `arm-none-eabi-gcc` formula can leave out the C library.) Also Nordic nRF Connect SDK (`west`), ESP-IDF, and [rustup](https://rustup.rs/) with `rustup target add thumbv7em-none-eabihf riscv32imc-unknown-none-elf`.
- **Linux (`ROG Flow Z13`):** Buildroot / Yocto (`meta-raspberrypi`) for Phase 5A and AOSP 17 + Cuttlefish KVM for Phase 5B.
