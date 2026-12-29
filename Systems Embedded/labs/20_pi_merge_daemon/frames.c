#include "frames.h"
#include <string.h>

uint16_t crc16_ccitt(const uint8_t *data, size_t len) {
    uint16_t crc = 0xFFFF;
    for (size_t i = 0; i < len; ++i) {
        crc = (uint16_t)(crc ^ (data[i] << 8));
        for (int bit = 0; bit < 8; ++bit)
            crc = (uint16_t)((crc & 0x8000) ? (crc << 1) ^ 0x1021 : crc << 1);
    }
    return crc;
}

bool frame_push(FrameParser *p, uint8_t byte, uint8_t out[FRAME_SIZE]) {
    p->buf[p->len++] = byte;
    while (p->len > 0) {
        const bool sync_ok = p->buf[0] == 0xAA && (p->len < 2 || p->buf[1] == 0x55);
        if (sync_ok && p->len < FRAME_SIZE) return false; /* looks good so far, need more bytes */
        if (sync_ok) {
            const uint16_t want = (uint16_t)((p->buf[14] << 8) | p->buf[15]);
            if (crc16_ccitt(p->buf, 14) == want) {
                memcpy(out, p->buf, FRAME_SIZE);
                p->len = 0;
                return true;
            }
            ++p->bad;
        }
        /* Not a frame. Drop ONE byte only: the real start may be inside what we already hold. */
        memmove(p->buf, p->buf + 1, --p->len);
    }
    return false;
}

void frame_from_can(uint8_t out[FRAME_SIZE], uint8_t seq, uint16_t id, const uint8_t *data, uint8_t len) {
    memset(out, 0, FRAME_SIZE);
    if (len > 8) len = 8;
    out[0] = 0xAA;
    out[1] = 0x55;
    out[2] = seq;
    out[3] = TYPE_CAN;
    out[4] = (uint8_t)((len << 4) | ((id >> 8) & 0x07)); /* 4 bits length, 11 bits identifier */
    out[5] = (uint8_t)id;
    memcpy(out + 6, data, len);                          /* bytes 6..13 */
    const uint16_t crc = crc16_ccitt(out, 14);
    out[14] = (uint8_t)(crc >> 8);
    out[15] = (uint8_t)crc;
}
