#pragma once
#include <array>
#include <cstddef>
#include <cstdint>
#include <optional>
#include <span>
#include "can_timing.hpp"

struct CanFrame {
    std::uint16_t id{};   // 11-bit identifier
    std::uint8_t len{};   // 0..8
    std::array<std::uint8_t, 8> data{};
};

// Register driver for the STM32F103 classic CAN controller (RM0008, chapter 24).
class BxCan {
public:
    // Returns false if the controller does not answer (no clock, or the bus never goes idle).
    [[nodiscard]] bool start(const CanTiming& t) {
        reg(kMcr) = kInrq | kAbom;                       // leave sleep, enter init, recover from bus-off alone
        if (!wait(kMsr, kInak, kInak)) return false;
        reg(kBtr) = t.btr();

        reg(kFmr) |= 1U;                                 // filter init mode
        reg(kFs1r) |= 1U;                                // bank 0: one 32-bit filter
        reg(kFm1r) &= ~1U;                               // mask mode
        reg(kFilterBank0) = 0U;                          // ID 0 with mask 0 = accept everything
        reg(kFilterBank0 + 4U) = 0U;
        reg(kFa1r) |= 1U;                                // activate the bank, or nothing is received
        reg(kFmr) &= ~1U;

        reg(kIer) = 1U << 1;                             // interrupt when FIFO 0 holds a frame
        reg(kMcr) = kAbom;                               // leave init: joins after 11 recessive bits
        return wait(kMsr, kInak, 0U);
    }

    [[nodiscard]] bool send(const CanFrame& f) {
        if ((reg(kTsr) & (1U << 26)) == 0U) return false; // mailbox 0 still busy
        reg(kTx0 + 0x4U) = f.len;
        reg(kTx0 + 0x8U) = pack(std::span(f.data).first<4>());
        reg(kTx0 + 0xCU) = pack(std::span(f.data).last<4>());
        reg(kTx0) = (std::uint32_t{f.id} << 21) | 1U;    // writing TXRQ last starts the transmission
        return true;
    }

    [[nodiscard]] std::optional<CanFrame> receive() {
        if ((reg(kRf0r) & 3U) == 0U) return std::nullopt;
        CanFrame f;
        f.id = static_cast<std::uint16_t>(reg(kRx0) >> 21);
        f.len = static_cast<std::uint8_t>(reg(kRx0 + 4U) & 0xFU);
        unpack(reg(kRx0 + 8U), std::span(f.data).first<4>());
        unpack(reg(kRx0 + 0xCU), std::span(f.data).last<4>());
        reg(kRf0r) = 1U << 5;                            // release the slot, or the FIFO fills up
        return f;
    }

    // Transmit errors in bits 0..7, receive errors in bits 8..15.
    [[nodiscard]] std::uint16_t error_counters() const {
        return static_cast<std::uint16_t>(reg(kEsr) >> 16);
    }

private:
    static constexpr std::uintptr_t kBase = 0x4000'6400;
    static constexpr std::uint32_t kInrq = 1U << 0, kAbom = 1U << 6, kInak = 1U << 0;
    static constexpr std::uint32_t kMcr = 0x000, kMsr = 0x004, kTsr = 0x008, kRf0r = 0x00C, kIer = 0x014,
                                   kEsr = 0x018, kBtr = 0x01C, kTx0 = 0x180, kRx0 = 0x1B0, kFmr = 0x200,
                                   kFm1r = 0x204, kFs1r = 0x20C, kFa1r = 0x21C, kFilterBank0 = 0x240;

    static volatile std::uint32_t& reg(std::uint32_t offset) {
        return *reinterpret_cast<volatile std::uint32_t*>(kBase + offset);
    }
    static bool wait(std::uint32_t offset, std::uint32_t mask, std::uint32_t want) {
        for (std::uint32_t i = 0; i < 100'000U; i = i + 1U)
            if ((reg(offset) & mask) == want) return true;
        return false;
    }
    static std::uint32_t pack(std::span<const std::uint8_t, 4> b) {
        return b[0] | (std::uint32_t{b[1]} << 8) | (std::uint32_t{b[2]} << 16) | (std::uint32_t{b[3]} << 24);
    }
    static void unpack(std::uint32_t w, std::span<std::uint8_t, 4> b) {
        for (std::size_t i = 0; i < 4; ++i) b[i] = static_cast<std::uint8_t>(w >> (8U * i));
    }
};
