#include "imu.h"
#include "../f411.h"

#define SR1_SB    (1U << 0)
#define SR1_ADDR  (1U << 1)
#define SR1_BTF   (1U << 2)
#define SR1_RXNE  (1U << 6)
#define SR1_TXE   (1U << 7)
#define SR1_BERR  (1U << 8)            /* can be false in master mode (errata ES0287 2.9.1): clear, carry on */
#define SR1_ERR   ((1U << 9) | (1U << 10)) /* arbitration lost, no ACK */
#define CR1_START (1U << 8)
#define CR1_STOP  (1U << 9)
#define CR1_ACK   (1U << 10)

static uint8_t imu_addr = 0x6AU;       /* 0x6B if the board ties SA0 high */
static volatile bool data_ready;

/* Every wait has a limit: a missing sensor must return an error, not freeze the board. */
static bool wait_sr1(uint32_t flag) {
    for (uint32_t i = 0; i < 20000U; ++i) {
        uint32_t sr1 = I2C1->SR1;
        if ((sr1 & SR1_BERR) != 0U) I2C1->SR1 = ~SR1_BERR;
        if ((sr1 & SR1_ERR) != 0U) break;
        if ((sr1 & flag) != 0U) return true;
    }
    I2C1->SR1 = ~SR1_ERR;              /* error flags clear when 0 is written */
    I2C1->CR1 |= CR1_STOP;
    return false;
}

static bool start_and_address(uint8_t addr_rw) {
    I2C1->CR1 |= CR1_START;
    if (!wait_sr1(SR1_SB)) return false;
    I2C1->DR = addr_rw;
    return wait_sr1(SR1_ADDR);         /* caller clears ADDR by reading SR2 */
}

static void i2c_setup(void) {
    I2C1->CR1 = 1U << 15;              /* software reset */
    I2C1->CR1 = 0U;
    I2C1->CR2 = 16U;                   /* APB1 clock in MHz */
    I2C1->CCR = (1U << 15) | 14U;      /* fast mode: 16 MHz / (3 x 14) = 381 kHz */
    I2C1->TRISE = 5U;                  /* 300 ns x 16 MHz + 1 */
    I2C1->CR1 = 1U;                    /* PE */
}

/* RM0383 18.6.1: do not touch CR1 while STOP is pending. If the bus stays stuck, reset I2C1. */
static void i2c_wait_idle(void) {
    for (uint32_t i = 0; i < 20000U; ++i)
        if ((I2C1->CR1 & CR1_STOP) == 0U && (I2C1->SR2 & 2U) == 0U) return;
    i2c_setup();
}

static bool write_reg(uint8_t reg, uint8_t value) {
    i2c_wait_idle();
    if (!start_and_address((uint8_t)(imu_addr << 1))) return false;
    (void)I2C1->SR2;
    I2C1->DR = reg;
    if (!wait_sr1(SR1_TXE)) return false;
    I2C1->DR = value;
    if (!wait_sr1(SR1_BTF)) return false;
    I2C1->CR1 |= CR1_STOP;
    return true;
}

/* RM0383 section 18.3.3: NACK and STOP must be set before the final byte arrives. */
static bool read_regs(uint8_t reg, uint8_t *buf, uint32_t n) {
    i2c_wait_idle();
    if (!start_and_address((uint8_t)(imu_addr << 1))) return false;
    (void)I2C1->SR2;
    I2C1->DR = reg;
    if (!wait_sr1(SR1_BTF)) return false;

    I2C1->CR1 |= CR1_ACK;
    if (!start_and_address((uint8_t)((imu_addr << 1) | 1U))) return false;
    if (n == 1U) I2C1->CR1 &= ~CR1_ACK;
    (void)I2C1->SR2;                   /* clears ADDR: the sensor starts sending now */
    if (n == 1U) I2C1->CR1 |= CR1_STOP;

    for (uint32_t i = 0; i < n; ++i) {
        if (n - i == 3U) {             /* three bytes left: stretch the clock, then wind down */
            if (!wait_sr1(SR1_BTF)) return false;
            I2C1->CR1 &= ~CR1_ACK;
            buf[i++] = (uint8_t)I2C1->DR;
            if (!wait_sr1(SR1_BTF)) return false;
            I2C1->CR1 |= CR1_STOP;
            buf[i++] = (uint8_t)I2C1->DR;
        }
        if (!wait_sr1(SR1_RXNE)) return false;
        buf[i] = (uint8_t)I2C1->DR;
    }
    return true;                       /* n == 2 needs the POS sequence and is not supported */
}

bool imu_init(void) {
    RCC_AHB1ENR |= 1U << 1;            /* GPIOB */
    RCC_APB1ENR |= 1U << 21;           /* I2C1 */
    RCC_APB2ENR |= 1U << 14;           /* SYSCFG, needed to route PB1 to EXTI1 */

    /* PB8/PB9: open-drain, alternate function 4 */
    GPIOB->OTYPER |= (1U << 8) | (1U << 9);
    GPIOB->MODER = (GPIOB->MODER & ~(0xFU << 16)) | (0xAU << 16);
    GPIOB->AFR[1] = (GPIOB->AFR[1] & ~0xFFU) | 0x44U;

    i2c_setup();

    uint8_t id = 0U;
    if (!read_regs(0x0FU, &id, 1U)) {  /* WHO_AM_I: try the other address before giving up */
        imu_addr = 0x6BU;
        if (!read_regs(0x0FU, &id, 1U)) return false;
    }
    if (id != 0x70U) return false;

    if (!write_reg(0x12U, 0x44U)) return false; /* CTRL3: BDU + auto-increment */
    if (!write_reg(0x0DU, 0x01U)) return false; /* INT1_CTRL: accel data ready */
    if (!write_reg(0x10U, 0x06U)) return false; /* CTRL1: accel 120 Hz, high performance */
    if (!write_reg(0x11U, 0x06U)) return false; /* CTRL2: gyro 120 Hz, high performance */

    SYSCFG->EXTICR[0] = (SYSCFG->EXTICR[0] & ~(0xFU << 4)) | (1U << 4); /* EXTI1 = port B */
    EXTI->RTSR |= 1U << 1;
    EXTI->IMR |= 1U << 1;
    nvic_enable(IRQ_EXTI1);
    data_ready = true;                 /* INT1 may already be high, so force a first read */
    return true;
}

/* Keep this interrupt tiny: note the event. PendSV does the slow I2C read, at the lowest priority. */
void EXTI1_IRQHandler(void) {
    EXTI->PR = 1U << 1;                /* writing 1 clears it */
    data_ready = true;
    pendsv_request();
}

void imu_service(Ring *r, uint32_t now_ms) {
    if (!data_ready) return;
    data_ready = false;
    uint8_t raw[12];
    ImuSample s;
    if (!read_regs(0x22U, raw, sizeof raw)) {
        data_ready = true;             /* the main loop asks again, or INT1 stays high forever */
        return;
    }
    imu_decode(raw, &s);
    s.t_ms = now_ms;
    (void)ring_push(r, &s);
}
