// Vector table and reset code for the STM32F103 (medium density).
#include <cstdint>
extern "C" {
extern std::uint32_t _estack, _sidata, _sdata, _edata, _sbss, _ebss;
int main();
void SysTick_Handler();
void USART2_IRQHandler();
void TIM3_IRQHandler();
void USB_LP_CAN1_RX0_IRQHandler();
void Default_Handler() { for (;;) {} }
void Reset_Handler() {
    const std::uint32_t* from = &_sidata;
    for (std::uint32_t* to = &_sdata; to < &_edata;) *to++ = *from++;
    for (std::uint32_t* to = &_sbss; to < &_ebss;) *to++ = 0U;
    extern void (*__init_array_start[])();
    extern void (*__init_array_end[])();
    for (auto f = __init_array_start; f < __init_array_end; ++f) (*f)();   // C++ constructors
    main();
    for (;;) {}
}
}
using Handler = void (*)();
struct Vectors { std::uint32_t* stack; Handler core[15]; Handler irq[43]; };
constexpr Handler D = Default_Handler;
[[gnu::section(".isr_vector"), gnu::used]] extern const Vectors vectors = {
    &_estack,
    {Reset_Handler, D, D, D, D, D, nullptr, nullptr, nullptr, nullptr, D, D, nullptr, D, SysTick_Handler},
    {D, D, D, D, D, D, D, D, D, D, D, D, D, D, D, D, D, D, D, D, USB_LP_CAN1_RX0_IRQHandler,  // 20
     D, D, D, D, D, D, D, D, TIM3_IRQHandler,                                                 // 29
     D, D, D, D, D, D, D, D, USART2_IRQHandler, D, D, D, D}};                                 // 38
