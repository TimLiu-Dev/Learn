// Lesson 02: Copy-on-Write you can count, then a zombie you can see.
#define _GNU_SOURCE
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/mman.h>
#include <sys/wait.h>
#include <unistd.h>

// Memory that belongs to this process alone, in MB
static long private_mb(void) {
  char line[128];
  long kb = 0, total = 0;
  FILE *f = fopen("/proc/self/smaps_rollup", "r");
  while (fgets(line, sizeof line, f))
    if (sscanf(line, "Private_%*[^:]: %ld kB", &kb) == 1) total += kb;
  fclose(f);
  return total / 1024;
}

int main(void) {
  const size_t size = 64UL << 20; // 64 MB
  const long page = sysconf(_SC_PAGESIZE);
  char *mem = mmap(NULL, size, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
  memset(mem, 1, size);
  printf("parent: %ld MB private before fork\n", private_mb());
  fflush(stdout);

  pid_t pid = fork();
  if (pid == 0) {
    printf("child : %ld MB private after fork, nothing was copied\n", private_mb());
    volatile long sum = 0;
    for (size_t i = 0; i < size; i += (size_t)page) sum += mem[i];
    printf("child : %ld MB private after reading everything\n", private_mb());
    for (size_t i = 0; i < size; i += (size_t)page) mem[i] = 2;
    printf("child : %ld MB private after writing one byte per page\n", private_mb());
    fflush(stdout);
    _exit(7);
  }

  sleep(1); // the child is dead now, but nobody has read its exit code
  char cmd[64];
  snprintf(cmd, sizeof cmd, "ps -o pid,stat,comm -p %d", (int)pid);
  if (system(cmd) != 0) return 1;

  int status = 0;
  waitpid(pid, &status, 0);
  printf("parent: child exit code %d, my own copy still holds %d\n", WEXITSTATUS(status), mem[0]);
  return 0;
}
