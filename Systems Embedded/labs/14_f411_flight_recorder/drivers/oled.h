#ifndef OLED_H
#define OLED_H
#include <stdbool.h>
#include <stdint.h>
/* SSD1306: SCK PA5, MOSI PA7, CS PB0, DC PB10, RST PB12. PA4 is held high (onboard flash CS). */
extern uint8_t oled_fb[1024];
void oled_init(void);
bool oled_busy(void);                  /* true while DMA uses SPI1: wait before another chip on it */
bool oled_flush(void);                 /* starts a DMA transfer; false if one is still running */
void oled_set_pixel(uint8_t fb[1024], uint8_t x, uint8_t y, bool on);
#endif
