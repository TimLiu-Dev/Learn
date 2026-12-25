// Lesson 11: replace a file so that a power loss leaves the old or the new one.
// Prints what write() and fsync() cost on your disk.
#define _GNU_SOURCE
#include <fcntl.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include <unistd.h>

static double now(void) {
  struct timespec t;
  clock_gettime(CLOCK_MONOTONIC, &t);
  return (double)t.tv_sec * 1e6 + (double)t.tv_nsec / 1e3; // microseconds
}

static int cmp(const void *a, const void *b) {
  double x = *(const double *)a, y = *(const double *)b;
  return (x > y) - (x < y);
}

static int replace_file(int dir, const char *name, const char *data, size_t len) {
  int fd = openat(dir, "tmp", O_WRONLY | O_CREAT | O_TRUNC | O_CLOEXEC, 0644);
  if (fd < 0) return -1;
  if (write(fd, data, len) != (ssize_t)len || fsync(fd) < 0) { close(fd); return -1; } // 1. the data
  close(fd);
  if (renameat(dir, "tmp", dir, name) < 0) return -1;                                  // 2. the switch
  return fsync(dir);                                                                   // 3. the new name
}

int main(void) {
  enum { N = 200 };
  double w[N], s[N];
  char block[4096];
  memset(block, 'a', sizeof block);
  int fd = open("durable.tmp", O_WRONLY | O_CREAT | O_TRUNC, 0644);
  for (int i = 0; i < N; i++) {
    double t0 = now();
    if (write(fd, block, sizeof block) < 0) return 1;
    double t1 = now();
    fsync(fd);
    w[i] = t1 - t0;
    s[i] = now() - t1;
  }
  close(fd);
  unlink("durable.tmp");
  qsort(w, N, sizeof *w, cmp);
  qsort(s, N, sizeof *s, cmp);
  printf("write 4 KB : p50 %7.1f us   p99 %7.1f us\n", w[N / 2], w[N * 99 / 100]);
  printf("fsync      : p50 %7.1f us   p99 %7.1f us\n", s[N / 2], s[N * 99 / 100]);

  int dir = open(".", O_RDONLY | O_DIRECTORY);
  int r = replace_file(dir, "settings.json", "{\"theme\":\"dark\"}\n", 17);
  printf("replace_file returned %d\n", r);
  return r;
}
