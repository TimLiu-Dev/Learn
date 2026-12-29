#ifndef IMU_H
#define IMU_H
#include <stdbool.h>
#include <stdint.h>
#include "ring.h"
/* LSM6DSV16X on I2C1: SCL PB8, SDA PB9. INT1 on PB1 (EXTI1). */
bool imu_init(void);                   /* false if WHO_AM_I is not 0x70 */
void imu_service(Ring *r, uint32_t now_ms); /* call from PendSV_Handler only */
void imu_decode(const uint8_t raw[12], ImuSample *out);
#endif
