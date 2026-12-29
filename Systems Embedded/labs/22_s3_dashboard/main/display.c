#include "display.h"
#include "driver/gpio.h"
#include "driver/spi_master.h"
#include "esp_check.h"
#include "esp_lcd_panel_io.h"
#include "esp_lcd_panel_ops.h"
#include "esp_lcd_panel_st7789.h"
#include "esp_timer.h"

#define SIZE 240
#define LINES 24 /* draw 24 lines at a time: 11.5 KB per buffer, in fast internal RAM */
#define PIN_SCK 12
#define PIN_MOSI 11
#define PIN_DC 10
#define PIN_RST 9
#define PIN_BACKLIGHT 14

/* The SPI DMA has finished: LVGL may reuse this buffer. Runs in interrupt context. */
static bool on_sent(esp_lcd_panel_io_handle_t io, esp_lcd_panel_io_event_data_t *event, void *ctx) {
    lv_display_flush_ready(ctx);
    return false;
}

static void flush(lv_display_t *display, const lv_area_t *area, uint8_t *pixels) {
    esp_lcd_panel_handle_t panel = lv_display_get_user_data(display);
    lv_draw_sw_rgb565_swap(pixels, lv_area_get_size(area)); /* the panel wants the high byte first */
    esp_lcd_panel_draw_bitmap(panel, area->x1, area->y1, area->x2 + 1, area->y2 + 1, pixels);
}

static uint32_t now_ms(void) { return (uint32_t)(esp_timer_get_time() / 1000); }

lv_display_t *display_start(void) {
    const spi_bus_config_t bus = {
        .sclk_io_num = PIN_SCK, .mosi_io_num = PIN_MOSI, .miso_io_num = -1,
        .quadwp_io_num = -1, .quadhd_io_num = -1, .max_transfer_sz = SIZE * LINES * 2,
    };
    ESP_ERROR_CHECK(spi_bus_initialize(SPI2_HOST, &bus, SPI_DMA_CH_AUTO));

    esp_lcd_panel_io_handle_t io;
    const esp_lcd_panel_io_spi_config_t io_config = {
        .cs_gpio_num = -1, .dc_gpio_num = PIN_DC, /* this module has no CS pin ... */
        .spi_mode = 3,                            /* ... so it needs mode 3 */
        .pclk_hz = 40 * 1000 * 1000, .trans_queue_depth = 10, .lcd_cmd_bits = 8, .lcd_param_bits = 8,
    };
    ESP_ERROR_CHECK(esp_lcd_new_panel_io_spi(SPI2_HOST, &io_config, &io));

    esp_lcd_panel_handle_t panel;
    const esp_lcd_panel_dev_config_t panel_config = {
        .reset_gpio_num = PIN_RST, .rgb_ele_order = LCD_RGB_ELEMENT_ORDER_RGB, .bits_per_pixel = 16,
    };
    ESP_ERROR_CHECK(esp_lcd_new_panel_st7789(io, &panel_config, &panel));
    ESP_ERROR_CHECK(esp_lcd_panel_reset(panel));
    ESP_ERROR_CHECK(esp_lcd_panel_init(panel));
    ESP_ERROR_CHECK(esp_lcd_panel_invert_color(panel, true)); /* IPS panels show negatives without this */
    ESP_ERROR_CHECK(esp_lcd_panel_disp_on_off(panel, true));

    lv_init();
    lv_tick_set_cb(now_ms);
    lv_display_t *display = lv_display_create(SIZE, SIZE);
    const size_t bytes = SIZE * LINES * 2;
    void *a = spi_bus_dma_memory_alloc(SPI2_HOST, bytes, 0), *b = spi_bus_dma_memory_alloc(SPI2_HOST, bytes, 0);
    assert(a && b); /* two buffers: LVGL draws one while DMA sends the other */
    lv_display_set_color_format(display, LV_COLOR_FORMAT_RGB565);
    lv_display_set_buffers(display, a, b, bytes, LV_DISPLAY_RENDER_MODE_PARTIAL);
    lv_display_set_user_data(display, panel);
    lv_display_set_flush_cb(display, flush);
    const esp_lcd_panel_io_callbacks_t callbacks = { .on_color_trans_done = on_sent };
    ESP_ERROR_CHECK(esp_lcd_panel_io_register_event_callbacks(io, &callbacks, display));

    const gpio_config_t backlight = { .pin_bit_mask = 1ULL << PIN_BACKLIGHT, .mode = GPIO_MODE_OUTPUT };
    ESP_ERROR_CHECK(gpio_config(&backlight));
    gpio_set_level(PIN_BACKLIGHT, 1);
    return display;
}
