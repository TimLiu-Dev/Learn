/* Lab 04 (Lessons 0005 & 0008): Decoupled HAL Callback Driver & Off-Target Unit Test
 * Run: cd labs && make lab04
 */
#include <stdint.h>
#include <stdio.h>

typedef struct {
    int (*read_reg)(void *ctx, uint8_t reg_addr, uint8_t *out_byte);
} spi_ops_t;

/* Simulated sensor registers:
 *   REG 0x00 = WHO_AM_I (must equal 0x5A; otherwise return -2)
 *   REG 0x01 = TEMP_LSB, REG 0x02 = TEMP_MSB (signed 16-bit raw value in 0.01 deg C)
 *   If any `ops == NULL`, `out_centi_c == NULL`, or `read_reg` returns non-zero, propagate -1.
 */
int temp_sensor_read_centi_c(const spi_ops_t *ops, void *ctx, int16_t *out_centi_c) {
#ifndef USE_REFERENCE_SOLUTION
    /* TODO: validate pointers, check WHO_AM_I == 0x5A, read LSB & MSB, write signed int16_t */
    (void)ops;
    (void)ctx;
    (void)out_centi_c;
    return -99;
#else
    if (ops == NULL || ops->read_reg == NULL || out_centi_c == NULL) return -1;
    uint8_t id = 0, lsb = 0, msb = 0;
    if (ops->read_reg(ctx, 0x00U, &id) != 0) return -1;
    if (id != 0x5AU) return -2;
    if (ops->read_reg(ctx, 0x01U, &lsb) != 0) return -1;
    if (ops->read_reg(ctx, 0x02U, &msb) != 0) return -1;
    uint16_t raw = (uint16_t)lsb | ((uint16_t)msb << 8U);
    *out_centi_c = (int16_t)raw;
    return 0;
#endif
}

typedef struct {
    uint8_t regs[3];
    int inject_bus_err;
} fake_spi_t;

static int fake_read(void *ctx, uint8_t reg, uint8_t *out) {
    fake_spi_t *f = (fake_spi_t *)ctx;
    if (f->inject_bus_err || reg > 2U) return -1;
    *out = f->regs[reg];
    return 0;
}

int main(void) {
    const spi_ops_t ops = { .read_reg = fake_read };
    /* 25.40 C = 2540 = 0x09EC -> LSB=0xEC, MSB=0x09 */
    fake_spi_t ok_dev  = { .regs = { 0x5AU, 0xECU, 0x09U }, .inject_bus_err = 0 };
    fake_spi_t bad_id  = { .regs = { 0x00U, 0x00U, 0x00U }, .inject_bus_err = 0 };
    fake_spi_t bus_err = { .regs = { 0x5AU, 0xECU, 0x09U }, .inject_bus_err = 1 };

    int16_t temp = 0;
    int r_ok  = temp_sensor_read_centi_c(&ops, &ok_dev, &temp);
    int r_id  = temp_sensor_read_centi_c(&ops, &bad_id, &temp);
    int r_bus = temp_sensor_read_centi_c(&ops, &bus_err, &temp);

    if (r_ok == 0 && temp == 2540 && r_id == -2 && r_bus == -1) {
        printf("[PASS] Lab 04: Mocked SPI HAL driver (%d centi-C) & fault-injection tests verified!\n", temp);
        return 0;
    }
    printf("[TODO] Lab 04: got r_ok=%d temp=%d r_id=%d r_bus=%d. Edit lab04_hal_mock_sensor.c!\n",
           r_ok, temp, r_id, r_bus);
    return 1;
}
