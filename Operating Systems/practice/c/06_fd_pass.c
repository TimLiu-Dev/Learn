// Lesson 06: share 16 MB with another process by sending one file descriptor.
#define _GNU_SOURCE
#include <stdio.h>
#include <string.h>
#include <sys/mman.h>
#include <sys/socket.h>
#include <sys/wait.h>
#include <unistd.h>

enum { SIZE = 16 << 20 };

static void send_fd(int sock, int fd) {
  char byte = 'F';
  struct iovec io = { &byte, 1 };
  union { char buf[CMSG_SPACE(sizeof(int))]; struct cmsghdr align; } u = {0};
  struct msghdr m = { .msg_iov = &io, .msg_iovlen = 1, .msg_control = u.buf, .msg_controllen = sizeof u.buf };
  struct cmsghdr *c = CMSG_FIRSTHDR(&m);
  c->cmsg_level = SOL_SOCKET;
  c->cmsg_type = SCM_RIGHTS;
  c->cmsg_len = CMSG_LEN(sizeof fd);
  memcpy(CMSG_DATA(c), &fd, sizeof fd);
  if (sendmsg(sock, &m, 0) < 0) perror("sendmsg");
}

static int recv_fd(int sock) {
  char byte;
  struct iovec io = { &byte, 1 };
  union { char buf[CMSG_SPACE(sizeof(int))]; struct cmsghdr align; } u = {0};
  struct msghdr m = { .msg_iov = &io, .msg_iovlen = 1, .msg_control = u.buf, .msg_controllen = sizeof u.buf };
  if (recvmsg(sock, &m, MSG_CMSG_CLOEXEC) < 0) { perror("recvmsg"); return -1; }
  int fd = -1;
  memcpy(&fd, CMSG_DATA(CMSG_FIRSTHDR(&m)), sizeof fd);
  return fd;
}

int main(void) {
  int sock[2];
  socketpair(AF_UNIX, SOCK_STREAM, 0, sock);

  if (fork() == 0) { // the receiver, like SurfaceFlinger
    int fd = recv_fd(sock[1]);
    const char *frame = mmap(NULL, SIZE, PROT_READ, MAP_SHARED, fd, 0);
    printf("receiver: fd %d, last byte is '%c', nothing was copied\n", fd, frame[SIZE - 1]);
    fflush(stdout);
    _exit(0);
  }

  int fd = memfd_create("frame", MFD_CLOEXEC); // the sender, like your app
  if (ftruncate(fd, SIZE) < 0) return 1;
  char *frame = mmap(NULL, SIZE, PROT_READ | PROT_WRITE, MAP_SHARED, fd, 0);
  memset(frame, 'x', SIZE);
  printf("sender: fd %d, 16 MB written, sending 1 byte and the descriptor\n", fd);
  fflush(stdout);
  send_fd(sock[0], fd);
  wait(NULL);
  return 0;
}
