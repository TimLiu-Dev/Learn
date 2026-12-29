/* Lab 13: the two byte protocols on the robotics bench: u-blox UBX and Feetech STS. */
#include <assert.h>
#include <stddef.h>
#include <stdint.h>
#include <stdio.h>

/* UBX: 8-bit Fletcher over class, id, length and payload (not the 0xB5 0x62 sync bytes). */
static void ubx_checksum(const uint8_t *body, size_t len, uint8_t out[2]) {
    uint8_t a = 0, b = 0;
    for (size_t i = 0; i < len; ++i) {
        a = (uint8_t)(a + body[i]);
        b = (uint8_t)(b + a);
    }
    out[0] = a;
    out[1] = b;
}

/* NMEA: XOR of every character between '$' and '*'. */
static uint8_t nmea_checksum(const char *body) {
    uint8_t x = 0;
    while (*body != '\0') x ^= (uint8_t)*body++;
    return x;
}

/* Feetech STS: inverted low byte of the sum from ID to the last parameter. */
static uint8_t sts_checksum(const uint8_t *body, size_t len) {
    unsigned sum = 0;
    for (size_t i = 0; i < len; ++i) sum += body[i];
    return (uint8_t)~sum;
}

int main(void) {
    const uint8_t poll_nav_pvt[] = { 0x01, 0x07, 0x00, 0x00 };
    uint8_t ck[2];
    ubx_checksum(poll_nav_pvt, sizeof poll_nav_pvt, ck);
    assert(ck[0] == 0x08 && ck[1] == 0x19);

    assert(nmea_checksum("GPGLL,5057.970,N,00146.110,E,142451,A") == 0x27);

    const uint8_t ping_id1[] = { 0x01, 0x02, 0x01 };
    const uint8_t read_pos_id1[] = { 0x01, 0x04, 0x02, 0x38, 0x02 }; /* read 2 bytes at 0x38 */
    assert(sts_checksum(ping_id1, sizeof ping_id1) == 0xFB);
    assert(sts_checksum(read_pos_id1, sizeof read_pos_id1) == 0xBE);

    printf("  [Lab 13] UBX, NMEA & Feetech STS checksums passed.\n");
    return 0;
}
