#include <stdint.h>

extern uint32_t _estack;
extern uint32_t _sidata;
extern uint32_t _sdata;
extern uint32_t _edata;
extern uint32_t _sbss;
extern uint32_t _ebss;

int main(void);

void Default_Handler(void) {
    while (1) { }
}

void Reset_Handler(void) {
    uint32_t *src = &_sidata;
    uint32_t *dst = &_sdata;
    while (dst < &_edata) {
        *dst++ = *src++;
    }

    dst = &_sbss;
    while (dst < &_ebss) {
        *dst++ = 0U;
    }

    (void)main();
    while (1) { }
}

__attribute__((section(".isr_vector")))
void (* const vector_table[16])(void) = {
    (void (*)(void))&_estack,   /* 0x00: initial main stack pointer */
    Reset_Handler,              /* 0x04 */
    Default_Handler,            /* 0x08: NMI */
    Default_Handler,            /* 0x0C: HardFault */
    Default_Handler,            /* 0x10: MemManage */
    Default_Handler,            /* 0x14: BusFault */
    Default_Handler,            /* 0x18: UsageFault */
    0, 0, 0, 0,                 /* 0x1C-0x28: reserved */
    Default_Handler,            /* 0x2C: SVC */
    Default_Handler,            /* 0x30: DebugMon */
    0,                          /* 0x34: reserved */
    Default_Handler,            /* 0x38: PendSV */
    Default_Handler             /* 0x3C: SysTick */
};

static uint32_t initialized_magic = 0xCAFEBABEU;
static uint32_t zero_init_counter;

int main(void) {
    if (initialized_magic == 0xCAFEBABEU && zero_init_counter == 0U) {
        zero_init_counter = 1U;
    }
    return 0;
}
