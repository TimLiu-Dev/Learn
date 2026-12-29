#include <assert.h>
#include <stdio.h>
#include <string.h>
#include "frames.h"

static int feed(FrameParser *p, const uint8_t *data, size_t n, uint8_t out[FRAME_SIZE]) {
    int found = 0;
    for (size_t i = 0; i < n; ++i) found += frame_push(p, data[i], out);
    return found;
}

int main(void) {
    const uint8_t payload[3] = { 1, 2, 0xAA };
    uint8_t good[FRAME_SIZE], out[FRAME_SIZE], stream[64];
    FrameParser p = { 0 };

    assert(crc16_ccitt((const uint8_t *)"123456789", 9) == 0x29B1);
    frame_from_can(good, 7, 0x120, payload, 3);
    assert(good[4] == 0x31 && good[5] == 0x20);
    assert(feed(&p, good, FRAME_SIZE, out) == 1 && memcmp(out, good, FRAME_SIZE) == 0);

    /* The stream starts in the middle of a frame */
    memcpy(stream, good + 9, 7);
    memcpy(stream + 7, good, FRAME_SIZE);
    assert(feed(&p, stream, 7 + FRAME_SIZE, out) == 1);

    /* A fake sync word directly before a real frame must not swallow it */
    memcpy(stream, (const uint8_t[]){ 0xAA, 0x55, 0xAA }, 3);
    memcpy(stream + 3, good, FRAME_SIZE);
    assert(feed(&p, stream, 3 + FRAME_SIZE, out) == 1);

    /* One flipped bit: reject that frame, keep the next one */
    memcpy(stream, good, FRAME_SIZE);
    memcpy(stream + FRAME_SIZE, good, FRAME_SIZE);
    stream[8] ^= 1;
    assert(feed(&p, stream, 2 * FRAME_SIZE, out) == 1 && p.bad >= 1);
    printf("  [Lab 20] Frame parser survives damage and mid-stream starts.\n");
    return 0;
}
