# make          build firmware.elf and firmware.bin
# make test     run the host tests (no board needed)
# make flash    program the board through CMSIS-DAP
CC     := arm-none-eabi-gcc
CFLAGS := -std=c11 -mcpu=cortex-m4 -mthumb -mfloat-abi=soft -ffreestanding -Os -g \
          -Wall -Wextra -Werror -Wconversion -ffunction-sections -fdata-sections
SRC    := startup.c main.c $(wildcard drivers/*.c)

all: firmware.elf
firmware.elf: $(SRC) $(wildcard *.h drivers/*.h) ../07_arm_cortex_m_boot/cortex_m4.ld
	$(CC) $(CFLAGS) $(SRC) -nostartfiles -Wl,--gc-sections,--fatal-warnings -T ../07_arm_cortex_m_boot/cortex_m4.ld -lgcc -lc -o $@
	arm-none-eabi-objcopy -O binary $@ firmware.bin
	arm-none-eabi-size $@

test:
	clang -std=c11 -Wall -Wextra -Werror -Wconversion -g -fsanitize=address,undefined \
	  test_host.c drivers/ring.c drivers/imu_decode.c drivers/pixel.c -o test_host
	./test_host

flash: firmware.elf
	openocd -f interface/cmsis-dap.cfg -f target/stm32f4x.cfg -c "program firmware.elf verify reset exit"

clean:
	rm -rf firmware.elf firmware.bin test_host test_host.dSYM
.PHONY: all test flash clean
