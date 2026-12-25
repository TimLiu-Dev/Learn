// Lesson 10: a small Looper (epoll + eventfd), and the edge-triggered trap.
#define _GNU_SOURCE
#include <fcntl.h>
#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <sys/epoll.h>
#include <sys/eventfd.h>
#include <unistd.h>

static int wake_fd;

static void *background(void *arg) {
  (void)arg;
  sleep(1);
  uint64_t one = 1; // this is what Handler.post() does in the end
  if (write(wake_fd, &one, sizeof one) < 0) perror("write");
  return NULL;
}

static void try_mode(const char *name, uint32_t flags) {
  int p[2];
  char buf[256];
  if (pipe2(p, O_NONBLOCK) < 0) return;
  int ep = epoll_create1(EPOLL_CLOEXEC);
  struct epoll_event ev = { .events = EPOLLIN | flags, .data.fd = p[0] };
  epoll_ctl(ep, EPOLL_CTL_ADD, p[0], &ev);
  char data[1000] = {0};
  if (write(p[1], data, sizeof data) < 0) perror("write");
  epoll_wait(ep, &ev, 1, 1000);
  ssize_t n = read(p[0], buf, sizeof buf); // reads only 256 of 1000 bytes
  int again = epoll_wait(ep, &ev, 1, 500);
  printf("%-16s read %zd bytes, second epoll_wait: %s\n", name, n, again ? "woke up" : "TIMEOUT, 744 bytes are stuck");
}

int main(void) {
  wake_fd = eventfd(0, EFD_NONBLOCK | EFD_CLOEXEC);
  int ep = epoll_create1(EPOLL_CLOEXEC);
  struct epoll_event ev = { .events = EPOLLIN, .data.fd = wake_fd };
  epoll_ctl(ep, EPOLL_CTL_ADD, wake_fd, &ev);
  pthread_t t;
  pthread_create(&t, NULL, background, NULL);
  printf("looper: sleeping, 0%% CPU\n");
  epoll_wait(ep, &ev, 1, -1);
  printf("looper: somebody posted a message\n");
  pthread_join(t, NULL);

  try_mode("level-triggered", 0);
  try_mode("edge-triggered", EPOLLET);
  return 0;
}
