# Build in the Linux VM: make -C practice/c OUT=/tmp/oslab
OUT ?= /tmp/oslab
CC = gcc
CFLAGS = -std=gnu11 -Wall -Wextra -O2 -g -pthread
SRCS = $(wildcard *.c)

all: $(SRCS:%.c=$(OUT)/%) $(OUT)/05_spsc_tsan $(OUT)/08_heap_bugs_asan

$(OUT)/%: %.c
	@mkdir -p $(OUT)
	$(CC) $(CFLAGS) $(EXTRA) $< -o $@

$(OUT)/05_spsc_tsan: 05_spsc.c
	$(CC) $(CFLAGS) -fsanitize=thread $< -o $@

$(OUT)/08_heap_bugs_asan: 08_heap_bugs.c
	$(CC) $(CFLAGS) -O0 -fsanitize=address $< -o $@

$(OUT)/08_heap_bugs $(OUT)/18_signals: EXTRA = -O0 -Wno-infinite-recursion

clean:
	rm -rf $(OUT)
