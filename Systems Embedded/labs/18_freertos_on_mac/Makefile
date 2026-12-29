# Runs the real FreeRTOS kernel on your Mac. The first run downloads the kernel source (about 10 MB).
K := FreeRTOS-Kernel
P := $(K)/portable/ThirdParty/GCC/Posix
SRC := $(K)/tasks.c $(K)/queue.c $(K)/list.c $(K)/event_groups.c $(K)/portable/MemMang/heap_4.c $(P)/port.c $(P)/utils/wait_for_event.c

run: clean gateway
	./gateway
slow: EXTRA := -DSLOW_MERGE
slow: clean gateway
	-./gateway
gateway: gateway.c FreeRTOSConfig.h | $(K)
	clang -std=gnu11 -Wall -Wextra -g $(EXTRA) -I. -I$(K)/include -I$(P) -I$(P)/utils gateway.c $(SRC) -lpthread -o $@
$(K):
	git clone -q --depth 1 -b V11.3.3 https://github.com/FreeRTOS/FreeRTOS-Kernel.git
clean:
	rm -rf gateway gateway.dSYM
.PHONY: run slow clean
