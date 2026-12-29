#include <assert.h>
#include <stdio.h>
#include "first.h"

int main(void) {
    assert(clamp(5, 0, 10) == 5);
    assert(clamp(-3, 0, 10) == 0);
    assert(clamp(99, 0, 10) == 10);
    printf("  1/4 clamp passed\n");

    const int32_t readings[] = { 4, -2, 9, 1 };
    assert(sum(readings, 4) == 12);
    assert(sum(readings, 0) == 0);
    printf("  2/4 sum passed\n");

    assert(count_char("telemetry", 'e') == 3);
    assert(count_char("", 'e') == 0);
    printf("  3/4 count_char passed\n");

    int32_t best = 0;
    assert(find_max(readings, 4, &best) && best == 9);
    const int32_t cold[] = { -7, -3, -9 };
    assert(find_max(cold, 3, &best) && best == -3);
    assert(!find_max(readings, 0, &best));
    printf("  4/4 find_max passed\n  [Lab 00] You can write C.\n");
    return 0;
}
