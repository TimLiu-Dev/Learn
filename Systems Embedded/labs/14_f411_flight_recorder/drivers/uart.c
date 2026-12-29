#include "uart.h"
#include "../f411.h"

void uart1_init(void) {
    RCC_AHB1ENR |= 1U << 0;                                       /* GPIOA clock */
    RCC_APB2ENR |= 1U << 4;                                       /* USART1 clock */
    GPIOA->MODER = (GPIOA->MODER & ~(3U << 18)) | (2U << 18);     /* PA9 = alternate function */
    GPIOA->AFR[1] = (GPIOA->AFR[1] & ~(0xFU << 4)) | (7U << 4);   /* AF7 = USART1 */
    USART1->BRR = 139U;                                           /* 16 MHz / 115200 = 138.9 */
    USART1->CR1 = (1U << 13) | (1U << 3);                         /* UE, TE */
}

static void put_char(char c) {
    while ((USART1->SR & (1U << 7)) == 0U) { }                    /* TXE: room for a byte */
    USART1->DR = (uint8_t)c;
}

void uart1_puts(const char *s) {
    while (*s != '\0') put_char(*s++);
}

void uart1_put_u32(uint32_t v) {
    char buf[11];
    uint32_t i = sizeof buf - 1U;
    buf[i] = '\0';
    do { buf[--i] = (char)('0' + v % 10U); v /= 10U; } while (v != 0U);
    uart1_puts(&buf[i]);
}
