/* Lab 01 (Lesson 0001): Memory, Endianness & Pointer Arithmetic
 * Run: cd labs && make lab01
 */
#include <stddef.h>
#include <stdint.h>
#include <stdio.h>

/* Task A: Read a 32-bit unsigned integer stored in LITTLE-ENDIAN order at `bytes[0..3]`.
 * Do NOT cast `(const uint32_t *)bytes` (avoids unaligned & strict-aliasing UB!).
 */
uint32_t read_u32_le(const uint8_t *bytes) {
#ifndef USE_REFERENCE_SOLUTION
    /* TODO: combine bytes[0] (LSB) .. bytes[3] (MSB) using shifts & OR */
    (void)bytes;
    return 0U;
#else
    return (uint32_t)bytes[0]
         | ((uint32_t)bytes[1] << 8U)
         | ((uint32_t)bytes[2] << 16U)
         | ((uint32_t)bytes[3] << 24U);
#endif
}

/* Task B: Walk `samples` using pointer arithmetic (`const int32_t *p`) and return the sum
 * of `count` elements. Handle `samples == NULL` or `count == 0` safely (return 0).
 */
int64_t sum_samples_ptr(const int32_t *samples, size_t count) {
#ifndef USE_REFERENCE_SOLUTION
    /* TODO: walk `p` from `samples` to `samples + count` and accumulate */
    (void)samples;
    (void)count;
    return -1;
#else
    if (samples == NULL || count == 0U) return 0;
    int64_t acc = 0;
    const int32_t *end = samples + count;
    for (const int32_t *p = samples; p < end; ++p) {
        acc += *p;
    }
    return acc;
#endif
}

int main(void) {
    const uint8_t raw[4] = { 0x44, 0x33, 0x22, 0x11 };
    const int32_t adc[4] = { 100, -20, 42, 8 };

    uint32_t v = read_u32_le(raw);
    int64_t s1 = sum_samples_ptr(adc, 4);
    int64_t s2 = sum_samples_ptr(NULL, 0);

    if (v == 0x11223344U && s1 == 130 && s2 == 0) {
        printf("[PASS] Lab 01: Little-endian decode (0x%08X) & pointer walk (%lld) verified!\n",
               v, (long long)s1);
        return 0;
    }
    printf("[TODO] Lab 01: got u32=0x%08X (expected 0x11223344), sum=%lld (expected 130). Edit lab01_pointers_endian.c!\n",
           v, (long long)s1);
    return 1;
}
