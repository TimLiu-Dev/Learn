// SPDX-License-Identifier: GPL-2.0
/*
 * Lesson 21: a small character device. What you write to /dev/aegis_echo,
 * you can read back.
 */
#include <linux/fs.h>
#include <linux/miscdevice.h>
#include <linux/module.h>
#include <linux/mutex.h>
#include <linux/uaccess.h>

#define BUF_SIZE 256

static DEFINE_MUTEX(echo_lock); /* protects echo_buf and echo_len */
static char echo_buf[BUF_SIZE];
static size_t echo_len;

static ssize_t echo_read(struct file *file, char __user *ubuf, size_t count, loff_t *ppos)
{
	ssize_t ret;

	mutex_lock(&echo_lock);
	ret = simple_read_from_buffer(ubuf, count, ppos, echo_buf, echo_len);
	mutex_unlock(&echo_lock);
	return ret;
}

static ssize_t echo_write(struct file *file, const char __user *ubuf, size_t count, loff_t *ppos)
{
	if (count > BUF_SIZE)
		return -EINVAL;

	mutex_lock(&echo_lock);
	if (copy_from_user(echo_buf, ubuf, count)) {
		echo_len = 0; /* the buffer may be half written */
		mutex_unlock(&echo_lock);
		return -EFAULT;
	}
	echo_len = count;
	mutex_unlock(&echo_lock);
	return count;
}

static const struct file_operations echo_fops = {
	.owner = THIS_MODULE,
	.read = echo_read,
	.write = echo_write,
};

static struct miscdevice echo_dev = {
	.minor = MISC_DYNAMIC_MINOR,
	.name = "aegis_echo",
	.fops = &echo_fops,
	.mode = 0666,
};

module_misc_device(echo_dev);

MODULE_LICENSE("GPL");
MODULE_DESCRIPTION("Echo device from the OS course");
