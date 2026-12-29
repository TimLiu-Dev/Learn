#ifndef MOTOR_MATH_H
#define MOTOR_MATH_H
#include <stdbool.h>
#include <stdint.h>

/* The timer counts 0..65535 and wraps. The signed 16-bit difference is right in both directions. */
static inline int32_t encoder_delta(uint16_t now, uint16_t before) {
    return (int16_t)(uint16_t)(now - before);
}

/* counts_per_rev = magnet pulses x 4 edges x gear ratio, measured at the OUTPUT shaft */
static inline float rpm_from_counts(int32_t counts, float counts_per_rev, float dt_s) {
    return (float)counts / counts_per_rev / dt_s * 60.0f;
}

/* INA226 shunt register: 2.5 uV per count. 1 mA through 1 mOhm is 1 uV. */
static inline uint16_t ina226_limit(uint32_t milliamp, uint32_t shunt_milliohm) {
    const uint32_t counts = milliamp * shunt_milliohm * 10U / 25U;
    return counts > 0x7FFFU ? 0x7FFFU : (uint16_t)counts;
}

typedef struct { float kp, ki, integral, out_max; } Pi;

static inline float clampf(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }

static inline float pi_step(Pi *c, float error, float dt_s) {
    c->integral = clampf(c->integral + c->ki * error * dt_s, 0.0f, c->out_max); /* anti-windup */
    return clampf(c->kp * error + c->integral, 0.0f, c->out_max);
}

/* Software checks, for faults that the current limit cannot see. Call once per control step. */
typedef enum { MOTOR_OK, MOTOR_STALLED, MOTOR_WRONG_WAY } MotorFault;

static inline MotorFault motor_check(float rpm, bool full_power, uint32_t *stalled_steps) {
    if (rpm < -20.0f) return MOTOR_WRONG_WAY;            /* the loop would push harder and harder */
    const bool stalled = full_power && rpm < 5.0f;
    *stalled_steps = stalled ? *stalled_steps + 1U : 0U;
    return *stalled_steps >= 50U ? MOTOR_STALLED : MOTOR_OK; /* 50 steps = 0.5 s */
}
#endif
