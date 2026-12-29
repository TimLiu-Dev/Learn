CC ?= cc
CFLAGS ?= -O2 -g
CFLAGS += -std=gnu11 -Wall -Wextra

telemetryd: telemetryd.c frames.c frames.h
	$(CC) $(CFLAGS) telemetryd.c frames.c $(LDFLAGS) -o $@
test: CFLAGS += -fsanitize=address,undefined
test: clean telemetryd
	$(CC) $(CFLAGS) test_frames.c frames.c -o test_frames && ./test_frames
	$(CC) $(CFLAGS) crc_of.c frames.c -o crc_of
	sh test_daemon.sh
install: telemetryd
	install -D -m 0755 telemetryd $(DESTDIR)/usr/bin/telemetryd
clean:
	rm -rf telemetryd test_frames crc_of *.dSYM
.PHONY: test install clean
