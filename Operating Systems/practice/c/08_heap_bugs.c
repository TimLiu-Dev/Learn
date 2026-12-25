// Lesson 08: two heap bugs. Usage: ./08_heap_bugs overflow | uaf
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

int main(int argc, char **argv) {
  char *volatile name = malloc(24);
  strcpy(name, "aegis");
  if (argc > 1 && !strcmp(argv[1], "overflow")) name[24] = '!';          // one byte too far
  if (argc > 1 && !strcmp(argv[1], "uaf")) { free(name); printf("%c\n", name[0]); return 0; }
  printf("no crash: the bug, if any, went unnoticed\n");
  free(name);
  return 0;
}
