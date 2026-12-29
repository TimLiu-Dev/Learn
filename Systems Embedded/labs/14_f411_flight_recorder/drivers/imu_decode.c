#include "imu.h"

/* Registers 0x22..0x2D: gyro x,y,z then accel x,y,z, low byte first. */
void imu_decode(const uint8_t raw[12], ImuSample *out) {
    int16_t v[6];
    for (uint32_t i = 0; i < 6U; ++i)
        v[i] = (int16_t)((uint16_t)raw[2U * i] | (uint16_t)((uint16_t)raw[2U * i + 1U] << 8));
    for (uint32_t i = 0; i < 3U; ++i) {
        out->gyro[i] = v[i];
        out->accel[i] = v[i + 3U];
    }
}
