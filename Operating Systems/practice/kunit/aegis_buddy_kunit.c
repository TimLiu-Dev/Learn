// SPDX-License-Identifier: GPL-2.0
/* Unit tests that run inside a small kernel. Lesson 22 shows the idea. */
#include <kunit/test.h>
#include <linux/module.h>

/* The same XOR trick as in Lesson 08 */
static unsigned long find_buddy_pfn(unsigned long pfn, unsigned int order)
{
	return pfn ^ (1UL << order);
}

static void buddy_of_12_is_8(struct kunit *test)
{
	KUNIT_EXPECT_EQ(test, find_buddy_pfn(12, 2), 8);
}

static void buddy_of_buddy_is_me(struct kunit *test)
{
	unsigned int order;

	for (order = 0; order < 10; order++)
		KUNIT_EXPECT_EQ(test, find_buddy_pfn(find_buddy_pfn(4096, order), order), 4096);
}

static struct kunit_case buddy_cases[] = {
	KUNIT_CASE(buddy_of_12_is_8),
	KUNIT_CASE(buddy_of_buddy_is_me),
	{}
};

static struct kunit_suite buddy_suite = {
	.name = "aegis_buddy",
	.test_cases = buddy_cases,
};
kunit_test_suite(buddy_suite);

MODULE_DESCRIPTION("Practice 22: a KUnit suite");
MODULE_LICENSE("GPL");
