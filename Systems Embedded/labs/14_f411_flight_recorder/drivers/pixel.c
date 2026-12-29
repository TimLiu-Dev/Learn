#include "oled.h"

void oled_set_pixel(uint8_t fb[1024], uint8_t x, uint8_t y, bool on) {
    if (x >= 128U || y >= 64U) return;
    uint16_t idx = (uint16_t)((y / 8U) * 128U + x);
    uint8_t mask = (uint8_t)(1U << (y & 7U));
    if (on) fb[idx] = (uint8_t)(fb[idx] | mask);
    else fb[idx] = (uint8_t)(fb[idx] & (uint8_t)~mask);
}
