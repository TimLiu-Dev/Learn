// SPDX-License-Identifier: GPL-2.0
/* INA226 I2C driver: blocks in read()/poll() until the ALERT pin says a new result is ready. */
#include <linux/crc-itu-t.h>
#include <linux/fs.h>
#include <linux/i2c.h>
#include <linux/interrupt.h>
#include <linux/miscdevice.h>
#include <linux/module.h>
#include <linux/mutex.h>
#include <linux/poll.h>
#include <linux/uaccess.h>
#include <linux/wait.h>
#include "telemetry_sensor.h"

#define REG_CONFIG	0x00
#define REG_BUS_V	0x02
#define REG_MASK_EN	0x06
#define REG_DIE_ID	0xFF
#define DIE_ID_INA226	0x2260
#define CONFIG_BASE	0x4127	/* 1.1 ms conversions, shunt + bus, continuous */
#define MASK_CNVR	0x0400	/* pull ALERT low when a conversion is ready */

struct telem {
	struct i2c_client *client;
	struct miscdevice misc;
	wait_queue_head_t wq;
	struct mutex lock;		/* protects everything below */
	bool ready;
	u8 seq;
	u8 packet[TELEM_PACKET_SIZE];
};

/* Runs in a kernel thread, so it may sleep while I2C moves bytes. */
static irqreturn_t telem_irq_thread(int irq, void *data)
{
	struct telem *t = data;
	/* Reading Mask/Enable clears the flag and releases the ALERT pin. */
	s32 flags = i2c_smbus_read_word_swapped(t->client, REG_MASK_EN);
	s32 raw = i2c_smbus_read_word_swapped(t->client, REG_BUS_V);
	u16 mv, crc;

	if (flags < 0 || raw < 0) {
		dev_err_ratelimited(&t->client->dev, "I2C read failed: %d %d\n", flags, raw);
		return IRQ_HANDLED;
	}

	mv = raw * 5 / 4;		/* one bit is 1.25 mV */

	mutex_lock(&t->lock);
	memset(t->packet, 0, sizeof(t->packet));
	t->packet[0] = 0xAA;
	t->packet[1] = 0x55;
	t->packet[2] = t->seq++;
	t->packet[3] = 0x02;		/* power frame, see Lesson 0033 */
	t->packet[10] = mv >> 8;
	t->packet[11] = mv & 0xFF;
	crc = crc_itu_t(0xFFFF, t->packet, 14);
	t->packet[14] = crc >> 8;
	t->packet[15] = crc & 0xFF;
	t->ready = true;
	mutex_unlock(&t->lock);

	wake_up_interruptible(&t->wq);
	return IRQ_HANDLED;
}

static int telem_open(struct inode *inode, struct file *filp)
{
	/* The misc core stored its own struct here. Step back to ours. */
	filp->private_data = container_of(filp->private_data, struct telem, misc);
	return 0;
}

static ssize_t telem_read(struct file *filp, char __user *buf, size_t count, loff_t *pos)
{
	struct telem *t = filp->private_data;
	u8 packet[TELEM_PACKET_SIZE];
	int ret;

	if (count < sizeof(packet))
		return -EINVAL;

	mutex_lock(&t->lock);
	while (!t->ready) {		/* another reader may take the packet first */
		mutex_unlock(&t->lock);
		if (filp->f_flags & O_NONBLOCK)
			return -EAGAIN;
		ret = wait_event_interruptible(t->wq, READ_ONCE(t->ready));
		if (ret)
			return ret;
		mutex_lock(&t->lock);
	}
	memcpy(packet, t->packet, sizeof(packet));
	t->ready = false;
	mutex_unlock(&t->lock);

	/* copy_to_user() may fault and sleep, so do it after dropping the lock. */
	return copy_to_user(buf, packet, sizeof(packet)) ? -EFAULT : sizeof(packet);
}

