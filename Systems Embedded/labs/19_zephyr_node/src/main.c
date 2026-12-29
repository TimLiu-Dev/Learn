/* Milestone 4, Node A: BME280 -> Bluetooth LE notifications, with a shell to tune the interval. */
#include <stdlib.h>
#include <zephyr/bluetooth/bluetooth.h>
#include <zephyr/bluetooth/conn.h>
#include <zephyr/bluetooth/gatt.h>
#include <zephyr/bluetooth/uuid.h>
#include <zephyr/device.h>
#include <zephyr/drivers/sensor.h>
#include <zephyr/kernel.h>
#include <zephyr/logging/log.h>
#include <zephyr/settings/settings.h>
#include <zephyr/shell/shell.h>
#include "reading.h"

LOG_MODULE_REGISTER(node, LOG_LEVEL_INF);

#define SERVICE_UUID BT_UUID_128_ENCODE(0x7b1e0001, 0x5f3a, 0x4c0e, 0x9a52, 0x3d1f6c2b8e10)
#define READING_UUID BT_UUID_128_ENCODE(0x7b1e0002, 0x5f3a, 0x4c0e, 0x9a52, 0x3d1f6c2b8e10)

static const struct device *const bme280 = DEVICE_DT_GET(DT_NODELABEL(bme280));
static uint8_t reading[READING_SIZE];
static atomic_t interval_ms = ATOMIC_INIT(1000);
static atomic_t subscribed;

static void sample(struct k_work *work);
static K_WORK_DELAYABLE_DEFINE(sample_work, sample);

static ssize_t on_read(struct bt_conn *conn, const struct bt_gatt_attr *attr, void *buf, uint16_t len,
		       uint16_t offset)
{
	return bt_gatt_attr_read(conn, attr, buf, len, offset, reading, sizeof(reading));
}

static void on_subscribe(const struct bt_gatt_attr *attr, uint16_t value)
{
	atomic_set(&subscribed, value == BT_GATT_CCC_NOTIFY);
	if (value == BT_GATT_CCC_NOTIFY) {
		k_work_reschedule(&sample_work, K_NO_WAIT);	/* measure only while somebody listens */
	}
}

BT_GATT_SERVICE_DEFINE(telemetry,
	BT_GATT_PRIMARY_SERVICE(BT_UUID_DECLARE_128(SERVICE_UUID)),
	BT_GATT_CHARACTERISTIC(BT_UUID_DECLARE_128(READING_UUID), BT_GATT_CHRC_READ | BT_GATT_CHRC_NOTIFY,
			       BT_GATT_PERM_READ, on_read, NULL, NULL),
	BT_GATT_CCC(on_subscribe, BT_GATT_PERM_READ | BT_GATT_PERM_WRITE));

static void sample(struct k_work *work)
{
	struct sensor_value t, h, p;
	int err = sensor_sample_fetch(bme280);

	if (!err) {
		sensor_channel_get(bme280, SENSOR_CHAN_AMBIENT_TEMP, &t);
		sensor_channel_get(bme280, SENSOR_CHAN_HUMIDITY, &h);
		sensor_channel_get(bme280, SENSOR_CHAN_PRESS, &p);	/* kilopascals */
		reading_pack(reading, (int32_t)(sensor_value_to_milli(&t) / 10),
			     (uint32_t)(sensor_value_to_milli(&h) / 10), (uint32_t)sensor_value_to_milli(&p));
		bt_gatt_notify(NULL, &telemetry.attrs[1], reading, sizeof(reading));
	} else {
		LOG_WRN("BME280 read failed (%d)", err);
	}
	if (atomic_get(&subscribed)) {
		k_work_reschedule(&sample_work, K_MSEC(atomic_get(&interval_ms)));
	}
}

static const struct bt_data adv[] = {
	BT_DATA_BYTES(BT_DATA_FLAGS, BT_LE_AD_GENERAL | BT_LE_AD_NO_BREDR),
	BT_DATA_BYTES(BT_DATA_UUID128_ALL, SERVICE_UUID),
};
static const struct bt_data scan_response[] = {
	BT_DATA(BT_DATA_NAME_COMPLETE, CONFIG_BT_DEVICE_NAME, sizeof(CONFIG_BT_DEVICE_NAME) - 1),
};

static void advertise(struct k_work *work)
{
	/* A slow interval (1 to 1.2 s) costs little energy, but the phone needs longer to find us. */
	const struct bt_le_adv_param *slow = BT_LE_ADV_PARAM(BT_LE_ADV_OPT_CONN, BT_GAP_ADV_SLOW_INT_MIN,
							     BT_GAP_ADV_SLOW_INT_MAX, NULL);
	int err = bt_le_adv_start(slow, adv, ARRAY_SIZE(adv), scan_response, ARRAY_SIZE(scan_response));

	if (err) {
		LOG_ERR("advertising failed (%d)", err);
	}
}
static K_WORK_DEFINE(advertise_work, advertise);

static void on_disconnected(struct bt_conn *conn, uint8_t reason)
{
	atomic_set(&subscribed, 0);
	LOG_INF("disconnected (0x%02x)", reason);
}
static void on_recycled(void)
{
	k_work_submit(&advertise_work);	/* only now is the connection object free to be used again */
}
BT_CONN_CB_DEFINE(connection_callbacks) = { .disconnected = on_disconnected, .recycled = on_recycled };

#ifdef CONFIG_SHELL
static int cmd_interval(const struct shell *sh, size_t argc, char **argv)
{
	long ms = strtol(argv[1], NULL, 10);

	if (ms < 100 || ms > 60000) {
		shell_error(sh, "use 100 to 60000 ms");
		return -EINVAL;
	}
	atomic_set(&interval_ms, ms);
	shell_print(sh, "sampling every %ld ms", ms);
	return 0;
}
SHELL_CMD_ARG_REGISTER(interval, NULL, "Set the sampling interval in ms", cmd_interval, 2, 0);
#endif

int main(void)
{
	if (!device_is_ready(bme280)) {
		LOG_ERR("BME280 not found: check 3.3 V, SDA, SCL and the address");
	}
	int err = bt_enable(NULL);

	if (err) {
		LOG_ERR("Bluetooth failed (%d)", err);
		return err;
	}
	if (IS_ENABLED(CONFIG_BT_SETTINGS)) {
		settings_load();	/* bring back the pairings that were saved before the reset */
	}
	advertise(NULL);
	LOG_INF("advertising as %s", CONFIG_BT_DEVICE_NAME);
	return 0;	/* the work queue does the rest, and the CPU sleeps in between */
}
