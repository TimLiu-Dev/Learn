/* Milestone 4, Node B: CAN frames in on core 0, LVGL dashboard on core 1. */
#include <stdio.h>
#include "display.h"
#include "esp_check.h"
#include "esp_twai.h"
#include "esp_twai_onchip.h"
#include "freertos/FreeRTOS.h"
#include "freertos/queue.h"
#include "freertos/task.h"

typedef struct { uint32_t id; uint8_t len, data[8]; } CanMsg;
static QueueHandle_t to_ui; /* length 1: the screen only ever needs the newest value */

static bool on_can_rx(twai_node_handle_t node, const twai_rx_done_event_data_t *event, void *ctx) {
    CanMsg msg = {0};
    twai_frame_t frame = { .buffer = msg.data, .buffer_len = sizeof msg.data };
    BaseType_t woken = pdFALSE;
    if (twai_node_receive_from_isr(node, &frame) == ESP_OK) {
        msg.id = frame.header.id;
        msg.len = (uint8_t)frame.header.dlc;
        xQueueSendFromISR(ctx, &msg, &woken);
    }
    return woken == pdTRUE;
}

static void can_task(void *arg) {
    QueueHandle_t rx = xQueueCreate(32, sizeof(CanMsg));
    twai_node_handle_t node;
    const twai_onchip_node_config_t config = {
        .io_cfg = { .tx = 4, .rx = 5, .quanta_clk_out = -1, .bus_off_indicator = -1 },
        .bit_timing.bitrate = 1000000, .fail_retry_cnt = -1, .tx_queue_depth = 5,
    };
    const twai_event_callbacks_t callbacks = { .on_rx_done = on_can_rx };
    ESP_ERROR_CHECK(twai_new_node_onchip(&config, &node));
    ESP_ERROR_CHECK(twai_node_register_event_callbacks(node, &callbacks, rx));
    ESP_ERROR_CHECK(twai_node_enable(node));

    CanMsg msg;
    for (;;) {
        xQueueReceive(rx, &msg, portMAX_DELAY);
        if (msg.id == 0x121 && msg.len >= 2) {
            const uint32_t uptime = msg.data[0] | (msg.data[1] << 8);
            xQueueOverwrite(to_ui, &uptime); /* never blocks: replaces the old value */
        }
    }
}

/* LVGL is not thread-safe. This is the only task that ever calls an lv_ function. */
static void ui_task(void *arg) {
    display_start();
    lv_obj_t *label = lv_label_create(lv_screen_active());
    lv_obj_set_style_text_font(label, &lv_font_montserrat_28, 0);
    lv_label_set_text(label, "waiting for CAN");
    lv_obj_center(label);

    for (;;) {
        uint32_t uptime;
        if (xQueueReceive(to_ui, &uptime, 0) == pdPASS)
            lv_label_set_text_fmt(label, "node up %" LV_PRIu32 " s", uptime);
        uint32_t wait_ms = lv_timer_handler();   /* draws what changed, says when it wants to run again */
        if (wait_ms < 5) wait_ms = 5;
        if (wait_ms > 33) wait_ms = 33;
        vTaskDelay(pdMS_TO_TICKS(wait_ms));
    }
}

void app_main(void) {
    to_ui = xQueueCreate(1, sizeof(uint32_t));
    xTaskCreatePinnedToCore(can_task, "can", 4096, NULL, 10, NULL, 0);
    xTaskCreatePinnedToCore(ui_task, "ui", 10240, NULL, 4, NULL, 1);

    static char stats[1024];
    for (;;) {
        vTaskDelay(pdMS_TO_TICKS(5000));
        vTaskList(stats);                        /* evidence for the milestone: the last column is the core */
        printf("%s\n", stats);
        vTaskGetRunTimeStats(stats);             /* and how much CPU time each task used */
        printf("%s\n", stats);
    }
}
