/* Prints the CRC of a file as two octal escapes, for test_daemon.sh. */
#include <stdio.h>
#include "frames.h"
int main(int argc, char **argv) {
    uint8_t data[64];
    FILE *f = argc == 2 ? fopen(argv[1], "rb") : NULL;
    if (!f) return 1;
    const uint16_t crc = crc16_ccitt(data, fread(data, 1, sizeof data, f));
    printf("\\%03o\\%03o", crc >> 8, crc & 0xFF);
    return 0;
}
