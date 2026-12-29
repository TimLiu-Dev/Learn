/* Phase 7, Stage A: N20 motor + TB6612FNG + INA226 with a hardware overcurrent trip.
 *   PA8  TIM1_CH1  -> PWMA         PB4/PB5 TIM3 -> encoder A/B (encoder powered from 3.3 V)
 *   PA6  TIM1_BKIN <- INA226 ALERT PB8/PB9 I2C1 -> INA226      PA9 -> serial log
 *   PB13 AIN1, PB14 AIN2, PB15 STBY   PA0 KEY button: press to run, and to clear a trip
 *   Shunt: XL4015 + -> IN+ (VIN+), IN- (VIN-) -> VM. Reversed, the trip can NEVER fire. */
#include <stdbool.h>
#include "../14_f411_flight_recorder/drivers/uart.h"
#include "../14_f411_flight_recorder/f411.h"
#include "motor_math.h"

typedef struct {
    reg32 CR1, CR2, SMCR, DIER, SR, EGR, CCMR1, CCMR2, CCER, CNT, PSC, ARR, RCR, CCR1, CCR2, CCR3, CCR4, BDTR;
} TIM_t;
#define TIM1 ((TIM_t *)0x40010000U)
#define TIM3 ((TIM_t *)0x40000400U)
#define IWDG_KR  (*(reg32 *)0x40003000U)
#define IWDG_PR  (*(reg32 *)0x40003004U)
#define IWDG_RLR (*(reg32 *)0x40003008U)
#define RCC_CSR  (*(reg32 *)0x40023874U)

#define COUNTS_PER_REV 1400.0f /* CHANGE THIS: turn the output shaft once by hand and read the count */
#define PWM_TOP 800U           /* 16 MHz / 800 = 20 kHz, above what you can hear */
#define LIMIT_MA 600U          /* CHANGE THIS for your motor, see Lesson 0038i. The R100 shunt ends near 819 mA */
#define SHUNT_MOHM 100U
#define PERIOD_MS 10U          /* 100 Hz: at 1 kHz only 3 counts arrive per step */
#define BDTR_MOE (1U << 15)

static volatile uint32_t ms;
void SysTick_Handler(void) { ms = ms + 1U; }

/* ---- I2C1, just enough for the INA226's 16-bit registers ---- */
static bool wait_flag(uint32_t flag) {
    for (uint32_t i = 0U; i < 20000U; ++i) {
        const uint32_t sr1 = I2C1->SR1;
        if ((sr1 & 0x700U) != 0U) break;     /* bus error, arbitration lost, no ACK */
        if ((sr1 & flag) != 0U) return true;
    }
    I2C1->SR1 = ~0x700U;
    I2C1->CR1 |= 1U << 9;                    /* STOP */
    return false;
}
/* CR1 must not be written while the last STOP is still going out (RM0383, I2C_CR1). */
static void wait_stop_sent(void) {
    for (uint32_t i = 0U; i < 20000U && (I2C1->CR1 & (1U << 9)) != 0U; ++i) { }
}
static bool address(uint8_t addr_rw) {
    I2C1->CR1 |= 1U << 8;                    /* START */
    if (!wait_flag(1U << 0)) return false;
    I2C1->DR = addr_rw;
    return wait_flag(1U << 1);
}
static bool ina_write(uint8_t reg, uint16_t value) {
    wait_stop_sent();
    I2C1->CR1 &= ~(1U << 11);
    if (!address(0x80U)) return false;       /* 0x40 << 1 */
    (void)I2C1->SR2;
    const uint8_t bytes[3] = { reg, (uint8_t)(value >> 8), (uint8_t)value };
    for (uint32_t i = 0U; i < 3U; ++i) {
        I2C1->DR = bytes[i];
        if (!wait_flag(1U << 2)) return false; /* BTF: this byte is out */
    }
    I2C1->CR1 |= 1U << 9;
    return true;
}
static bool ina_read(uint8_t reg, uint16_t *value) {
    wait_stop_sent();
    I2C1->CR1 &= ~(1U << 11);
    if (!address(0x80U)) return false;
    (void)I2C1->SR2;
    I2C1->DR = reg;
    if (!wait_flag(1U << 2)) return false;
    I2C1->CR1 |= (1U << 10) | (1U << 11);    /* ACK + POS: the RM0383 sequence for exactly 2 bytes */
    if (!address(0x81U)) return false;
    (void)I2C1->SR2;
    I2C1->CR1 &= ~(1U << 10);
    if (!wait_flag(1U << 2)) return false;
    I2C1->CR1 |= 1U << 9;
    const uint32_t high = I2C1->DR;
    *value = (uint16_t)((high << 8) | I2C1->DR);
    return true;
}
static bool ina_init(void) {
    uint16_t id = 0U;
    return ina_read(0xFEU, &id) && id == 0x5449U /* "TI" */
        && ina_write(0x07U, ina226_limit(LIMIT_MA, SHUNT_MOHM)) /* the limit first ... */
        && ina_write(0x06U, 0x8001U)         /* ... then ALERT = shunt over limit, and latch it */
        && ina_write(0x00U, 0x4005U);        /* shunt only, non-stop, 140 us per measurement */
}

