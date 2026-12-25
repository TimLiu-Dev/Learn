// Lesson 03: two busy threads on one CPU. How does the scheduler split it?
// Usage: ./03_share_cpu <nice value of thread B>
#define _GNU_SOURCE
#include <pthread.h>
#include <sched.h>
#include <stdio.h>
#include <stdlib.h>
#include <sys/resource.h>
#include <sys/syscall.h>
#include <time.h>
#include <unistd.h>

static volatile int stop;

struct worker { int nice; double cpu_seconds; };

static void *spin(void *arg) {
  struct worker *w = arg;
  cpu_set_t set;
  CPU_ZERO(&set);
  CPU_SET(0, &set);
  sched_setaffinity(0, sizeof set, &set); // both threads on CPU 0
  setpriority(PRIO_PROCESS, (id_t)syscall(SYS_gettid), w->nice);
  while (!stop) {}
  struct timespec t;
  clock_gettime(CLOCK_THREAD_CPUTIME_ID, &t);
  w->cpu_seconds = (double)t.tv_sec + (double)t.tv_nsec / 1e9;
  return NULL;
}

int main(int argc, char **argv) {
  struct worker a = { .nice = 0 }, b = { .nice = argc > 1 ? atoi(argv[1]) : 0 };
  pthread_t ta, tb;
  pthread_create(&ta, NULL, spin, &a);
  pthread_create(&tb, NULL, spin, &b);
  sleep(3);
  stop = 1;
  pthread_join(ta, NULL);
  pthread_join(tb, NULL);
  double total = a.cpu_seconds + b.cpu_seconds;
  printf("A (nice %2d): %4.1f%%\nB (nice %2d): %4.1f%%\n", a.nice, 100 * a.cpu_seconds / total,
         b.nice, 100 * b.cpu_seconds / total);
  return 0;
}
