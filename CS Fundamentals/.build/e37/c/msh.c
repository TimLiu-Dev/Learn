/* msh: a mini Unix shell. Pipelines (|), redirection (< >), cd and exit, and Ctrl-C handled
   like a real shell: it kills the running command, not the shell.
   Words are separated by spaces; | < > must be separate words. No quotes, no globs, no $vars. */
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

static int parse(char *line, stage *st) {            /* returns the number of stages, -1 on error */
    int n = 0, argc = 0;
    memset(st, 0, sizeof(stage) * MAX_STAGES);
    for (char *w = strtok(line, " \t\n"); w; w = strtok(NULL, " \t\n")) {
        if (strcmp(w, "|") == 0) {
            if (argc == 0 || n + 1 == MAX_STAGES) return -1;
            n++; argc = 0;
        } else if (strcmp(w, "<") == 0 || strcmp(w, ">") == 0) {
            char *file = strtok(NULL, " \t\n");
            if (file == NULL) return -1;
            if (*w == '<') st[n].in = file; else st[n].out = file;
        } else if (argc < MAX_WORDS - 1) {
            st[n].argv[argc++] = w;
        }
    }
    if (argc == 0) return n == 0 ? 0 : -1;            /* empty line is fine; "ls |" is not */
    return n + 1;
}

static void child(stage *s, int in, int out) {        /* runs in the forked child; never returns */
#ifndef FORGET_RESET
    signal(SIGINT, SIG_DFL);                          /* exec keeps SIG_IGN, so undo it */
#endif
    if (in != STDIN_FILENO)  { dup2(in, STDIN_FILENO);  close(in); }
    if (out != STDOUT_FILENO) { dup2(out, STDOUT_FILENO); close(out); }
    if (s->in)  { int fd = open(s->in, O_RDONLY);  if (fd < 0) { perror(s->in); _exit(1); } dup2(fd, 0); close(fd); }
    if (s->out) { int fd = open(s->out, O_WRONLY | O_CREAT | O_TRUNC, 0644); if (fd < 0) { perror(s->out); _exit(1); } dup2(fd, 1); close(fd); }
    execvp(s->argv[0], s->argv);                      /* only returns on failure */
    fprintf(stderr, "msh: %s: %s\n", s->argv[0], strerror(errno));
    _exit(127);
}

static void run(stage *st, int n) {
    pid_t pids[MAX_STAGES];
    int in = STDIN_FILENO;
    for (int i = 0; i < n; i++) {
        int fds[2] = {-1, STDOUT_FILENO};
        if (i < n - 1 && pipe(fds) < 0) { perror("pipe"); return; }
        pids[i] = fork();
        if (pids[i] == 0) { if (fds[0] >= 0) close(fds[0]); child(&st[i], in, fds[1]); }
        if (in != STDIN_FILENO) close(in);            /* the parent must close its copies, */
        if (fds[1] != STDOUT_FILENO) close(fds[1]);   /* or readers never see end-of-file */
        in = fds[0];
    }
    for (int i = 0; i < n; i++) {
        int status;
        waitpid(pids[i], &status, 0);
        if (i < n - 1) continue;                      /* a pipeline's status is its last stage's */
        if (WIFEXITED(status) && WEXITSTATUS(status) != 0) printf("[exit %d]\n", WEXITSTATUS(status));
        if (WIFSIGNALED(status)) printf("[killed by signal %d]\n", WTERMSIG(status));
    }
}

int main(void) {
    char line[1024];
    stage st[MAX_STAGES];
    signal(SIGINT, SIG_IGN);                          /* Ctrl-C must not kill the shell itself */
    int interactive = isatty(STDIN_FILENO);
    for (;;) {
        if (interactive) { printf("msh> "); fflush(stdout); }
        if (fgets(line, sizeof line, stdin) == NULL) break;   /* Ctrl-D or end of script */
        if (!interactive) { printf("msh> %s", line); fflush(stdout); }   /* echo for transcripts */
        int n = parse(line, st);
        if (n < 0) { fprintf(stderr, "msh: syntax error\n"); continue; }
        if (n == 0) continue;
        if (strcmp(st[0].argv[0], "exit") == 0) break;
        if (strcmp(st[0].argv[0], "cd") == 0) {        /* must run in the shell's own process */
            if (chdir(st[0].argv[1] ? st[0].argv[1] : getenv("HOME")) < 0) perror("cd");
            continue;
        }
        fflush(stdout);                               /* don't let children inherit unflushed output */
        run(st, n);
    }
    return 0;
}
