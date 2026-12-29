/* Milestone 1 skeleton: heartbeat LED, UART log, IMU -> ring buffer -> OLED trace.
 * You add: EC11 encoder screens, BME280, and MicroSD logging (Lesson 0008d). */
#include "drivers/imu.h"
#include "drivers/oled.h"
#include "drivers/ring.h"
#include "drivers/uart.h"
#include "f411.h"

static volatile uint32_t ms;
static Ring ring;

void SysTick_Handler(void) { ms = ms + 1U; }

/* Reads the sensor even while the main loop is stuck in a slow SD write. */
void PendSV_Handler(void) { imu_service(&ring, ms); }

int main(void) {
    RCC_AHB1ENR |= 1U << 2;                                     /* GPIOC clock */
    GPIOC->MODER = (GPIOC->MODER & ~(3U << 26)) | (1U << 26);   /* PC13 LED, lit when LOW */
    SYSTICK->LOAD = 16000U - 1U;                                /* 1 ms at 16 MHz */
    SYSTICK->VAL = 0U;
    SYSTICK->CTRL = 7U;

    pendsv_lowest_priority();
    uart1_init();
    uart1_puts("boot ok\r\n");
    oled_init();
    bool have_imu = imu_init();
    uart1_puts(have_imu ? "imu ok\r\n" : "imu MISSING: check wiring, 3.3 V and address\r\n");

    uint8_t x = 0U;
    uint32_t next_beat = 0U;
    while (1) {
        if (have_imu) pendsv_request();                         /* first read, and retry after an error */

        ImuSample s;
        while (ring_pop(&ring, &s)) {
            for (uint8_t y = 0U; y < 64U; ++y) oled_set_pixel(oled_fb, x, y, false);
            int32_t row = 32 - s.accel[2] / 1024;               /* +/-2 g spans 64 rows */
            if (row >= 0 && row < 64) oled_set_pixel(oled_fb, x, (uint8_t)row, true);
            x = (uint8_t)((x + 1U) & 127U);
        }
        (void)oled_flush();

        if ((int32_t)(ms - next_beat) >= 0) {
            next_beat = ms + 500U;
            GPIOC->ODR ^= 1U << 13;
            uart1_puts("t=");
            uart1_put_u32(ms);
            uart1_puts(" dropped=");
            uart1_put_u32(ring.dropped);
            uart1_puts("\r\n");
        }
    }
}
