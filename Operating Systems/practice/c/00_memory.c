// Lesson 00: addresses, pointers, struct layout and bits.
#include <stddef.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>

struct packet { uint8_t type; uint32_t length; uint8_t flags; };

int main(void) {
  struct packet p = { .type = 0x11, .length = 0x12345678, .flags = 0 };
  int on_stack = 42;
  int *on_heap = malloc(sizeof *on_heap);
  *on_heap = 7;

  printf("stack %p\nheap  %p\ncode  %p\n", (void *)&on_stack, (void *)on_heap, (void *)main);
  printf("sizeof(struct packet) = %zu, length is at offset %zu\n",
         sizeof p, offsetof(struct packet, length));

  printf("bytes: ");
  const uint8_t *bytes = (const uint8_t *)&p;
  for (size_t i = 0; i < sizeof p; i++) printf("%02x ", bytes[i]);
  printf("\n");

  p.flags |= 1u << 3;                       // set bit 3
  printf("after set   : 0x%02x\n", p.flags);
  p.flags &= (uint8_t)~(1u << 3);           // clear bit 3
  printf("after clear : 0x%02x\n", p.flags);

  free(on_heap);
  return 0;
}
