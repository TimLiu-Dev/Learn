/* A heap allocator over one static arena: an implicit free list with boundary tags.
   Block = 8-byte header | payload | 8-byte footer. Header and footer both hold size | allocated-bit.
   Block sizes are multiples of 16 and blocks start 8 bytes past a 16-byte boundary,
   so every payload is 16-byte aligned, as macOS malloc's are. */
#include "mm.h"
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <sanitizer/asan_interface.h>    /* the poison macros do nothing without -fsanitize=address */

#define NO_ASAN __attribute__((no_sanitize("address")))   /* the allocator may touch poisoned bytes */
#define WORD 8
#define MIN_BLOCK 32                    /* header + 16-byte payload + footer */
#define ARENA (1 << 17)

static _Alignas(16) unsigned char arena[ARENA];
static unsigned char *const lo = arena + WORD;            /* first block's header */
static unsigned char *const hi = arena + ARENA - WORD;    /* one past the last block */
static int policy;
static unsigned char *high_water;

NO_ASAN static size_t size_of(unsigned char *b) { return *(size_t *)b & ~(size_t)1; }
NO_ASAN static int    is_used(unsigned char *b) { return (int)(*(size_t *)b & 1); }
NO_ASAN static void   mark(unsigned char *b, size_t size, int used) {
    *(size_t *)b = size | (size_t)used;                    /* header */
    *(size_t *)(b + size - WORD) = size | (size_t)used;    /* footer: the boundary tag */
}

NO_ASAN void mm_init(int p) {
    policy = p;
    high_water = lo;
    mark(lo, (size_t)(hi - lo), 0);                        /* one big free block */
    ASAN_POISON_MEMORY_REGION(arena, ARENA);               /* nothing is the program's yet */
}

NO_ASAN static unsigned char *find(size_t need) {
    unsigned char *best = NULL;
    for (unsigned char *b = lo; b < hi; b += size_of(b)) { /* walk every block, used or free */
        if (is_used(b) || size_of(b) < need) continue;
        if (policy == FIRST_FIT) return b;
        if (best == NULL || size_of(b) < size_of(best)) best = b;
    }
    return best;
}

NO_ASAN void *mm_malloc(size_t n) {
    if (n == 0 || n > ARENA) return NULL;
    size_t need = (n + 2 * WORD + 15) & ~(size_t)15;       /* add header and footer, round up to 16 */
    unsigned char *b = find(need);
    if (b == NULL) return NULL;
    size_t have = size_of(b);
    if (have - need >= MIN_BLOCK) {                        /* split: the rest stays free */
        mark(b, need, 1);
        mark(b + need, have - need, 0);
    } else {
        mark(b, have, 1);                                  /* too small to split: keep the slack */
    }
    if (b + size_of(b) > high_water) high_water = b + size_of(b);
    ASAN_UNPOISON_MEMORY_REGION(b + WORD, n);              /* exactly n bytes are the caller's */
    return b + WORD;
}

NO_ASAN void mm_free(void *p) {
    if (p == NULL) return;
    unsigned char *b = (unsigned char *)p - WORD;
    if (b < lo || b >= hi || !is_used(b)) {
        fprintf(stderr, "mm_free(%p): not an allocated block\n", p);
        abort();
    }
    size_t size = size_of(b);
    unsigned char *next = b + size;
    if (next < hi && !is_used(next)) size += size_of(next);              /* coalesce right */
    if (b > lo && !is_used(b - WORD)) {                                   /* left neighbour's footer */
        b -= size_of(b - WORD);                                           /* coalesce left */
        size += size_of(b);
    }
    mark(b, size, 0);
    ASAN_POISON_MEMORY_REGION(b, size);
}

NO_ASAN int mm_check(void) {
    int bad = 0, prev_free = 0;
    unsigned char *b = lo;
    while (b < hi) {
        size_t s = size_of(b);
        if (s < MIN_BLOCK || s % 16 != 0 || b + s > hi) { printf("  bad size %zu at %td\n", s, b - lo); return bad + 1; }
        if (*(size_t *)b != *(size_t *)(b + s - WORD)) { printf("  header != footer at %td\n", b - lo); bad++; }
        if (!is_used(b) && prev_free) { printf("  two free blocks in a row at %td\n", b - lo); bad++; }
        prev_free = !is_used(b);
        b += s;
    }
    if (b != hi) { printf("  walk ended at %td, not at the end\n", b - lo); bad++; }
    return bad;
}

NO_ASAN void mm_dump(void) {
    for (unsigned char *b = lo; b < hi; b += size_of(b))
        printf("[%c %zu]", is_used(b) ? 'A' : 'F', size_of(b));
    printf("\n");
}

NO_ASAN int mm_in_use(void) {
    int n = 0;
    for (unsigned char *b = lo; b < hi; b += size_of(b)) n += is_used(b);
    return n;
}

size_t mm_high_water(void) { return (size_t)(high_water - lo); }
