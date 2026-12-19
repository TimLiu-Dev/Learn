#include <stdio.h>
#include <stdlib.h>
#include <string.h>

static void overflow(void) {
    int *a = malloc(4 * sizeof(int));
    for (int i = 0; i <= 4; i++) a[i] = i;     /* <= : writes a[4], one past the end */
    printf("a[3] = %d\n", a[3]);
    free(a);
}

static void use_after_free(void) {
    char *name = malloc(8);
    strcpy(name, "Ada");
    free(name);
    printf("name = %s\n", name);               /* reads memory we gave back */
}

static void double_free(void) {
    int *p = malloc(sizeof(int));
    free(p);
    free(p);                                   /* the same block, freed twice */
}

static void leak(void) {
    for (int i = 0; i < 3; i++) {
        char *buf = malloc(100);
        snprintf(buf, 100, "request %d", i);
    }                                          /* never freed: 300 bytes lost */
    printf("leak done\n");
}

int main(int argc, char **argv) {
    const char *which = argc > 1 ? argv[1] : "";
    if (strcmp(which, "overflow") == 0) overflow();
    else if (strcmp(which, "uaf") == 0) use_after_free();
    else if (strcmp(which, "double") == 0) double_free();
    else if (strcmp(which, "leak") == 0) leak();
    else { fprintf(stderr, "usage: bugs overflow|uaf|double|leak\n"); return 2; }
    return 0;
}