/* ---- motor ---- */
static void motor_off(void) {
    TIM1->BDTR &= ~BDTR_MOE;
    GPIOB->BSRR = 1U << (15 + 16);           /* STBY low: the driver lets the motor coast */
}
static void motor_on(void) {
    TIM1->SR = ~(1U << 7);                   /* clear the old break flag */
    TIM1->CCR1 = 0U;
    TIM1->BDTR |= BDTR_MOE;
    GPIOB->BSRR = (1U << 15) | (1U << 13) | (1U << (14 + 16)); /* STBY and AIN1 high, AIN2 low */
}

static void pins_and_timers_init(void) {
    RCC_AHB1ENR |= 3U;                       /* GPIOA, GPIOB */
    RCC_APB1ENR |= (1U << 1) | (1U << 21);   /* TIM3, I2C1 */
    RCC_APB2ENR |= 1U;                       /* TIM1 */

    GPIOB->BSRR = 1U << (15 + 16);           /* STBY low BEFORE the pin becomes an output */
    GPIOB->MODER = (GPIOB->MODER & ~0xFC000000U) | 0x54000000U;            /* PB13..15 outputs */
    GPIOB->AFR[0] = (GPIOB->AFR[0] & ~0x00FF0000U) | 0x00220000U;          /* PB4/5 = TIM3 */
    GPIOB->AFR[1] = (GPIOB->AFR[1] & ~0xFFU) | 0x44U;                      /* PB8/9 = I2C1 */
    GPIOB->OTYPER |= 3U << 8;
    GPIOB->PUPDR = (GPIOB->PUPDR & ~0xF00U) | 0x500U;                      /* encoder pull-ups */
    GPIOB->MODER = (GPIOB->MODER & ~0x000F0F00U) | 0x000A0A00U;

    GPIOA->PUPDR = (GPIOA->PUPDR & ~0x3003U) | 0x1001U;                    /* PA0 KEY, PA6 ALERT up */
    GPIOA->AFR[0] = (GPIOA->AFR[0] & ~0x0F000000U) | 0x01000000U;          /* PA6 = TIM1_BKIN */
    GPIOA->AFR[1] = (GPIOA->AFR[1] & ~0xFU) | 0x1U;                        /* PA8 = TIM1_CH1 */
    GPIOA->MODER = (GPIOA->MODER & ~0x00033000U) | 0x00022000U;

    TIM3->ARR = 0xFFFFU;
    TIM3->CCMR1 = 0x3131U;                   /* both inputs, with a small noise filter */
    TIM3->SMCR = 3U;                         /* encoder mode: count every edge of A and B */
    TIM3->CR1 = 1U;

    TIM1->ARR = PWM_TOP - 1U;
    TIM1->CCMR1 = 0x68U;                     /* channel 1: PWM mode 1, preloaded */
    TIM1->CCER = 1U;
    TIM1->BDTR = (1U << 12) | (1U << 10);    /* BKE on, active LOW, outputs driven low after a break */
    TIM1->EGR = 1U;
    TIM1->CR1 = 0x81U;

    I2C1->CR1 = 1U << 15;
    I2C1->CR1 = 0U;
    I2C1->CR2 = 16U;
    I2C1->CCR = 80U;                         /* 100 kHz */
    I2C1->TRISE = 17U;
    I2C1->CR1 = 1U;
}

