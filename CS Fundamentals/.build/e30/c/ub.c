#include <limits.h>
#include <stdio.h>
#include <stdlib.h>

__attribute__((noinline)) int bigger_after_increment(int x) {
    return x + 1 > x;              /* "obviously" true... unless x + 1 overflows */
}

__attribute__((noinline)) int pick(int flag) {
    int y;                         /* not initialised */
    if (flag) y = 1;
    return y;                      /* flag == 0: reads an indeterminate value */
}

int main(int argc, char **argv) {
    int x = argc > 1 ? atoi(argv[1]) : INT_MAX;
    printf("x = %d, x + 1 > x says %d\n", x, bigger_after_increment(x));
    printf("pick(0) = %d\n", pick(0));
    return 0;
}
