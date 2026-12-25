// Lesson 09: use N megabytes and keep touching them. Usage: ./09_eat_memory 300
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include <unistd.h>

int main(int argc, char **argv) {
  size_t mb = argc > 1 ? (size_t)atoi(argv[1]) : 100, size = mb << 20;
  long page = sysconf(_SC_PAGESIZE);
  char *m = malloc(size);
  for (size_t i = 0; i < size; i++) m[i] = (char)(i * 31 >> 7); // not all zero, so it is real work to compress
  printf("%zu MB filled\n", mb);
  fflush(stdout);
  time_t end = time(NULL) + 15;
  long rounds = 0;
  while (time(NULL) < end) {
    for (size_t i = 0; i < size; i += (size_t)page) m[i]++;
    rounds++;
  }
  printf("%ld rounds over all pages in 15 seconds\n", rounds);
  return 0;
}
