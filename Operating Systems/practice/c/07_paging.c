// Lesson 07: memory is given out on the first touch, and the TLB has a limit.
#define _GNU_SOURCE
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <stdlib.h>
#include <sys/mman.h>
#include <time.h>
#include <unistd.h>

static void print_rss(const char *when) {
  char line[128];
  FILE *f = fopen("/proc/self/status", "r");
  while (fgets(line, sizeof line, f))
    if (!strncmp(line, "VmSize", 6) || !strncmp(line, "VmRSS", 5)) printf("%-16s %s", when, line);
  fclose(f);
}

// A different cache line in each page, so that the TLB is the limit and not the cache.
static size_t line_offset(size_t page_index, size_t page) {
  return (page_index * 2654435761u >> 7) % (page / 128) * 128;
}

// Follow a random chain that touches one cache line per page.
static double ns_per_access(size_t pages, size_t page, int huge) {
  size_t bytes = pages * page;
  char *m = mmap(NULL, bytes + (2UL << 20), PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
  char *base = (char *)(((uintptr_t)m + (2UL << 20) - 1) & ~((2UL << 20) - 1));
  madvise(base, bytes, huge ? MADV_HUGEPAGE : MADV_NOHUGEPAGE);
  memset(base, 0, bytes);
  size_t *order = malloc(pages * sizeof *order);
  for (size_t i = 0; i < pages; i++) order[i] = i;
  for (size_t i = pages - 1; i > 0; i--) { size_t j = (size_t)rand() % i, t = order[i]; order[i] = order[j]; order[j] = t; }
  for (size_t i = 0; i < pages; i++) {
    size_t from = order[i], to = order[(i + 1) % pages];
    *(void **)(base + from * page + line_offset(from, page)) = base + to * page + line_offset(to, page);
  }
  void **p = (void **)(base + order[0] * page + line_offset(order[0], page));
  struct timespec a, b;
  enum { N = 5000000 };
  clock_gettime(CLOCK_MONOTONIC, &a);
  for (int i = 0; i < N; i++) p = *p;
  clock_gettime(CLOCK_MONOTONIC, &b);
  __asm__ volatile("" : : "r"(p));
  free(order);
  munmap(m, bytes + (2UL << 20));
  return ((double)(b.tv_sec - a.tv_sec) * 1e9 + (double)(b.tv_nsec - a.tv_nsec)) / N;
}

int main(void) {
  size_t page = (size_t)sysconf(_SC_PAGESIZE), size = 256UL << 20;
  print_rss("start");
  char *m = mmap(NULL, size, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
  print_rss("after mmap");
  for (size_t i = 0; i < size / 2; i += page) m[i] = 1;
  print_rss("half touched");
  munmap(m, size);

  printf("\npage size %zu\n%8s %14s %14s\n", page, "pages", "small pages", "huge pages");
  for (size_t pages = 512; pages <= 32768; pages *= 4)
    printf("%8zu %11.1f ns %11.1f ns\n", pages, ns_per_access(pages, page, 0), ns_per_access(pages, page, 1));
  return 0;
}
