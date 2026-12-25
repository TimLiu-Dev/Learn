// SPDX-License-Identifier: GPL-2.0
/*
 * Lesson 22: a module with a bug, so you can practise reading an oops.
 * Load it only in a VM.
 */
#include <linux/init.h>
#include <linux/module.h>
#include <linux/printk.h>

struct session {
	int id;
	int refs;
};

static struct session *active; /* never set: this is the bug */

static noinline int session_get(struct session *s)
{
	return ++s->refs;
}

static int __init oops_init(void)
{
	pr_info("aegis_oops: about to touch a session\n");
	return session_get(active);
}
module_init(oops_init);

MODULE_LICENSE("GPL");
MODULE_DESCRIPTION("A NULL pointer bug from the OS course");
