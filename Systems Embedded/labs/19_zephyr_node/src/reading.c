#include "reading.h"
#include <zephyr/sys/byteorder.h>
#include <zephyr/sys/util.h>

void reading_pack(uint8_t out[READING_SIZE], int32_t centi_celsius, uint32_t centi_percent, uint32_t pascal)
{
	sys_put_le16((uint16_t)CLAMP(centi_celsius, INT16_MIN, INT16_MAX), &out[0]);
	sys_put_le16((uint16_t)MIN(centi_percent, 10000U), &out[2]);
	sys_put_le16((uint16_t)MIN(pascal / 10U, UINT16_MAX), &out[4]);	/* 10 Pa steps fit in 16 bits */
}
