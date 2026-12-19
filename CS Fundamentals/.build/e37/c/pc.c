/* Producer/consumer with POSIX threads: a bounded buffer, one mutex, two condition variables.
   ./pc          2 producers and 2 consumers move 1..100000 through a 4-slot buffer
   ./pc racy     two threads bump a counter with no lock (build with -fsanitize=thread) */
#include <pthread.h>
#include <stdio.h>
#include <string.h>

#define CAP 4
#define N 100000                          /* items per producer */

static int buf[CAP], head, count;
static pthread_mutex_t lock = PTHREAD_MUTEX_INITIALIZER;
static pthread_cond_t not_full = PTHREAD_COND_INITIALIZER, not_empty = PTHREAD_COND_INITIALIZER;

static void put(int x) {
    pthread_mutex_lock(&lock);
    while (count == CAP)                  /* while, not if: wake-ups can be spurious */
        pthread_cond_wait(&not_full, &lock);    /* unlocks, sleeps, relocks */
    buf[(head + count) % CAP] = x;
    count++;
    pthread_cond_signal(&not_empty);
    pthread_mutex_unlock(&lock);
}

static int take(void) {
    pthread_mutex_lock(&lock);
    while (count == 0)
        pthread_cond_wait(&not_empty, &lock);
    int x = buf[head];
    head = (head + 1) % CAP;
    count--;
    pthread_cond_signal(&not_full);
    pthread_mutex_unlock(&lock);
    return x;
}

static void *producer(void *arg) { (void)arg; for (int i = 1; i <= N; i++) put(i); return NULL; }

static void *consumer(void *arg) {
    long long *sum = arg;
    for (int i = 0; i < N; i++) *sum += take();   /* each consumer takes N items */
    return NULL;
}

static long counter;
static void *bump(void *arg) { (void)arg; for (int i = 0; i < 100000; i++) counter++; return NULL; }

int main(int argc, char **argv) {
    pthread_t t[4];
    if (argc > 1 && strcmp(argv[1], "racy") == 0) {
        pthread_create(&t[0], NULL, bump, NULL);
        pthread_create(&t[1], NULL, bump, NULL);
        pthread_join(t[0], NULL); pthread_join(t[1], NULL);
        printf("counter = %ld (expected 200000)\n", counter);
        return 0;
    }
    long long sums[2] = {0, 0};
    pthread_create(&t[0], NULL, producer, NULL);
    pthread_create(&t[1], NULL, producer, NULL);
    pthread_create(&t[2], NULL, consumer, &sums[0]);
    pthread_create(&t[3], NULL, consumer, &sums[1]);
    for (int i = 0; i < 4; i++) pthread_join(t[i], NULL);
    long long expected = 2LL * N * (N + 1) / 2;
    printf("consumed %lld, expected %lld: %s\n", sums[0] + sums[1], expected,
           sums[0] + sums[1] == expected ? "ok" : "WRONG");
    printf("split between consumers: %lld + %lld (varies by run)\n", sums[0], sums[1]);
    return 0;
}
