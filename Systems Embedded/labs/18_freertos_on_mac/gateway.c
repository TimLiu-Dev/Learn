/* The Milestone 4 gateway, reduced to its FreeRTOS skeleton.
 *   fake CAN task --queue--> merge task --event bits--> uplink task
 * The uplink waits until BOTH a CAN value and a BLE value are fresh, then sends one line. */
#include <stdio.h>
#include <string.h>
#include "FreeRTOS.h"
#include "event_groups.h"
#include "queue.h"
#include "semphr.h"
#include "task.h"

typedef enum { FROM_CAN, FROM_BLE } Source;
typedef struct { Source source; int32_t value; } Message; /* small, so the queue copies it */

#define FRESH_CAN (1U << 0)
#define FRESH_BLE (1U << 1)

static QueueHandle_t inbox;
static EventGroupHandle_t fresh;
static SemaphoreHandle_t latest_lock;
static struct { int32_t speed, temperature; } latest;
static volatile uint32_t dropped, sent, quiet;

static void can_task(void *arg) {
    (void)arg;
    TickType_t wake = xTaskGetTickCount();
    for (int32_t speed = 0;; ++speed) {
        const Message m = { FROM_CAN, speed };
        if (xQueueSend(inbox, &m, 0) != pdPASS) ++dropped; /* never wait: count the loss */
        vTaskDelayUntil(&wake, pdMS_TO_TICKS(10));          /* a steady 100 Hz */
    }
}

static void ble_task(void *arg) {
    (void)arg;
    for (int32_t t = 200;; ++t) {
        const Message m = { FROM_BLE, t };
        if (xQueueSend(inbox, &m, 0) != pdPASS) ++dropped;
        vTaskDelay(pdMS_TO_TICKS(100));
    }
}

static void merge_task(void *arg) {
    (void)arg;
    Message m;
    for (;;) {
        xQueueReceive(inbox, &m, portMAX_DELAY);            /* sleeps, uses no CPU */
        xSemaphoreTake(latest_lock, portMAX_DELAY);
        if (m.source == FROM_CAN) latest.speed = m.value;
        else latest.temperature = m.value;
        xSemaphoreGive(latest_lock);
        xEventGroupSetBits(fresh, m.source == FROM_CAN ? FRESH_CAN : FRESH_BLE);
#ifdef SLOW_MERGE
        vTaskDelay(pdMS_TO_TICKS(50));                      /* experiment: a slow consumer */
#endif
    }
}

static void uplink_task(void *arg) {
    (void)arg;
    while (sent < 5U && quiet < 3U) {
        const EventBits_t got = xEventGroupWaitBits(fresh, FRESH_CAN | FRESH_BLE,
                                                    pdTRUE,  /* clear them afterwards */
                                                    pdTRUE,  /* wait for ALL of them */
                                                    pdMS_TO_TICKS(500));
        if ((got & (FRESH_CAN | FRESH_BLE)) != (FRESH_CAN | FRESH_BLE)) {
            ++quiet;                                         /* a timeout is information: report it */
            printf("  t=%ums a source went quiet, dropped=%u\n", (unsigned)xTaskGetTickCount(), (unsigned)dropped);
            continue;
        }
        xSemaphoreTake(latest_lock, portMAX_DELAY);
        const int32_t speed = latest.speed, temperature = latest.temperature;
        xSemaphoreGive(latest_lock);                         /* copy, release, THEN do slow work */
        printf("  t=%ums speed=%d temp=%d.%d dropped=%u\n", (unsigned)xTaskGetTickCount(), (int)speed,
               (int)(temperature / 10), (int)(temperature % 10), (unsigned)dropped);
        ++sent;
    }
    vTaskEndScheduler();
    for (;;) vTaskDelay(1);
}

int main(void) {
    setvbuf(stdout, NULL, _IOLBF, 0); /* show each line at once, even through a pipe */
    inbox = xQueueCreate(8, sizeof(Message));
    fresh = xEventGroupCreate();
    latest_lock = xSemaphoreCreateMutex();
    configASSERT(inbox && fresh && latest_lock);

    xTaskCreate(can_task, "can", configMINIMAL_STACK_SIZE, NULL, 4, NULL);
    xTaskCreate(ble_task, "ble", configMINIMAL_STACK_SIZE, NULL, 3, NULL);
    xTaskCreate(merge_task, "merge", configMINIMAL_STACK_SIZE, NULL, 3, NULL);
    xTaskCreate(uplink_task, "uplink", configMINIMAL_STACK_SIZE, NULL, 2, NULL);
    vTaskStartScheduler();

    printf("  [Lab 18] FreeRTOS gateway sent %u lines, dropped %u messages.\n", (unsigned)sent, (unsigned)dropped);
    return sent == 5U ? 0 : 1;
}
