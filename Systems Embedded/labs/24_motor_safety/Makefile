# make test  = host tests;  make = firmware.elf;  make flash = program the STM32F411
R      := ../14_f411_flight_recorder
CFLAGS := -std=c11 -mcpu=cortex-m4 -mthumb -mfloat-abi=soft -ffreestanding -Os -g \
          -Wall -Wextra -Werror -Wconversion -ffunction-sections -fdata-sections
SRC    := main.c $(R)/startup.c $(R)/drivers/uart.c

firmware.elf: $(SRC) motor_math.h
	arm-none-eabi-gcc $(CFLAGS) $(SRC) -nostartfiles -Wl,--gc-sections,--fatal-warnings -T ../07_arm_cortex_m_boot/cortex_m4.ld -lgcc -lc -o $@
	arm-none-eabi-size $@
test:
	clang -std=c11 -Wall -Wextra -Werror -Wconversion -g -fsanitize=address,undefined test_motor.c -lm -o test_motor
	./test_motor
flash: firmware.elf
	openocd -f interface/cmsis-dap.cfg -f target/stm32f4x.cfg -c "program firmware.elf verify reset exit"
clean:
	rm -rf firmware.elf test_motor test_motor.dSYM
.PHONY: test flash clean
