#pragma once
#include "lvgl.h"
/* Starts the ST7789 and returns the LVGL display. Call it from the task that will own LVGL. */
lv_display_t *display_start(void);
