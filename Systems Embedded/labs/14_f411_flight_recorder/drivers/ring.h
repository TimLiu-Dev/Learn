/* One producer (an interrupt), one consumer (main loop). No locks needed on one core. */
#ifndef RING_H
#define RING_H
#include <stdbool.h>
#include <stdint.h>

#define RING_SLOTS 64U /* must be a power of two */

typedef struct { uint32_t t_ms; int16_t gyro[3]; int16_t accel[3]; } ImuSample;
typedef struct {
    ImuSample slot[RING_SLOTS];
    volatile uint32_t head; /* written by the producer only */
    volatile uint32_t tail; /* written by the consumer only */
    volatile uint32_t dropped;
} Ring;

bool ring_push(Ring *r, const ImuSample *s);
bool ring_pop(Ring *r, ImuSample *out);
#endif
