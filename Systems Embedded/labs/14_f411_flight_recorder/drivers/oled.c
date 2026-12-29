#include "oled.h"
#include "../f411.h"

#define PIN_HIGH(port, n) ((port)->BSRR = 1U << (n))
#define PIN_LOW(port, n)  ((port)->BSRR = 1U << ((n) + 16U))
enum { CS = 0U, DC = 10U, RST = 12U };                      /* all on port B */

uint8_t oled_fb[1024];
static volatile bool dma_busy;

static void pin_output(GPIO_t *port, uint32_t pin) {
    port->MODER = (port->MODER & ~(3U << (pin * 2U))) | (1U << (pin * 2U));
}

static void spi_wait_idle(void) {
    while ((SPI1->SR & (1U << 1)) == 0U) { }                /* TXE: last byte left the buffer */
    while ((SPI1->SR & (1U << 7)) != 0U) { }                /* BSY: last bit left the pin */
}

static void send_command(uint8_t c) {
    PIN_LOW(GPIOB, DC);
    PIN_LOW(GPIOB, CS);
    while ((SPI1->SR & (1U << 1)) == 0U) { }
    *(volatile uint8_t *)&SPI1->DR = c;
    spi_wait_idle();
    PIN_HIGH(GPIOB, CS);
}

void oled_init(void) {
    RCC_AHB1ENR |= (1U << 0) | (1U << 1) | (1U << 22);      /* GPIOA, GPIOB, DMA2 */
    RCC_APB2ENR |= 1U << 12;                                /* SPI1 */

    PIN_HIGH(GPIOA, 4U);                                    /* keep the onboard flash deselected */
    PIN_HIGH(GPIOB, CS);
    pin_output(GPIOA, 4U);
    pin_output(GPIOB, CS);
    pin_output(GPIOB, DC);
    pin_output(GPIOB, RST);

    /* PA5 = SCK, PA7 = MOSI, alternate function 5 */
    GPIOA->MODER = (GPIOA->MODER & ~((3U << 10) | (3U << 14))) | (2U << 10) | (2U << 14);
    GPIOA->AFR[0] = (GPIOA->AFR[0] & ~((0xFU << 20) | (0xFU << 28))) | (5U << 20) | (5U << 28);
    GPIOA->OSPEEDR |= (2U << 10) | (2U << 14);

    /* Master, software slave select, mode 0, clock = 16 MHz / 2 = 8 MHz (SSD1306 limit: 10 MHz) */
    SPI1->CR1 = (1U << 2) | (1U << 9) | (1U << 8);
    SPI1->CR2 = 1U << 1;                                    /* TXDMAEN */
    SPI1->CR1 |= 1U << 6;                                   /* SPE */

    PIN_LOW(GPIOB, RST);
    for (volatile uint32_t i = 0; i < 20000U; i = i + 1U) { }
    PIN_HIGH(GPIOB, RST);
    for (volatile uint32_t i = 0; i < 20000U; i = i + 1U) { }

    static const uint8_t setup[] = {
        0xAE,             /* display off while configuring */
        0xD5, 0x80,       /* clock divide */
        0xA8, 0x3F,       /* 64 rows */
        0xD3, 0x00, 0x40, /* no vertical offset, start at line 0 */
        0x8D, 0x14,       /* charge pump ON: without this the screen stays black */
        0x20, 0x00,       /* horizontal addressing: one 1024-byte burst fills every page */
        0xA1, 0xC8,       /* flip so (0,0) is top left */
        0xDA, 0x12, 0x81, 0x7F, 0xD9, 0xF1, 0xDB, 0x40,
        0xA4, 0xA6, 0xAF  /* show RAM, not inverted, display on */
    };
    for (uint32_t i = 0; i < sizeof setup; ++i) send_command(setup[i]);
    nvic_enable(IRQ_DMA2_STREAM3);
}

bool oled_busy(void) { return dma_busy; }

bool oled_flush(void) {
    if (dma_busy) return false;
    dma_busy = true;
    static const uint8_t window[] = { 0x21, 0, 127, 0x22, 0, 7 }; /* full column and page range */
    for (uint32_t i = 0; i < sizeof window; ++i) send_command(window[i]);

    PIN_HIGH(GPIOB, DC);
    PIN_LOW(GPIOB, CS);

    DMA_Stream_t *s = &DMA2->S[3];                          /* stream 3, channel 3 = SPI1_TX */
    s->CR = 0U;
    while ((s->CR & 1U) != 0U) { }
    DMA2->LIFCR = 0x3DU << 22;                              /* clear all stream 3 flags */
    s->PAR = (uint32_t)(uintptr_t)&SPI1->DR;
    s->M0AR = (uint32_t)(uintptr_t)oled_fb;
    s->NDTR = sizeof oled_fb;
    /* channel 3, memory increment, memory-to-peripheral, transfer-complete interrupt */
    s->CR = (3U << 25) | (1U << 10) | (1U << 6) | (1U << 4);
    s->CR |= 1U;
    return true;
}

void DMA2_Stream3_IRQHandler(void) {
    DMA2->LIFCR = 0x3DU << 22;
    spi_wait_idle();                                        /* DMA is done, but SPI is still shifting */
    PIN_HIGH(GPIOB, CS);
    dma_busy = false;
}
