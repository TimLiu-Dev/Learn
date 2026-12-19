/* msh2: msh with every parse structure on your own allocator (mm.c), background jobs (&)
   and a heap builtin. Build: clang -std=c17 -Wall -Wextra -g -fsanitize=address -I../c -o msh2 msh2.c ../c/mm.c */
#include "mm.h"
#include <errno.h>
#include <fcntl.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/wait.h>
#include <unistd.h>

#define MAX_WORDS 64
#define MAX_STAGES 8

typedef struct { char *argv[MAX_WORDS]; char *in, *out; } stage;
typedef struct { stage *st; int n, background; } job;     /* everything in here is mm_malloc'd */

static char *mm_strdup(const char *s) {
    size_t n = strlen(s) + 1;
    char *copy = mm_malloc(n);
    if (copy) memcpy(copy, s, n);
    return copy;
}

static void job_free(job *j) {                            /* owner: whoever called parse */
    for (int i = 0; i < MAX_STAGES; i++) {
        for (int k = 0; j->st[i].argv[k]; k++) mm_free(j->st[i].argv[k]);
        mm_free(j->st[i].in);
        mm_free(j->st[i].out);
    }
    mm_free(j->st);
}

static int parse(char *line, job *j) {                    /* stages, 0 for empty, -1 on error */
    int n = 0, argc = 0;
    j->st = mm_malloc(sizeof(stage) * MAX_STAGES);
    memset(j->st, 0, sizeof(stage) * MAX_STAGES);
    j->background = 0;
    for (char *w = strtok(line, " \t\n"); w; w = strtok(NULL, " \t\n")) {
        if (strcmp(w, "&") == 0) { j->background = 1; break; }   /* & ends the command */
        if (strcmp(w, "|") == 0) {
            if (argc == 0 || n + 1 == MAX_STAGES) return -1;
            n++; argc = 0;
        } else if (strcmp(w, "<") == 0 || strcmp(w, ">") == 0) {
            char *file = strtok(NULL, " \t\n");
            if (file == NULL) return -1;
            char **slot = *w == '<' ? &j->st[n].in : &j->st[n].out;
#ifndef SEEDED_LEAK
            mm_free(*slot);                               /* "< a < b": the last one wins */
#endif
            *slot = mm_strdup(file);
        } else if (argc < MAX_WORDS - 1) {
            j->st[n].argv[argc++] = mm_strdup(w);
        }
    }
    if (argc == 0) return n == 0 ? 0 : -1;
    return j->n = n + 1;
}

static void child(stage *s, int in, int out) {
    signal(SIGINT, SIG_DFL);
    if (in != STDIN_FILENO)  { dup2(in, STDIN_FILENO);  close(in); }
    if (out != STDOUT_FILENO) { dup2(out, STDOUT_FILENO); close(out); }
    if (s->in)  { int fd = open(s->in, O_RDONLY);  if (fd < 0) { perror(s->in); _exit(1); } dup2(fd, 0); close(fd); }
    if (s->out) { int fd = open(s->out, O_WRONLY | O_CREAT | O_TRUNC, 0644); if (fd < 0) { perror(s->out); _exit(1); } dup2(fd, 1); close(fd); }
    execvp(s->argv[0], s->argv);
    fprintf(stderr, "msh: %s: %s\n", s->argv[0], strerror(errno));
    _exit(127);
}

static void run(job *j) {
    pid_t pids[MAX_STAGES];
    int in = STDIN_FILENO;
    for (int i = 0; i < j->n; i++) {
        int fds[2] = {-1, STDOUT_FILENO};
        if (i < j->n - 1 && pipe(fds) < 0) { perror("pipe"); return; }
        pids[i] = fork();
        if (pids[i] == 0) { if (fds[0] >= 0) close(fds[0]); child(&j->st[i], in, fds[1]); }
        if (in != STDIN_FILENO) close(in);
        if (fds[1] != STDOUT_FILENO) close(fds[1]);
        in = fds[0];
    }
    if (j->background) { printf("[background pipeline of %d]\n", j->n); return; }   /* reaped later */
    for (int i = 0; i < j->n; i++) {
        int status;
        waitpid(pids[i], &status, 0);
        if (i < j->n - 1) continue;
        if (WIFEXITED(status) && WEXITSTATUS(status) != 0) printf("[exit %d]\n", WEXITSTATUS(status));
        if (WIFSIGNALED(status)) printf("[killed by signal %d]\n", WTERMSIG(status));
    }
}

static void reap(void) {                                  /* collect finished background children */
    int status;
    while (waitpid(-1, &status, WNOHANG) > 0) printf("[background job done]\n");
}

int main(void) {
    char line[1024];
    mm_init(FIRST_FIT);
    signal(SIGINT, SIG_IGN);
    int interactive = isatty(STDIN_FILENO);
    for (;;) {
        reap();
        if (mm_check() != 0) { fprintf(stderr, "msh: heap corrupted\n"); return 1; }
        if (interactive) { printf("msh> "); fflush(stdout); }
        if (fgets(line, sizeof line, stdin) == NULL) break;
        if (!interactive) { printf("msh> %s", line); fflush(stdout); }
        job j;
        int n = parse(line, &j);
        if (n < 0) fprintf(stderr, "msh: syntax error\n");
        else if (n > 0 && strcmp(j.st[0].argv[0], "exit") == 0) { job_free(&j); break; }
        else if (n > 0 && strcmp(j.st[0].argv[0], "heap") == 0) { mm_dump(); printf("blocks in use: %d\n", mm_in_use()); }
        else if (n > 0 && strcmp(j.st[0].argv[0], "cd") == 0) {
            if (chdir(j.st[0].argv[1] ? j.st[0].argv[1] : getenv("HOME")) < 0) perror("cd");
        } else if (n > 0) { fflush(stdout); run(&j); }
        job_free(&j);                                     /* every path frees the job exactly once */
    }
    while (wait(NULL) > 0) {}                             /* don't leave background children behind */
    printf("bye: %d blocks in use, heap check %d\n", mm_in_use(), mm_check());
    return 0;
}
