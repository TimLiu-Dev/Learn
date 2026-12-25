// Lesson 04: a lost update, a futex mutex, and false sharing.
#define _GNU_SOURCE
#include <linux/futex.h>
#include <pthread.h>
#include <stdatomic.h>
#include <stdint.h>
#include <stdio.h>
#include <sys/syscall.h>
#include <time.h>
#include <unistd.h>

enum { N = 2000000, THREADS = 4 };

// 0 = unlocked, 1 = locked, 2 = locked and somebody may be sleeping
static _Atomic uint32_t lock_word;

static void lock(void) {
  uint32_t c = 0;
  if (atomic_compare_exchange_strong(&lock_word, &c, 1)) return;
  if (c != 2) c = atomic_exchange(&lock_word, 2);
  while (c != 0) {
    syscall(SYS_futex, &lock_word, FUTEX_WAIT_PRIVATE, 2, NULL, NULL, 0);
    c = atomic_exchange(&lock_word, 2);
  }
}

static void unlock(void) {
  if (atomic_exchange(&lock_word, 0) == 2)
    syscall(SYS_futex, &lock_word, FUTEX_WAKE_PRIVATE, 1, NULL, NULL, 0);
}

static volatile long racy, guarded;

static void *without_lock(void *arg) { (void)arg; for (int i = 0; i < N; i++) racy++; return NULL; }
static void *with_lock(void *arg) {
  (void)arg;
  for (int i = 0; i < N; i++) { lock(); guarded++; unlock(); }
  return NULL;
}

static struct { _Alignas(256) _Atomic long a; _Atomic long b; } same_line;
static struct { _Alignas(256) _Atomic long a; _Alignas(256) _Atomic long b; } own_line;

static void *bump(void *p) {
  for (int i = 0; i < 20 * N; i++) atomic_fetch_add_explicit((_Atomic long *)p, 1, memory_order_relaxed);
  return NULL;
}

static double run(void *(*fn)(void *), int n, void *args[]) {
  pthread_t t[THREADS];
  struct timespec a, b;
  clock_gettime(CLOCK_MONOTONIC, &a);
  for (int i = 0; i < n; i++) pthread_create(&t[i], NULL, fn, args ? args[i] : NULL);
  for (int i = 0; i < n; i++) pthread_join(t[i], NULL);
  clock_gettime(CLOCK_MONOTONIC, &b);
  return (double)(b.tv_sec - a.tv_sec) + (double)(b.tv_nsec - a.tv_nsec) / 1e9;
}

int main(void) {
  run(without_lock, THREADS, NULL);
  printf("without lock : %ld of %d\n", racy, N * THREADS);
  double t = run(with_lock, THREADS, NULL);
  printf("futex mutex  : %ld of %d in %.2f s\n", guarded, N * THREADS, t);

  printf("two counters on one cache line   : %.2f s\n",
         run(bump, 2, (void *[]){ &same_line.a, &same_line.b }));
  printf("two counters on their own lines  : %.2f s\n",
         run(bump, 2, (void *[]){ &own_line.a, &own_line.b }));
  return 0;
}
