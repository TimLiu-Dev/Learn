#ifndef FIRST_H
#define FIRST_H
#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

int32_t clamp(int32_t value, int32_t low, int32_t high);
int32_t sum(const int32_t *numbers, size_t count);
uint32_t count_char(const char *text, char wanted);
bool find_max(const int32_t *numbers, size_t count, int32_t *result);
#endif
