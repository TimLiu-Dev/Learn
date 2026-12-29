#include "ring.h"

/* Stops the compiler from moving the sample copy past the index update. */
#define COMPILER_BARRIER() __asm__ volatile("" ::: "memory")

bool ring_push(Ring *r, const ImuSample *s) {
    uint32_t head = r->head;
    if (head - r->tail == RING_SLOTS) { /* full: keep old data, count the loss */
        r->dropped = r->dropped + 1U;
        return false;
    }
    r->slot[head & (RING_SLOTS - 1U)] = *s;
    COMPILER_BARRIER();
    r->head = head + 1U; /* publish only after the data is in place */
    return true;
}

bool ring_pop(Ring *r, ImuSample *out) {
    uint32_t tail = r->tail;
    if (tail == r->head) return false;
    COMPILER_BARRIER();
    *out = r->slot[tail & (RING_SLOTS - 1U)];
    COMPILER_BARRIER();
    r->tail = tail + 1U;
    return true;
}
