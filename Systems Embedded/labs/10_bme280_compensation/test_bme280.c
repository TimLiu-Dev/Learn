#include <assert.h>
#include <stdint.h>
#include <stdio.h>

typedef struct {
    uint16_t dig_T1;
    int16_t  dig_T2;
    int16_t  dig_T3;
} Bme280TempCalib;

/* Bosch BME280 datasheet 32-bit integer temperature compensation (returns 0.01 degC) */
static int32_t bme280_compensate_T_int32(int32_t adc_T, const Bme280TempCalib *cal, int32_t *t_fine_out) {
    int32_t var1 = ((((adc_T >> 3) - ((int32_t)cal->dig_T1 << 1))) * ((int32_t)cal->dig_T2)) >> 11;
    int32_t tmp  = ((adc_T >> 4) - ((int32_t)cal->dig_T1));
    int32_t var2 = (((tmp * tmp) >> 12) * ((int32_t)cal->dig_T3)) >> 14;
    int32_t t_fine = var1 + var2;
    if (t_fine_out) *t_fine_out = t_fine;
    return (t_fine * 5 + 128) >> 8;
}

typedef struct {
    uint16_t dig_P1;
    int16_t  dig_P2, dig_P3, dig_P4, dig_P5, dig_P6, dig_P7, dig_P8, dig_P9;
} Bme280PressCalib;

/* 64-bit integer pressure compensation (BME280 datasheet Section 4.2.3).
 * Needs t_fine from the temperature step. Returns Pa * 256.
 * Bosch writes "x << n"; left-shifting a negative value is undefined behavior in C, so we multiply. */
static uint32_t bme280_compensate_P_int64(int32_t adc_P, const Bme280PressCalib *cal, int32_t t_fine) {
    int64_t var1 = (int64_t)t_fine - 128000;
    int64_t var2 = var1 * var1 * cal->dig_P6;
    var2 += var1 * cal->dig_P5 * (1LL << 17);
    var2 += (int64_t)cal->dig_P4 * (1LL << 35);
    var1 = ((var1 * var1 * cal->dig_P3) >> 8) + var1 * cal->dig_P2 * (1LL << 12);
    var1 = (((1LL << 47) + var1) * cal->dig_P1) >> 33;
    if (var1 == 0) return 0U; /* avoid division by zero */
    int64_t p = 1048576 - adc_P;
    p = ((p * (1LL << 31) - var2) * 3125) / var1;
    var1 = ((int64_t)cal->dig_P9 * (p >> 13) * (p >> 13)) >> 25;
    var2 = ((int64_t)cal->dig_P8 * p) >> 19;
    p = ((p + var1 + var2) >> 8) + (int64_t)cal->dig_P7 * 16;
    return (uint32_t)p;
}

int main(void) {
    /* Widely used Bosch BMP280/BME280 example calibration values */
    const Bme280TempCalib cal = { .dig_T1 = 27504U, .dig_T2 = 26435, .dig_T3 = -1000 };
    int32_t t_fine = 0;
    int32_t temp_centi = bme280_compensate_T_int32(519888, &cal, &t_fine);

    /* Expected: ~25.08 degC -> 2508 centi-degrees */
    assert(temp_centi == 2508);
    assert(t_fine > 128000);

    const Bme280PressCalib pcal = {
        .dig_P1 = 36477U, .dig_P2 = -10685, .dig_P3 = 3024, .dig_P4 = 2855, .dig_P5 = 140,
        .dig_P6 = -7, .dig_P7 = 15500, .dig_P8 = -14600, .dig_P9 = 6000,
    };
    uint32_t press_q8 = bme280_compensate_P_int64(415148, &pcal, t_fine);
    assert(press_q8 / 256U == 100653U); /* ~1006.53 hPa */

    printf("  [Lab 10] BME280 fixed-point compensation passed (T=%.2f C, P=%.2f hPa).\n",
           (double)temp_centi / 100.0, (double)press_q8 / 25600.0);
    return 0;
}
