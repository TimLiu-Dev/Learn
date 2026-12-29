/* Runs on your Mac: everything that does not touch a register. */
#include <assert.h>
#include <stdio.h>
#include "drivers/imu.h"
#include "drivers/oled.h"
#include "drivers/ring.h"

int main(void) {
    static Ring r;
    ImuSample s = { .t_ms = 0U }, out;

    assert(!ring_pop(&r, &out));
    for (uint32_t i = 0; i < RING_SLOTS; ++i) { s.t_ms = i; assert(ring_push(&r, &s)); }
    assert(!ring_push(&r, &s) && r.dropped == 1U);          /* full: refuse and count */
    for (uint32_t i = 0; i < RING_SLOTS; ++i) assert(ring_pop(&r, &out) && out.t_ms == i);

    r.head = r.tail = 0xFFFFFFFEU;                          /* indices may wrap around */
    for (uint32_t i = 0; i < 4U; ++i) { s.t_ms = i; assert(ring_push(&r, &s)); }
    for (uint32_t i = 0; i < 4U; ++i) assert(ring_pop(&r, &out) && out.t_ms == i);

    const uint8_t raw[12] = { 0x01, 0x00, 0xFF, 0xFF, 0x00, 0x80, 0x00, 0x40, 0, 0, 0xFF, 0x7F };
    imu_decode(raw, &out);
    assert(out.gyro[0] == 1 && out.gyro[1] == -1 && out.gyro[2] == -32768);
    assert(out.accel[0] == 16384 && out.accel[1] == 0 && out.accel[2] == 32767);

    static uint8_t fb[1024];
    oled_set_pixel(fb, 3, 10, true);
    assert(fb[128 + 3] == 0x04);
    oled_set_pixel(fb, 3, 10, false);
    oled_set_pixel(fb, 200, 10, true);                      /* off-screen: ignored */
    for (uint32_t i = 0; i < sizeof fb; ++i) assert(fb[i] == 0U);

    printf("  [Lab 14] Ring buffer, IMU decode & framebuffer logic passed.\n");
    return 0;
}
