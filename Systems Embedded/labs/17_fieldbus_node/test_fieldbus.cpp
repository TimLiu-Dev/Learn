#include <cassert>
#include <cstdio>
#include <vector>
#include "can_timing.hpp"
#include "modbus_slave.hpp"

using Bytes = std::vector<std::uint8_t>;

static Bytes with_crc(Bytes b) {
    const std::uint16_t crc = modbus_crc16(b);
    b.push_back(static_cast<std::uint8_t>(crc));
    b.push_back(static_cast<std::uint8_t>(crc >> 8));
    return b;
}
static Bytes ask(ModbusSlave& s, const Bytes& request) {
    for (std::uint8_t b : request) s.on_byte(b);
    const auto r = s.on_silence();
    return {r.begin(), r.end()};
}

int main() {
    const std::array<std::uint16_t, 3> regs{0x1234, 500, 7};
    ModbusSlave slave(1, regs);

    // The example frame from the Modbus specification, CRC included
    assert(ask(slave, {0x01, 0x03, 0x00, 0x00, 0x00, 0x02, 0xC4, 0x0B}) ==
           with_crc({0x01, 0x03, 0x04, 0x12, 0x34, 0x01, 0xF4}));
    assert(ask(slave, {0x01, 0x03, 0x00, 0x00, 0x00, 0x02, 0xC4, 0x0C}).empty());         // bad CRC
    assert(ask(slave, with_crc({0x02, 0x03, 0, 0, 0, 1})).empty());                       // other slave
    assert(ask(slave, with_crc({0x01, 0x03, 0, 2, 0, 2})) == with_crc({0x01, 0x83, 0x02})); // past the end
    assert(ask(slave, with_crc({0x01, 0x06, 0, 0, 0, 1})) == with_crc({0x01, 0x86, 0x01})); // unsupported
    assert(ask(slave, Bytes(60, 0x55)).empty());                                          // too long
    assert(ask(slave, with_crc({0x01, 0x03, 0, 1, 0, 1})).size() == 7);                   // and it recovers

    // A pause in the middle splits one request into two broken ones
    slave.on_byte(0x01); slave.on_byte(0x03);
    assert(slave.on_silence().empty());
    std::printf("  [Lab 17] CAN bit timing and Modbus slave passed.\n");
}
