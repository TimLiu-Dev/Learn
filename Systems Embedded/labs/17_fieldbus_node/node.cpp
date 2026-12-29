// Sensor/gateway node for one STM32F103 Blue Pill, 8 MHz crystal, 72 MHz core.
// CAN on PB8/PB9. RS485 on USART2: PA2 to DI, PA3 from RO, PA1 to DE and RE together. LED PC13.
#include "bxcan.hpp"
#include "modbus_slave.hpp"

namespace {
volatile std::uint32_t& mmio(std::uintptr_t a) { return *reinterpret_cast<volatile std::uint32_t*>(a); }

constexpr std::uintptr_t RCC = 0x4002'1000, FLASH_ACR = 0x4002'2000, AFIO_MAPR = 0x4001'0004,
    GPIOA = 0x4001'0800, GPIOB = 0x4001'0C00, GPIOC = 0x4001'1000,
    USART2 = 0x4000'4400, TIM3 = 0x4000'0400, NVIC_ISER = 0xE000'E100, SYST = 0xE000'E010;

BxCan can;
std::array<std::uint16_t, 4> registers{};   // uptime s, frames received, CAN error counters, last knob value
ModbusSlave modbus(1, registers);
volatile std::uint32_t ms = 0;
volatile bool line_silent = false;

void clocks() {
    mmio(RCC) |= 1U << 16;                                   // HSE on: CAN needs the crystal
    while ((mmio(RCC) & (1U << 17)) == 0U) {}
    mmio(FLASH_ACR) = 0x12;                                  // 2 wait states + prefetch for 72 MHz
    mmio(RCC + 0x04) = (7U << 18) | (1U << 16) | (4U << 8);  // PLL = HSE x 9, APB1 = 36 MHz
    mmio(RCC) |= 1U << 24;
    while ((mmio(RCC) & (1U << 25)) == 0U) {}
    mmio(RCC + 0x04) |= 2U;                                  // run from the PLL
    while ((mmio(RCC + 0x04) & 0xCU) != 0x8U) {}
}

void pins() {
    mmio(RCC + 0x18) |= 0x1DU;                               // AFIO, GPIOA, GPIOB, GPIOC
    mmio(RCC + 0x1C) |= (1U << 25) | (1U << 17) | (1U << 1); // CAN, USART2, TIM3
    mmio(AFIO_MAPR) = (2U << 13) | (2U << 24);               // CAN to PB8/PB9. Keep SWD, drop JTAG
    mmio(GPIOB + 4) = (mmio(GPIOB + 4) & ~0xFFU) | 0xB8U;    // PB8 input with pull, PB9 alternate output
    mmio(GPIOB + 0x10) = 1U << 8;                            // pull PB8 up: an open pin reads "bus idle"
    mmio(GPIOA) = (mmio(GPIOA) & ~0xFFF0U) | 0x8B30U;        // PA1 output, PA2 alternate, PA3 input
    mmio(GPIOA + 0x10) = 1U << 3;                            // PA3 pull-up: RO floats while we send
    mmio(GPIOC + 4) = (mmio(GPIOC + 4) & ~(0xFU << 20)) | (0x2U << 20);
}

void rs485_send(std::span<const std::uint8_t> bytes) {
    mmio(GPIOA + 0x10) = 1U << 1;                            // DE high: we own the wire
    for (std::uint8_t b : bytes) {
        while ((mmio(USART2) & (1U << 7)) == 0U) {}          // TXE: room for the next byte
        mmio(USART2 + 4) = b;
    }
    while ((mmio(USART2) & (1U << 6)) == 0U) {}              // TC: the LAST stop bit has left the pin
    mmio(GPIOA + 0x10) = 1U << 17;                           // DE low: listen again
}
} // namespace

extern "C" void SysTick_Handler() { ms = ms + 1U; }

extern "C" void USART2_IRQHandler() {
    [[maybe_unused]] const std::uint32_t status = mmio(USART2); // reading SR, then DR, clears an overrun
    modbus.on_byte(static_cast<std::uint8_t>(mmio(USART2 + 4)));
    mmio(TIM3 + 0x24) = 0U;                                  // every byte restarts the 1.75 ms timer
    mmio(TIM3) |= 1U;
}
extern "C" void TIM3_IRQHandler() {
    mmio(TIM3 + 0x10) = 0U;
    line_silent = true;
}
extern "C" void USB_LP_CAN1_RX0_IRQHandler() {
    while (auto f = can.receive()) {
        registers[1] = static_cast<std::uint16_t>(registers[1] + 1U);
        if (f->id == 0x120 && f->len >= 2)
            registers[3] = static_cast<std::uint16_t>(f->data[0] | (f->data[1] << 8));
    }
}

int main() {
    clocks();
    pins();
    mmio(SYST + 4) = 71'999U; mmio(SYST + 8) = 0U; mmio(SYST) = 7U;

    mmio(USART2 + 8) = 36'000'000U / 115'200U;
    mmio(USART2 + 0xC) = (1U << 13) | (1U << 5) | (1U << 3) | (1U << 2);
    mmio(TIM3 + 0x28) = 71U;                                 // 1 MHz tick
    mmio(TIM3 + 0x2C) = 1'749U;                              // 1.75 ms, fixed above 19200 baud
    mmio(TIM3 + 0x14) = 1U;                                  // load the prescaler now
    mmio(TIM3 + 0x10) = 0U;
    mmio(TIM3 + 0x0C) = 1U;
    mmio(TIM3) = 1U << 3;                                    // one-pulse: stops after each timeout

    const bool can_ok = can.start(kCan1M);
    mmio(NVIC_ISER) = (1U << 20) | (1U << 29);               // CAN RX0, TIM3
    mmio(NVIC_ISER + 4) = 1U << (38 - 32);                   // USART2

    std::uint32_t next = 0;
    for (;;) {
        if (line_silent) {
            line_silent = false;
            const auto reply = modbus.on_silence();
            if (!reply.empty()) rs485_send(reply);
        }
        if (static_cast<std::int32_t>(ms - next) >= 0) {
            next = ms + 10U;                                 // 100 times per second
            const auto up = static_cast<std::uint16_t>(ms / 1000U);
            registers[0] = up;
            if (can_ok) {
                (void)can.send({0x121, 2, {static_cast<std::uint8_t>(up), static_cast<std::uint8_t>(up >> 8)}});
                registers[2] = can.error_counters();
            }
            mmio(GPIOC + 0x10) = (ms / 500U) & 1U ? 1U << 13 : 1U << 29;
        }
    }
}
