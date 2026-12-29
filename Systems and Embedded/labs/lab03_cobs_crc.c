/* Lab 03 (Lesson 0013 & Capstone 1): CRC-8 + COBS Wire Framing
 * Run: cd labs && make lab03
 */
#include <stddef.h>
#include <stdint.h>
#include <stdio.h>

/* Task A: Compute standard SMBus/ATM CRC-8 (polynomial 0x07, init 0x00) over `len` bytes. */
uint8_t crc8_calc(const uint8_t *data, size_t len) {
#ifndef USE_REFERENCE_SOLUTION
    /* TODO: XOR each byte into crc, shift left 8 times XORing 0x07 whenever MSB (0x80) is 1 */
    (void)data;
    (void)len;
    return 0xFFU;
#else
    uint8_t crc = 0x00U;
    for (size_t i = 0; i < len; ++i) {
        crc ^= data[i];
        for (int b = 0; b < 8; ++b) {
            crc = (crc & 0x80U) ? (uint8_t)((crc << 1U) ^ 0x07U) : (uint8_t)(crc << 1U);
        }
    }
    return crc;
#endif
}

/* Task B: COBS-encode `in[0..len-1]` (len <= 250) into `out`, appending trailing `0x00` EOP.
 * Return total bytes written to `out` (guaranteed zero `0x00` bytes before the final EOP!).
 */
size_t cobs_encode(const uint8_t *in, size_t len, uint8_t *out) {
#ifndef USE_REFERENCE_SOLUTION
    /* TODO: maintain code_idx and code = 1; write code whenever in[i] == 0, finish with 0x00 */
    (void)in;
    (void)len;
    (void)out;
    return 0U;
#else
    size_t read_idx = 0, write_idx = 1, code_idx = 0;
    uint8_t code = 1U;
    while (read_idx < len) {
        if (in[read_idx] == 0x00U) {
            out[code_idx] = code;
            code = 1U;
            code_idx = write_idx++;
        } else {
            out[write_idx++] = in[read_idx];
            code++;
        }
        read_idx++;
    }
    out[code_idx] = code;
    out[write_idx++] = 0x00U;
    return write_idx;
#endif
}

int main(void) {
    const uint8_t pkt[4] = { 0x03U, 0x00U, 0xAAU, 0x00U };
    uint8_t crc = crc8_calc(pkt, 4);
    uint8_t wire[16] = {0};
    size_t n = cobs_encode(pkt, 4, wire);

    /* Expected COBS for [03, 00, AA, 00] + trailing 00 -> [02, 03, 02, AA, 01, 00] (6 bytes) */
    int no_inner_zero = (n == 6U && wire[5] == 0x00U);
    for (size_t i = 0; i + 1 < n; ++i) {
        if (wire[i] == 0x00U) no_inner_zero = 0;
    }

    if (crc == 0x4DU && no_inner_zero && wire[0] == 0x02U && wire[2] == 0x02U && wire[4] == 0x01U) {
        printf("[PASS] Lab 03: CRC-8 (0x%02X) & COBS framing (%zu bytes, 0 inner zeros) verified!\n",
               crc, n);
        return 0;
    }
    printf("[TODO] Lab 03: got crc=0x%02X (expected 0x4D), cobs_len=%zu (expected 6). Edit lab03_cobs_crc.c!\n",
           crc, n);
    return 1;
}
