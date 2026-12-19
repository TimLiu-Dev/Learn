#include <stdio.h>

static size_t size_in_function(int a[4]) {
    return sizeof a;                  /* a is really an int*, so this is 8 */
}

int main(void) {
    printf("char %zu, short %zu, int %zu, long %zu, long long %zu\n",
           sizeof(char), sizeof(short), sizeof(int), sizeof(long), sizeof(long long));
    printf("float %zu, double %zu, int* %zu, size_t %zu\n",
           sizeof(float), sizeof(double), sizeof(int *), sizeof(size_t));

    int x = 42;
    int *p = &x;                      /* p holds the address of x */
    *p = 43;                          /* write through the pointer */
    printf("x = %d, *p = %d, p = %p\n", x, *p, (void *)p);

    int a[4] = {10, 20, 30, 40};
    int *q = a;                       /* the array "decays" to &a[0] */
    printf("sizeof a = %zu here, %zu inside a function\n", sizeof a, size_in_function(a));
    printf("a[2] = %d, *(q + 2) = %d, 2[a] = %d\n", a[2], *(q + 2), 2[a]);
    printf("q + 1 is %td bytes after q\n", (char *)(q + 1) - (char *)q);
    return 0;
}
