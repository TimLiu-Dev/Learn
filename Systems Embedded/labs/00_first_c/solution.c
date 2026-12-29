#include "first.h"

int32_t clamp(int32_t value, int32_t low, int32_t high) {
    if (value < low) return low;
    if (value > high) return high;
    return value;
}

int32_t sum(const int32_t *numbers, size_t count) {
    int32_t total = 0;
    for (size_t i = 0; i < count; ++i) total += numbers[i];
    return total;
}

uint32_t count_char(const char *text, char wanted) {
    uint32_t found = 0;
    for (size_t i = 0; text[i] != '\0'; ++i) {
        if (text[i] == wanted) ++found;
    }
    return found;
}

bool find_max(const int32_t *numbers, size_t count, int32_t *result) {
    if (count == 0) return false;
    int32_t best = numbers[0];
    for (size_t i = 1; i < count; ++i) {
        if (numbers[i] > best) best = numbers[i];
    }
    *result = best;
    return true;
}
