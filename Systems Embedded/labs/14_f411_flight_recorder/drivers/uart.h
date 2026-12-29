#ifndef UART_H
#define UART_H
#include <stdint.h>
void uart1_init(void); /* PA9 = TX, 115200 baud, assumes the 16 MHz reset clock */
void uart1_puts(const char *s);
void uart1_put_u32(uint32_t v);
#endif
