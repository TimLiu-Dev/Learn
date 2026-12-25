// Lesson 05: a lock-free ring for one producer and one consumer.
// ThreadSanitizer checks it: change a release or acquire to relaxed and run again.
#include <pthread.h>
#include <stdatomic.h>
#include <stdint.h>
#include <stdio.h>

enum { SIZE = 1024, ITEMS = 2000000 };

static uint32_t buf[SIZE];
static _Alignas(128) _Atomic uint32_t head; // written by the producer
static _Alignas(128) _Atomic uint32_t tail; // written by the consumer

static void *producer(void *arg) {
  (void)arg;
  for (uint32_t i = 0; i < ITEMS; i++) {
    uint32_t h = atomic_load_explicit(&head, memory_order_relaxed);
    while (h - atomic_load_explicit(&tail, memory_order_acquire) == SIZE) {}
    buf[h % SIZE] = i;
    atomic_store_explicit(&head, h + 1, memory_order_release);
  }
  return NULL;
}

int main(void) {
  pthread_t t;
  pthread_create(&t, NULL, producer, NULL);
  uint32_t wrong = 0;
  for (uint32_t i = 0; i < ITEMS; i++) {
    uint32_t c = atomic_load_explicit(&tail, memory_order_relaxed);
    while (atomic_load_explicit(&head, memory_order_acquire) == c) {}
    if (buf[c % SIZE] != i) wrong++;
    atomic_store_explicit(&tail, c + 1, memory_order_release);
  }
  pthread_join(t, NULL);
  printf("%d items, %u wrong\n", ITEMS, wrong);
  return wrong != 0;
}
