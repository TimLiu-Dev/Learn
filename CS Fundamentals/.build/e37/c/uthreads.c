/* Cooperative user-level threads with ucontext: one OS thread, many stacks, our own scheduler. */
#define _XOPEN_SOURCE 700                 /* macOS hides the ucontext functions without it */
#include <stdint.h>
#include <stdio.h>
#include <signal.h>
#include <stdlib.h>
#include <time.h>
#include <ucontext.h>

#define MAX_THREADS 8
#define STACK_SIZE (64 * 1024)

typedef struct {
    ucontext_t ctx;                       /* saved registers, including the stack pointer */
    char *stack;                          /* this thread's own stack, from malloc */
    void (*fn)(int);
    int arg, done;
} uthread;

static uthread threads[MAX_THREADS];
static int count, current;
static ucontext_t scheduler;              /* where every yield and every finished thread returns */

void uyield(void) { swapcontext(&threads[current].ctx, &scheduler); }   /* save me, run the scheduler */

static void start(int i) { threads[i].fn(threads[i].arg); threads[i].done = 1; }   /* then uc_link */

void uspawn(void (*fn)(int), int arg) {
    uthread *t = &threads[count];
    t->fn = fn; t->arg = arg; t->done = 0;
    t->stack = malloc(STACK_SIZE);
    getcontext(&t->ctx);
    t->ctx.uc_stack.ss_sp = t->stack;
    t->ctx.uc_stack.ss_size = STACK_SIZE;
    t->ctx.uc_link = &scheduler;          /* when start() returns, resume the scheduler */
    makecontext(&t->ctx, (void (*)(void))start, 1, count);
    count++;
}

void urun(void) {                         /* round robin until every thread is done */
    for (int alive = count; alive > 0; ) {
        alive = 0;
        for (current = 0; current < count; current++) {
            if (threads[current].done) continue;
            swapcontext(&scheduler, &threads[current].ctx);
            if (threads[current].done) free(threads[current].stack);
            else alive++;
        }
    }
    count = 0;
}

static void worker(int steps) {
    int local = 0;                        /* lives on this thread's own stack */
    char name = (char)('A' + current);
    printf("%c starts; its local is at offset %td of its own stack\n", name, (char *)&local - threads[current].stack);
    for (int i = 0; i < steps; i++) { printf("%c step %d\n", name, i); uyield(); }
    printf("%c done\n", name);
}

static long long pings;
static double now_ns(void) { struct timespec t; clock_gettime(CLOCK_MONOTONIC, &t); return t.tv_sec * 1e9 + t.tv_nsec; }

static void pinger(int n) { for (int i = 0; i < n; i++) { pings++; uyield(); } }

int main(void) {
    uspawn(worker, 3); uspawn(worker, 1); uspawn(worker, 2);
    urun();

    for (int round = 0; round < 3; round++) {        /* the first round warms up */
        pings = 0;
        uspawn(pinger, 1000000); uspawn(pinger, 1000000);
        double t0 = now_ns();
        urun();
        printf("round %d: %lld yields, %.0f ns per yield-and-resume\n", round, pings, (now_ns() - t0) / pings);
    }
    sigset_t mask;                                    /* what does one signal-mask system call cost? */
    sigprocmask(SIG_SETMASK, NULL, &mask);
    double t0 = now_ns();
    for (int i = 0; i < 1000000; i++) sigprocmask(SIG_SETMASK, &mask, NULL);
    printf("sigprocmask alone: %.0f ns per call\n", (now_ns() - t0) / 1000000);
    return 0;
}
