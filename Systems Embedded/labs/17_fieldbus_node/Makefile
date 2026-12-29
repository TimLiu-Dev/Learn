CROSS ?= arm-none-eabi-
ARMFLAGS := -mcpu=cortex-m3 -mthumb -std=c++20 -Os -g -Wall -Wextra -Werror -fno-exceptions -fno-rtti \
            -fno-threadsafe-statics -ffunction-sections -fdata-sections

firmware.elf: node.cpp startup.cpp f103.ld *.hpp
	$(CROSS)g++ $(ARMFLAGS) node.cpp startup.cpp -T f103.ld -nostartfiles --specs=nano.specs --specs=nosys.specs \
		-Wl,--gc-sections -o $@
	$(CROSS)size $@
test:
	clang++ -std=c++20 -fno-exceptions -Wall -Wextra -Werror -g -fsanitize=address,undefined test_fieldbus.cpp -o test_fieldbus
	./test_fieldbus
flash: firmware.elf
	openocd -f interface/cmsis-dap.cfg -f target/stm32f1x.cfg -c "program firmware.elf verify reset exit"
clean:
	rm -rf firmware.elf test_fieldbus test_fieldbus.dSYM
.PHONY: test flash clean
