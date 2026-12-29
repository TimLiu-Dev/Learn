#pragma once
#include <stdint.h>
/* What the phone or ESP32-S3 receives: 6 bytes, little-endian like all Bluetooth data. */
#define READING_SIZE 6
void reading_pack(uint8_t out[READING_SIZE], int32_t centi_celsius, uint32_t centi_percent, uint32_t pascal);
