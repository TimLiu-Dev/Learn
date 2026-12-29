/* Lab 00: your first C functions. Edit this file, then run:  make -C labs learn-c
 * The tests stop at the first wrong answer and print the line that failed. */
#include "first.h"

/* 1. Return value, but never below low or above high. (Kotlin: value.coerceIn(low, high)) */
int32_t clamp(int32_t value, int32_t low, int32_t high) {
    (void)low; (void)high; /* delete this line when you use them */
    return value;
}

/* 2. Add up the numbers. C does not know an array's length, so the caller passes it. */
int32_t sum(const int32_t *numbers, size_t count) {
    (void)numbers; (void)count;
    return 0;
}

/* 3. Count how often a character appears. A C string ends at the '\0' character. */
uint32_t count_char(const char *text, char wanted) {
    (void)text; (void)wanted;
    return 0;
}

/* 4. Put the largest number in *result and return true. Return false if count is 0. */
bool find_max(const int32_t *numbers, size_t count, int32_t *result) {
    (void)numbers; (void)count; (void)result;
    return false;
}
