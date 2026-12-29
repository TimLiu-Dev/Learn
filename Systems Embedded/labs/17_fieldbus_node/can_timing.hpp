#pragma once
#include <cstdint>

// Works out the CAN_BTR register at compile time. Units: 1 bit = 1 + ts1 + ts2 "time quanta".
struct CanTiming {
    std::uint32_t prescaler, ts1, ts2;
    [[nodiscard]] constexpr std::uint32_t btr() const {
        // Every field stores value - 1. SJW stays at 1 quantum (0).
        return (prescaler - 1U) | ((ts1 - 1U) << 16) | ((ts2 - 1U) << 20);
    }
    [[nodiscard]] constexpr std::uint32_t bitrate(std::uint32_t clock_hz) const {
        return clock_hz / (prescaler * (1U + ts1 + ts2));
    }
    [[nodiscard]] constexpr std::uint32_t sample_point_permille() const {
        return 1000U * (1U + ts1) / (1U + ts1 + ts2);
    }
};

inline constexpr CanTiming kCan1M{3, 9, 2};
static_assert(kCan1M.bitrate(36'000'000) == 1'000'000);
static_assert(kCan1M.sample_point_permille() == 833);
static_assert(kCan1M.btr() == 0x0018'0002);
