#include <assert.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

/* A string builder. It owns buf, which always holds len chars plus a '\0'.
   Rules: sb_init once, sb_free once (or sb_take, which hands buf to the caller). */
typedef struct {
    char   *buf;
    size_t  len;       /* chars, not counting the '\0' */
    size_t  cap;       /* bytes allocated, including room for the '\0' */
} sb;

int sb_init(sb *s) {
    s->cap = 8;
    s->len = 0;
    s->buf = malloc(s->cap);
    if (s->buf == NULL) return -1;
    s->buf[0] = '\0';
    return 0;
}

int sb_append(sb *s, const char *t) {
    size_t n = strlen(t);
#ifdef SEEDED_BUG
    if (s->len + n > s->cap) {          /* forgets the byte for '\0' */
#else
    if (s->len + n + 1 > s->cap) {
#endif
        size_t cap = s->cap;
        while (s->len + n + 1 > cap) cap *= 2;
        char *bigger = realloc(s->buf, cap);
        if (bigger == NULL) return -1;  /* s is unchanged and still valid */
        s->buf = bigger;
        s->cap = cap;
    }
    memcpy(s->buf + s->len, t, n);
    s->len += n;
    s->buf[s->len] = '\0';
    return 0;
}

const char *sb_str(const sb *s) { return s->buf; }   /* borrowed: valid until the next append */

char *sb_take(sb *s) {                  /* ownership moves to the caller, who must free() it */
    char *out = s->buf;
    s->buf = NULL;
    s->len = s->cap = 0;
    return out;
}

void sb_free(sb *s) {
    free(s->buf);                       /* free(NULL) is allowed and does nothing */
    s->buf = NULL;                      /* so a second sb_free is harmless */
    s->len = s->cap = 0;
}

/* ---- test driver ---- */
static int tests = 0;
#define CHECK(cond) do { assert(cond); tests++; } while (0)

int main(void) {
    sb s;
    CHECK(sb_init(&s) == 0);
    CHECK(strcmp(sb_str(&s), "") == 0);

    CHECK(sb_append(&s, "12345678") == 0);           /* exactly fills 8 bytes: needs a grow for '\0' */
    CHECK(s.len == 8 && strcmp(sb_str(&s), "12345678") == 0);

    CHECK(sb_append(&s, "") == 0);                   /* empty append changes nothing */
    CHECK(s.len == 8);

    for (int i = 0; i < 100; i++) CHECK(sb_append(&s, "ab") == 0);
    CHECK(s.len == 208 && s.cap >= 209 && s.buf[208] == '\0');

    char *owned = sb_take(&s);                       /* now owned is ours, s is empty */
    CHECK(strncmp(owned, "12345678abab", 12) == 0);
    CHECK(s.buf == NULL);
    free(owned);

    sb_free(&s);                                     /* safe: buf is NULL */
    sb_free(&s);
    printf("all %d checks passed\n", tests);
    return 0;
}