static __poll_t telem_poll(struct file *filp, struct poll_table_struct *wait)
{
	struct telem *t = filp->private_data;

	poll_wait(filp, &t->wq, wait);
	return READ_ONCE(t->ready) ? EPOLLIN | EPOLLRDNORM : 0;
}

static long telem_ioctl(struct file *filp, unsigned int cmd, unsigned long arg)
{
	struct telem *t = filp->private_data;
	u32 avg;

	if (cmd != TELEM_IOC_SET_AVG)
		return -ENOTTY;		/* the standard answer to an unknown ioctl */
	if (get_user(avg, (u32 __user *)arg))
		return -EFAULT;
	if (avg > 7)
		return -EINVAL;
	return i2c_smbus_write_word_swapped(t->client, REG_CONFIG, CONFIG_BASE | (avg << 9));
}

static const struct file_operations telem_fops = {
	.owner = THIS_MODULE,		/* blocks rmmod while a file is open */
	.open = telem_open,
	.read = telem_read,
	.poll = telem_poll,
	.unlocked_ioctl = telem_ioctl,
	.compat_ioctl = compat_ptr_ioctl,
};

static int telem_probe(struct i2c_client *client)
{
	struct device *dev = &client->dev;
	struct telem *t;
	int ret;

	ret = i2c_smbus_read_word_swapped(client, REG_DIE_ID);
	if (ret < 0)
		return dev_err_probe(dev, ret, "no answer on I2C\n");
	if ((ret & 0xFFF0) != DIE_ID_INA226)
		return dev_err_probe(dev, -ENODEV, "unexpected die ID 0x%04x\n", ret);
	if (client->irq <= 0)
		return dev_err_probe(dev, -EINVAL, "no interrupt in the Device Tree\n");

	t = devm_kzalloc(dev, sizeof(*t), GFP_KERNEL);
	if (!t)
		return -ENOMEM;
	t->client = client;
	mutex_init(&t->lock);
	init_waitqueue_head(&t->wq);
	i2c_set_clientdata(client, t);

	ret = i2c_smbus_write_word_swapped(client, REG_CONFIG, CONFIG_BASE | (2 << 9));
	if (!ret)
		ret = i2c_smbus_write_word_swapped(client, REG_MASK_EN, MASK_CNVR);
	if (ret)
		return dev_err_probe(dev, ret, "configuration failed\n");

	ret = devm_request_threaded_irq(dev, client->irq, NULL, telem_irq_thread,
					IRQF_ONESHOT | IRQF_TRIGGER_LOW, "telemetry_sensor", t);
	if (ret)
		return dev_err_probe(dev, ret, "cannot claim the interrupt\n");

	t->misc.minor = MISC_DYNAMIC_MINOR;
	t->misc.name = "telemetry_sensor";
	t->misc.fops = &telem_fops;
	t->misc.parent = dev;
	ret = misc_register(&t->misc);
	if (ret)
		return dev_err_probe(dev, ret, "cannot create /dev node\n");

	dev_info(dev, "ready at /dev/telemetry_sensor\n");
	return 0;
}

static void telem_remove(struct i2c_client *client)
{
	struct telem *t = i2c_get_clientdata(client);

	/*
	 * Not safe while a program has the device open: devm_ then frees memory it still uses.
	 * So: stop all readers, rmmod (it refuses while a file is open), then remove the overlay.
	 */
	misc_deregister(&t->misc);
	/* devm_ frees the interrupt and memory afterwards, in reverse order. */
}

static const struct of_device_id telem_of_match[] = {
	{ .compatible = "lab,telemetry-ina226" },
	{ }
};
MODULE_DEVICE_TABLE(of, telem_of_match);

static struct i2c_driver telem_driver = {
	.driver = {
		.name = "telemetry_sensor",
		.of_match_table = telem_of_match,
		.suppress_bind_attrs = true,	/* no unbind through sysfs while files are open */
	},
	.probe = telem_probe,
	.remove = telem_remove,
};
module_i2c_driver(telem_driver);

MODULE_DESCRIPTION("INA226 telemetry character device (learning driver)");
MODULE_LICENSE("GPL");
