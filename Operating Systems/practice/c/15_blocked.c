// Lesson 15: a program that is slow, but not on the CPU.
#include <pthread.h>
#include <stdio.h>
#include <unistd.h>

static pthread_mutex_t m = PTHREAD_MUTEX_INITIALIZER;

static void *slow_owner(void *arg) {
  (void)arg;
  for (int i = 0; i < 20; i++) {
    pthread_mutex_lock(&m);
    usleep(200000); // holds the lock for 200 ms
    pthread_mutex_unlock(&m);
    usleep(1000);
  }
  return NULL;
}

int main(void) {
  pthread_t t;
  pthread_create(&t, NULL, slow_owner, NULL);
  for (int i = 0; i < 20; i++) {
    usleep(5000);
    pthread_mutex_lock(&m); // the "UI thread" waits here
    pthread_mutex_unlock(&m);
  }
  pthread_join(t, NULL);
  printf("done\n");
  return 0;
}
