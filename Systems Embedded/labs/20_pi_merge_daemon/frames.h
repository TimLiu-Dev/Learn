#ifndef FRAMES_H
#define FRAMES_H
#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

#define FRAME_SIZE 16
#define TYPE_DYNAMICS 0x01 /* from the ESP32-S3 over UART */
#define TYPE_POWER 0x02    /* from /dev/telemetry_sensor */
#define TYPE_CAN 0x03      /* one classic CAN frame from can0 */

/* Finds frames in a byte stream that may start mid-frame or contain damage. */
typedef struct {
    uint8_t buf[FRAME_SIZE];
    size_t len;
    uint32_t bad;
} FrameParser;

uint16_t crc16_ccitt(const uint8_t *data, size_t len);
bool frame_push(FrameParser *p, uint8_t byte, uint8_t out[FRAME_SIZE]);
void frame_from_can(uint8_t out[FRAME_SIZE], uint8_t seq, uint16_t id, const uint8_t *data, uint8_t len);
#endif
