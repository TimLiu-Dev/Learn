// Lesson 13: a tiny container: own PIDs, own mounts, and a syscall filter.
// Run it with sudo: sudo ./13_sandbox /bin/sh
#define _GNU_SOURCE
#include <errno.h>
#include <linux/audit.h>
#include <linux/filter.h>
#include <linux/seccomp.h>
#include <sched.h>
#include <stddef.h>
#include <stdio.h>
#include <sys/mount.h>
#include <sys/prctl.h>
#include <sys/syscall.h>
#include <sys/wait.h>
#include <unistd.h>

#ifndef __aarch64__
#error "This filter is written for ARM64"
#endif

static int block_mkdir(void) {
  struct sock_filter f[] = {
    BPF_STMT(BPF_LD | BPF_W | BPF_ABS, offsetof(struct seccomp_data, arch)),
    BPF_JUMP(BPF_JMP | BPF_JEQ | BPF_K, AUDIT_ARCH_AARCH64, 1, 0),
    BPF_STMT(BPF_RET | BPF_K, SECCOMP_RET_KILL_PROCESS),
    BPF_STMT(BPF_LD | BPF_W | BPF_ABS, offsetof(struct seccomp_data, nr)),
    BPF_JUMP(BPF_JMP | BPF_JEQ | BPF_K, __NR_mkdirat, 0, 1),
    BPF_STMT(BPF_RET | BPF_K, SECCOMP_RET_ERRNO | EPERM),
    BPF_STMT(BPF_RET | BPF_K, SECCOMP_RET_ALLOW),
  };
  struct sock_fprog prog = { sizeof f / sizeof *f, f };
  if (prctl(PR_SET_NO_NEW_PRIVS, 1, 0, 0, 0)) return -1;
  return prctl(PR_SET_SECCOMP, SECCOMP_MODE_FILTER, &prog);
}

int main(int argc, char **argv) {
  if (argc < 2) { fprintf(stderr, "usage: sudo %s program [args]\n", argv[0]); return 1; }
  if (unshare(CLONE_NEWPID | CLONE_NEWNS | CLONE_NEWUTS)) { perror("unshare (sudo?)"); return 1; }
  pid_t pid = fork(); // the first child is PID 1 in the new namespace
  if (pid == 0) {
    mount(NULL, "/", NULL, MS_REC | MS_PRIVATE, NULL); // keep our mounts out of the host
    mount("proc", "/proc", "proc", 0, NULL);           // so ps shows only our PIDs
    if (sethostname("sandbox", 7) || block_mkdir()) { perror("setup"); _exit(1); }
    execvp(argv[1], argv + 1);
    perror("execvp");
    _exit(1);
  }
  int status = 0;
  waitpid(pid, &status, 0);
  return WEXITSTATUS(status);
}
