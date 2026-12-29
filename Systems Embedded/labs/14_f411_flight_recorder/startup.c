/* Vector table and Reset_Handler. Explained line by line in Lesson 0006. */
#include <stdint.h>

extern uint32_t _estack, _sidata, _sdata, _edata, _sbss, _ebss;
int main(void);

void Default_Handler(void) { while (1) { } }

void Reset_Handler(void) {
    uint32_t *src = &_sidata;
    for (uint32_t *dst = &_sdata; dst < &_edata; ) *dst++ = *src++;
    for (uint32_t *dst = &_sbss; dst < &_ebss; ) *dst++ = 0U;
    (void)main();
    while (1) { }
}

#define WEAK __attribute__((weak, alias("Default_Handler")))
void HardFault_Handler(void) WEAK;
void PendSV_Handler(void) WEAK;
void SysTick_Handler(void) WEAK;
void EXTI1_IRQHandler(void) WEAK;
void DMA2_Stream3_IRQHandler(void) WEAK;

/* Unused slots stay 0. Add a line here whenever you enable a new interrupt. */
__attribute__((section(".isr_vector"), used))
void (* const vector_table[16 + 86])(void) = {
    [0] = (void (*)(void))&_estack,
    [1] = Reset_Handler,
    [2] = Default_Handler,
    [3] = HardFault_Handler,
    [4] = Default_Handler,
    [5] = Default_Handler,
    [6] = Default_Handler,
    [11] = Default_Handler,
    [14] = PendSV_Handler,
    [15] = SysTick_Handler,
    [16 + 7] = EXTI1_IRQHandler,
    [16 + 59] = DMA2_Stream3_IRQHandler,
};
