#include <zephyr/ztest.h>
#include "reading.h"

ZTEST(reading, test_normal_room)
{
	uint8_t out[READING_SIZE];
	const uint8_t want[READING_SIZE] = { 0xC4, 0x09, 0x88, 0x13, 0x95, 0x27 };	/* 25.00 C, 50.00 %, 101330 Pa */

	reading_pack(out, 2500, 5000, 101330);
	zassert_mem_equal(out, want, sizeof(want));
}

ZTEST(reading, test_below_zero_keeps_its_sign)
{
	uint8_t out[READING_SIZE];

	reading_pack(out, -1050, 0, 0);
	zassert_equal((int16_t)(out[0] | (out[1] << 8)), -1050);
}

ZTEST(reading, test_impossible_humidity_is_limited)
{
	uint8_t out[READING_SIZE];

	reading_pack(out, 0, 12345, 0);
	zassert_equal(out[2] | (out[3] << 8), 10000);
}

ZTEST_SUITE(reading, NULL, NULL, NULL, NULL, NULL);