int main(void) {
    pins_and_timers_init();
    SYSTICK->LOAD = 16000U - 1U;
    SYSTICK->VAL = 0U;
    SYSTICK->CTRL = 7U;
    uart1_init();
    uart1_puts((RCC_CSR & (1U << 29)) != 0U ? "boot after WATCHDOG reset\r\n" : "boot ok\r\n");
    RCC_CSR |= 1U << 24;                     /* clear the reset reasons */

    const bool protected = ina_init();
    if (!protected) uart1_puts("no INA226: refusing to run the motor\r\n");

    IWDG_KR = 0x5555U;
    IWDG_PR = 0U;                            /* 32 kHz / 4 */
    IWDG_RLR = 400U;                         /* about 50 ms */
    IWDG_KR = 0xCCCCU;

    Pi pi = { .kp = 2.0f, .ki = 8.0f, .integral = 0.0f, .out_max = (float)PWM_TOP * 0.9f };
    bool running = false, was_down = true;   /* a KEY held since power-up does not count */
    uint32_t stalled = 0U;
    uint16_t before = (uint16_t)TIM3->CNT;
    uint32_t next = ms, steps = 0U;

    for (;;) {
        if ((int32_t)(ms - next) < 0) continue;
        next += PERIOD_MS;

        const uint16_t now = (uint16_t)TIM3->CNT;
        const float rpm = rpm_from_counts(encoder_delta(now, before), COUNTS_PER_REV, PERIOD_MS / 1000.0f);
        before = now;

        if (running && (TIM1->BDTR & BDTR_MOE) == 0U) { /* the hardware already cut the PWM */
            motor_off();
            running = false;
            uart1_puts("TRIP: overcurrent\r\n");
        }
        const bool down = (GPIOA->IDR & 1U) == 0U;
        const bool pressed = down && !was_down;  /* a NEW press: a held KEY must not undo a trip */
        was_down = down;
        if (!running && protected && pressed) {
            uint16_t flags;
            if (ina_read(0x06U, &flags) && (GPIOA->IDR & (1U << 6)) != 0U) { /* reading releases ALERT */
                pi.integral = 0.0f;
                stalled = 0U;
                motor_on();
                running = true;
            }
        }
        if (running) {
            const float duty = pi_step(&pi, 120.0f - rpm, PERIOD_MS / 1000.0f);
            const MotorFault fault = motor_check(rpm, duty >= pi.out_max, &stalled);
            if (fault == MOTOR_OK) {
                TIM1->CCR1 = (uint32_t)duty;
            } else {
                motor_off();
                running = false;
                uart1_puts(fault == MOTOR_STALLED ? "STALL: the shaft does not turn\r\n"
                                                  : "WRONG WAY: swap encoder A and B\r\n");
            }
        }

        if (++steps % 50U == 0U) {
            uart1_puts(running ? "run rpm=" : "off rpm=");
            if (rpm < 0.0f) uart1_puts("-");
            uart1_put_u32((uint32_t)(rpm < 0.0f ? -rpm : rpm));
            uart1_puts("\r\n");
        }
        IWDG_KR = 0xAAAAU;                   /* only a completed control step feeds the watchdog */
    }
}
