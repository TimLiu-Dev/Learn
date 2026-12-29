/* Lab 02 (Lesson 0006): Safe Bitwise Manipulation & MMIO Bitfields
 * Run: cd labs && make lab02
 */
#include <stdint.h>
#include <stdio.h>

/* Task A: Set bit `bit` (0..31) and clear bit `clear_bit` (0..31) inside `*mmio_reg`
 * in a single read-modify-write so MMIO bus traffic stays minimal. Never shift signed `1`!
 */
void mmio_update_bits(volatile uint32_t *mmio_reg, uint8_t set_bit, uint8_t clear_bit) {
#ifndef USE_REFERENCE_SOLUTION
    /* TODO: read *mmio_reg into a uint32_t temp, clear clear_bit, set set_bit, write back */
    (void)mmio_reg;
    (void)set_bit;
    (void)clear_bit;
#else
    uint32_t v = *mmio_reg;
    v &= ~(1UL << clear_bit);
    v |=  (1UL << set_bit);
    *mmio_reg = v;
#endif
}

/* Task B: Extract a `width`-bit unsigned field starting at `shift` (1 <= width <= 16).
 * Example: reg = 0x0000A5F0, shift = 8, width = 8 -> 0xA5.
 */
uint32_t extract_field(uint32_t reg, uint8_t shift, uint8_t width) {
#ifndef USE_REFERENCE_SOLUTION
    /* TODO: shift right by `shift` and mask with `((1U << width) - 1U)` */
    (void)reg;
    (void)shift;
    (void)width;
    return 0U;
#else
    const uint32_t mask = (1U << width) - 1U;
    return (reg >> shift) & mask;
#endif
}

int main(void) {
    volatile uint32_t fake_uart_cr = 0x80000004U; /* bit 31 & bit 2 set */
    mmio_update_bits(&fake_uart_cr, 31U, 2U);     /* test bit 31 without signed UB! */
    mmio_update_bits(&fake_uart_cr, 3U, 31U);     /* set bit 3, clear bit 31 -> 0x08 */

    uint32_t baud_div = extract_field(0x12A5F0U, 8U, 8U);

    if (fake_uart_cr == 0x00000008U && baud_div == 0xA5U) {
        printf("[PASS] Lab 02: MMIO bit update (0x%08X) & bitfield extract (0x%02X) verified!\n",
               fake_uart_cr, baud_div);
        return 0;
    }
    printf("[TODO] Lab 02: got reg=0x%08X (expected 0x00000008), field=0x%02X (expected 0xA5). Edit lab02_bitops_mmio.c!\n",
           fake_uart_cr, baud_div);
    return 1;
}
