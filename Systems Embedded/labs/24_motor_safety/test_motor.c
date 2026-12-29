#include <assert.h>
#include <math.h>
#include <stdio.h>
#include "motor_math.h"

int main(void) {
    assert(encoder_delta(105U, 100U) == 5);
    assert(encoder_delta(3U, 65534U) == 5);      /* wrapped forwards */
    assert(encoder_delta(65534U, 3U) == -5);     /* wrapped backwards */

    /* 7 pulses x 4 edges x 50:1 gearbox = 1400 counts per turn; 28 counts in 10 ms = 120 RPM */
    assert(fabsf(rpm_from_counts(28, 1400.0f, 0.01f) - 120.0f) < 0.01f);

    assert(ina226_limit(600U, 100U) == 24000U);  /* 0.6 A x 0.1 Ohm = 60 mV */
    assert(ina226_limit(2000U, 100U) == 0x7FFFU); /* beyond what this shunt can measure */

    Pi c = { .kp = 2.0f, .ki = 8.0f, .integral = 0.0f, .out_max = 1000.0f };
    for (int i = 0; i < 2000; ++i) (void)pi_step(&c, 120.0f, 0.01f); /* stalled for 20 s */
    assert(c.integral <= 1000.0f);

    uint32_t stalled = 0U;
    for (int i = 0; i < 49; ++i) assert(motor_check(0.0f, true, &stalled) == MOTOR_OK);
    assert(motor_check(0.0f, true, &stalled) == MOTOR_STALLED);
    assert(motor_check(60.0f, true, &stalled) == MOTOR_OK && stalled == 0U); /* turning again */
    assert(motor_check(0.0f, false, &stalled) == MOTOR_OK);                  /* still ramping up */
    assert(motor_check(-30.0f, false, &stalled) == MOTOR_WRONG_WAY);
    printf("  [Lab 24] Encoder wrap, INA226 limit, anti-windup and stall check passed.\n");
    return 0;
}
