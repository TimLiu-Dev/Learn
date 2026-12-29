# Lab 16: Rust sensor hub (Lessons 0026b and 0026c)
`lsm6dsv16x/` is the portable IMU driver, `stm32-hub/` the STM32F411 display hub, `c3-publisher/` the ESP32-C3 Wi-Fi sender.
```bash
cargo test                                   # driver tests on your Mac, no board needed
# Boards need rustup and probe-rs. Homebrew Rust has no chip targets and hides rustup: brew uninstall rust
rustup target add thumbv7em-none-eabihf riscv32imc-unknown-none-elf
(cd stm32-hub && cargo run --release)        # build, flash over CMSIS-DAP, show defmt log
export WIFI_SSID=... HOST_IP=192.168.1.20    # 2.4 GHz network, and your laptop's address
read -rs WIFI_PASSWORD; export WIFI_PASSWORD # typed, so it stays out of the shell history
(cd c3-publisher && cargo run --release)     # USB-C cable only
nc -ul 9000                                  # on the laptop, in a second window
```
C3 wiring: IMU SDA `GPIO5`, SCL `GPIO6`, INT1 `GPIO7`. STM32 wiring is the same as Lab 14.
**Status:** host tests pass and both images compile and link. Neither has run on a board yet.
