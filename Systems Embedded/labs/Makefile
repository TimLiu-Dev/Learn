CC := clang
CXX := clang++
CFLAGS := -std=c11 -Wall -Wextra -Werror -Wconversion -O1 -g -fsanitize=address,undefined
CXXFLAGS := -std=c++20 -fno-exceptions -Wall -Wextra -Werror -O1 -g -fsanitize=address,undefined

.PHONY: all test learn-c test-c test-cpp test-rust test-go test-e2e test-posix test-boot test-hw test-robotics clean

all: test

test: test-c test-cpp test-rust test-posix test-boot test-hw test-robotics
	@echo "\n✅ ALL CORE SYSTEMS & HARDWARE LABS PASSED (C11, C++20, Rust, POSIX, ARM Boot, HW Algos)!"

# Lesson 0000c: checks YOUR code in 00_first_c/first.c, so it fails until you finish it.
learn-c:
	$(CC) $(CFLAGS) 00_first_c/first.c 00_first_c/test_first.c -o 00_first_c/test_first
	./00_first_c/test_first

test-c:
	@echo "==> [Lab 00] Checking the reference solution..."
	$(CC) $(CFLAGS) 00_first_c/solution.c 00_first_c/test_first.c -o 00_first_c/test_solution
	./00_first_c/test_solution
	@echo "==> [Lab 01] Building & running C11 wire protocol + ASan/UBSan tests..."
	$(CC) $(CFLAGS) 01_c_bridge/packet.c 01_c_bridge/test_packet.c -o 01_c_bridge/test_packet
	./01_c_bridge/test_packet

test-cpp:
	@echo "==> [Lab 02] Building & running C++20 lock-free SPSC + register tests..."
	$(CXX) $(CXXFLAGS) 02_cpp20_telemetry/test_telemetry.cpp -o 02_cpp20_telemetry/test_telemetry
	./02_cpp20_telemetry/test_telemetry

test-rust:
	@echo "==> [Lab 03] Running Rust gateway unit tests..."
	cd 03_rust_gateway && cargo test
	@echo "==> [Lab 16] Testing the portable IMU driver with a simulated I2C bus..."
	cd 16_rust_sensor_hub && cargo test --locked

test-go:
	@echo "==> [Lab 04] (Optional) Running Go cloud ingestor race-detector tests..."
	cd 04_go_cloud_ingestor && go test -race ./...

test-posix:
	@echo "==> [Lab 06] Building & running POSIX shm_open/mmap + non-blocking AF_UNIX + sigaction..."
	$(CC) $(CFLAGS) 06_linux_posix_ipc/test_posix_ipc.c -o 06_linux_posix_ipc/test_posix_ipc
	./06_linux_posix_ipc/test_posix_ipc

test-boot:
	@echo "==> [Lab 07] Building & running ARM Cortex-M Reset_Handler .data/.bss verification..."
	$(CC) $(CFLAGS) 07_arm_cortex_m_boot/test_boot_layout.c -o 07_arm_cortex_m_boot/test_boot_layout
	./07_arm_cortex_m_boot/test_boot_layout
	@if command -v arm-none-eabi-gcc >/dev/null 2>&1; then \
		echo "    arm-none-eabi-gcc detected: linking real Thumb-2 ELF with cortex_m4.ld..."; \
		arm-none-eabi-gcc -mcpu=cortex-m4 -mthumb -nostdlib -ffreestanding -T 07_arm_cortex_m_boot/cortex_m4.ld 07_arm_cortex_m_boot/startup.c -o 07_arm_cortex_m_boot/firmware.elf; \
		arm-none-eabi-size 07_arm_cortex_m_boot/firmware.elf; \
	else \
		echo "    (Optional) Install arm-none-eabi-gcc via Homebrew to also emit firmware.elf from cortex_m4.ld."; \
	fi

test-hw:
	@echo "==> [Labs 08-11] Building & running Hardware Algorithm Labs (HardFault, Modbus, BME280, PID)..."
	$(CC) $(CFLAGS) 08_hardfault_decoder/test_hardfault.c -o 08_hardfault_decoder/test_hardfault
	./08_hardfault_decoder/test_hardfault
	$(CC) $(CFLAGS) 09_modbus_rtu/test_modbus.c -o 09_modbus_rtu/test_modbus
	./09_modbus_rtu/test_modbus
	$(CC) $(CFLAGS) 10_bme280_compensation/test_bme280.c -o 10_bme280_compensation/test_bme280
	./10_bme280_compensation/test_bme280
	$(CC) $(CFLAGS) 11_pid_controller/test_pid.c -lm -o 11_pid_controller/test_pid
	./11_pid_controller/test_pid

test-robotics:
	@echo "==> [Labs 12-14] Building & running FOC, protocol frames and flight-recorder logic..."
	$(CC) $(CFLAGS) 12_foc_svpwm/test_foc.c -lm -o 12_foc_svpwm/test_foc
	./12_foc_svpwm/test_foc
	$(CC) $(CFLAGS) 13_gnss_servo_frames/test_frames.c -o 13_gnss_servo_frames/test_frames
	./13_gnss_servo_frames/test_frames
	$(MAKE) -C 14_f411_flight_recorder test
	@echo "==> [Labs 17, 20, 24] Fieldbus node, Pi daemon and motor safety..."
	$(MAKE) -C 17_fieldbus_node test
	$(MAKE) -C 20_pi_merge_daemon test
	$(MAKE) -C 24_motor_safety test

test-e2e:
	@echo "==> [Lab 05] (Optional) Running Silicon-to-Cloud E2E simulation (C -> Rust -> Go)..."
	$(CC) $(CFLAGS) 01_c_bridge/packet.c 05_capstone_e2e/mcu_sim.c -o 05_capstone_e2e/mcu_sim
	./05_capstone_e2e/run_e2e.sh

clean:
	for d in 14_f411_flight_recorder 17_fieldbus_node 18_freertos_on_mac 20_pi_merge_daemon 24_motor_safety; do $(MAKE) -C $$d clean; done
	rm -f 00_first_c/test_first 00_first_c/test_solution 12_foc_svpwm/test_foc 13_gnss_servo_frames/test_frames 01_c_bridge/test_packet 02_cpp20_telemetry/test_telemetry 05_capstone_e2e/mcu_sim 06_linux_posix_ipc/test_posix_ipc 07_arm_cortex_m_boot/test_boot_layout 07_arm_cortex_m_boot/firmware.elf 08_hardfault_decoder/test_hardfault 09_modbus_rtu/test_modbus 10_bme280_compensation/test_bme280 11_pid_controller/test_pid
	cd 03_rust_gateway && cargo clean
	cd 16_rust_sensor_hub && cargo clean
