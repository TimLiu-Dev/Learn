#pragma once
#include <array>
#include <cstddef>
#include <cstdint>
#include <span>

constexpr std::uint16_t modbus_crc16(std::span<const std::uint8_t> bytes) {
    std::uint16_t crc = 0xFFFF;
    for (std::uint8_t b : bytes) {
        crc = static_cast<std::uint16_t>(crc ^ b);
        for (int i = 0; i < 8; ++i)
            crc = static_cast<std::uint16_t>((crc & 1U) ? (crc >> 1) ^ 0xA001U : crc >> 1);
    }
    return crc;
}

// Modbus RTU slave that answers function 0x03 (read holding registers). No hardware in here.
class ModbusSlave {
public:
    ModbusSlave(std::uint8_t address, std::span<const std::uint16_t> registers)
        : address_(address), registers_(registers) {}

    // Call for every received byte.
    void on_byte(std::uint8_t b) {
        if (length_ < rx_.size()) rx_[length_++] = b;
        else overflow_ = true;                    // too long: remember, and drop the frame at the end
    }

    // Call when the line has been silent for 3.5 characters. Returns the reply, or empty for "stay quiet".
    [[nodiscard]] std::span<const std::uint8_t> on_silence() {
        const std::size_t n = length_;
        const bool usable = !overflow_ && n >= 4;
        length_ = 0;
        overflow_ = false;
        if (!usable) return {};

        const auto frame = std::span(rx_).first(n);
        const std::uint16_t got = static_cast<std::uint16_t>(frame[n - 2] | (frame[n - 1] << 8));
        if (modbus_crc16(frame.first(n - 2)) != got) return {};  // damaged: never answer
        if (frame[0] != address_) return {};                     // for somebody else, or a broadcast
        if (frame[1] != 0x03) return exception(frame[1], 0x01);  // illegal function
        if (n != 8) return exception(0x03, 0x03);                // illegal data value

        const std::size_t first = be16(2), count = be16(4);
        if (count == 0 || count > kMaxRegisters) return exception(0x03, 0x03);
        if (first + count > registers_.size()) return exception(0x03, 0x02); // illegal address

        tx_[0] = address_;
        tx_[1] = 0x03;
        tx_[2] = static_cast<std::uint8_t>(count * 2);
        for (std::size_t i = 0; i < count; ++i) {
            tx_[3 + 2 * i] = static_cast<std::uint8_t>(registers_[first + i] >> 8); // data: high byte first
            tx_[4 + 2 * i] = static_cast<std::uint8_t>(registers_[first + i]);
        }
        return finish(3 + 2 * count);
    }

private:
    static constexpr std::size_t kMaxRegisters = 16;

    std::size_t be16(std::size_t i) const { return static_cast<std::size_t>((rx_[i] << 8) | rx_[i + 1]); }
    std::span<const std::uint8_t> exception(std::uint8_t function, std::uint8_t code) {
        tx_[0] = address_;
        tx_[1] = static_cast<std::uint8_t>(function | 0x80U);
        tx_[2] = code;
        return finish(3);
    }
    std::span<const std::uint8_t> finish(std::size_t n) {
        const std::uint16_t crc = modbus_crc16(std::span(tx_).first(n));
        tx_[n] = static_cast<std::uint8_t>(crc);          // CRC: low byte first
        tx_[n + 1] = static_cast<std::uint8_t>(crc >> 8);
        return std::span(tx_).first(n + 2);
    }

    std::uint8_t address_;
    std::span<const std::uint16_t> registers_;
    std::array<std::uint8_t, 32> rx_{};
    std::array<std::uint8_t, 3 + 2 * kMaxRegisters + 2> tx_{};
    std::size_t length_ = 0;
    bool overflow_ = false;
};
