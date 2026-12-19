#include <assert.h>
#include <stdio.h>
#include <stdlib.h>

/* A growable array of ints, like L16's MyArrayList.
   Ownership: whoever calls vec_new owns the vec and must call vec_free exactly once. */
typedef struct {
    int    *data;      /* owned: malloc'd here, freed in vec_free */
    size_t  size;
    size_t  capacity;
} vec;

vec *vec_new(void) {
    vec *v = malloc(sizeof *v);
    if (v == NULL) return NULL;
    v->size = 0;
    v->capacity = 4;
    v->data = malloc(v->capacity * sizeof *v->data);
    if (v->data == NULL) { free(v); return NULL; }
    return v;
}

int vec_push(vec *v, int x) {             /* returns 0 on success, -1 if out of memory */
    if (v->size == v->capacity) {
        size_t cap = v->capacity * 2;
        int *bigger = realloc(v->data, cap * sizeof *bigger);
        if (bigger == NULL) return -1;    /* v->data is still valid and still ours */
        v->data = bigger;                 /* the old block may have been freed: never use it again */
        v->capacity = cap;
    }
    v->data[v->size++] = x;
    return 0;
}

int vec_get(const vec *v, size_t i) {
    assert(i < v->size);                  /* C won't check for you */
    return v->data[i];
}

void vec_free(vec *v) {
    if (v == NULL) return;
    free(v->data);                        /* free what it owns first... */
    free(v);                              /* ...then the struct itself */
}

int main(void) {
    vec *v = vec_new();
    int *first = NULL;
    for (int i = 0; i < 10; i++) {
        vec_push(v, i * i);
        if (i == 0) first = v->data;
        if (v->data != first) { printf("moved after push #%d (capacity now %zu)\n", i + 1, v->capacity); first = v->data; }
    }
    printf("size %zu, capacity %zu, v[9] = %d\n", v->size, v->capacity, vec_get(v, 9));
    vec_free(v);
    return 0;
}
