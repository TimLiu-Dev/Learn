// Lesson 18: catch a stack overflow, the way debuggerd does.
// Usage: ./18_signals       (with an alternate stack)
//        ./18_signals none  (without one)
#define _GNU_SOURCE
#include <signal.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

static void on_segv(int sig, siginfo_t *info, void *ctx) {
  (void)sig; (void)info; (void)ctx;
  const char msg[] = "handler: caught SIGSEGV, writing a tombstone\n";
  ssize_t r = write(2, msg, sizeof msg - 1); // write() is async-signal-safe, printf() is not
  (void)r;
  _exit(3);
}

static int recurse(int n) {
  volatile char frame[4096];
  frame[0] = (char)n;
  return recurse(n + 1) + frame[0];
}

int main(int argc, char **argv) {
  if (argc < 2 || strcmp(argv[1], "none")) {
    stack_t alt = { .ss_sp = malloc(65536), .ss_size = 65536 };
    sigaltstack(&alt, NULL);
  }
  struct sigaction sa = { .sa_sigaction = on_segv, .sa_flags = SA_SIGINFO | SA_ONSTACK };
  sigaction(SIGSEGV, &sa, NULL);
  return recurse(0);
}
