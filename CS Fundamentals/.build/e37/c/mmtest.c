/* Test driver for mm.c.  ./mmtest test | frag | overflow | uaf */
#include "mm.h"
#include <assert.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>

static uint32_t rng;                      /* xorshift32: the same numbers in C, Kotlin and Java */
static uint32_t next(void) { rng ^= rng << 13; rng ^= rng >> 17; rng ^= rng << 5; return rng; }

static void test(void) {
    mm_init(FIRST_FIT);
    char *a = mm_malloc(10), *b = mm_malloc(40), *c = mm_malloc(10);
    assert((uintptr_t)a % 16 == 0 && (uintptr_t)b % 16 == 0);
    assert(b == a + 32 && c == b + 64);   /* 10 -> 32-byte block, 40 -> 64-byte block */
    strcpy(a, "hello");
    printf("after 3 mallocs:   "); mm_dump();
    mm_free(b);
    printf("free the middle:   "); mm_dump();
    char *d = mm_malloc(8);               /* first fit: the 64-byte hole comes first; split it */
    assert(d == b);
    printf("malloc(8):         "); mm_dump();
    mm_free(d); mm_free(a);
    printf("free a and d:      "); mm_dump();      /* a, d and the split-off rest merge */
    mm_free(c);
    printf("free c:            "); mm_dump();      /* back to one block */
    assert(mm_check() == 0);

    mm_init(BEST_FIT);                    /* holes of 96 and 48: who gets a 30-byte request? */
    char *x = mm_malloc(80), *g1 = mm_malloc(8), *y = mm_malloc(30), *g2 = mm_malloc(8);
    (void)g1; (void)g2;
    mm_free(x); mm_free(y);
    printf("two holes:         "); mm_dump();
    char *z = mm_malloc(30);
    printf("best fit takes y's hole: %s\n", z == y ? "yes" : "no");
    assert(z == y && mm_check() == 0);
    printf("all checks passed\n");
}

static void frag(int policy, const char *name, uint32_t seed) {
    mm_init(policy);
    rng = seed;
    void *slot[64] = {0};
    size_t len[64] = {0}, live = 0, peak = 0;
    int fails = 0;
    for (int i = 0; i < 20000; i++) {
        int s = (int)(next() % 64);
        if (slot[s]) { mm_free(slot[s]); live -= len[s]; slot[s] = NULL; continue; }
        size_t n = next() % 8 == 0 ? 256 + next() % 1792 : 8 + next() % 120;   /* mostly small */
        slot[s] = mm_malloc(n);
        if (slot[s] == NULL) { fails++; continue; }
        len[s] = n; live += n;
        if (live > peak) peak = live;
    }
    printf("  %-9s peak live %6zu B, high water %6zu B, overhead x%.2f, failed %d, check %d\n",
           name, peak, mm_high_water(), (double)mm_high_water() / peak, fails, mm_check());
}

int main(int argc, char **argv) {
    const char *mode = argc > 1 ? argv[1] : "test";
    if (strcmp(mode, "test") == 0) test();
    if (strcmp(mode, "frag") == 0)
        for (uint32_t seed = 1; seed <= 5; seed++) {
            printf("seed %u\n", seed);
            frag(FIRST_FIT, "first fit", seed);
            frag(BEST_FIT, "best fit", seed);
        }
    if (strcmp(mode, "overflow") == 0) { mm_init(FIRST_FIT); char *p = mm_malloc(24); p[24] = 'x'; }
    if (strcmp(mode, "uaf") == 0) { mm_init(FIRST_FIT); char *p = mm_malloc(24); mm_free(p); p[0] = 'x'; }
    return 0;
}
