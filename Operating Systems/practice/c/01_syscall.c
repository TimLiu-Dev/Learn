// Lesson 01: make a syscall without libc, then compare a trap with the vDSO.
#define _GNU_SOURCE
#include <stdint.h>
#include <stdio.h>
#include <sys/syscall.h>
#include <time.h>
#include <unistd.h>

#if !defined(__linux__) || !defined(__aarch64__)
#error "Run this in the ARM64 Linux VM"
#endif

static long raw_syscall3(long nr, long a, long b, long c) {
  register long x8 __asm__("x8") = nr;
  register long x0 __asm__("x0") = a;
  register long x1 __asm__("x1") = b;
  register long x2 __asm__("x2") = c;
  __asm__ volatile("svc #0" : "+r"(x0) : "r"(x8), "r"(x1), "r"(x2) : "memory", "cc");
  return x0;
}

static double ns_per_call(struct timespec a, struct timespec b, int n) {
  return ((double)(b.tv_sec - a.tv_sec) * 1e9 + (double)(b.tv_nsec - a.tv_nsec)) / n;
}

int main(void) {
  const char msg[] = "hello from svc #0\n";
  long ret = raw_syscall3(SYS_write, 1, (long)msg, sizeof msg - 1);
  printf("write returned %ld\n", ret);

  ret = raw_syscall3(SYS_write, 1, (long)0xFFFF800010000000UL, 64);
  printf("write from a kernel address returned %ld (-14 is -EFAULT)\n", ret);

  enum { N = 1000000 };
  struct timespec a, b, tmp;
  clock_gettime(CLOCK_MONOTONIC, &a);
  for (int i = 0; i < N; i++) raw_syscall3(SYS_getppid, 0, 0, 0);
  clock_gettime(CLOCK_MONOTONIC, &b);
  printf("getppid()       : %6.1f ns (a real trap)\n", ns_per_call(a, b, N));

  clock_gettime(CLOCK_MONOTONIC, &a);
  for (int i = 0; i < N; i++) clock_gettime(CLOCK_MONOTONIC, &tmp);
  clock_gettime(CLOCK_MONOTONIC, &b);
  printf("clock_gettime() : %6.1f ns (vDSO, no trap)\n", ns_per_call(a, b, N));
  return 0;
}
