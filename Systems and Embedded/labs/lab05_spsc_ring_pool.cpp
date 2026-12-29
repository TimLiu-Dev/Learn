/* Lab 05 (Lesson 0009): C++20 Lock-Free SPSC Ring Buffer & Zero-Fragmentation Static Pool
 * Built with: -std=c++20 -fno-exceptions -fno-rtti
 * Run: cd labs && make lab05
 */
#include <array>
#include <atomic>
#include <cstddef>
#include <cstdint>
#include <cstdio>

template <typename T, size_t N>
class SpscRing {
    static_assert((N & (N - 1)) == 0 && N >= 2, "N must be a power of two");
    std::array<T, N> buf_{};
    std::atomic<size_t> head_{0}, tail_{0};
public:
    bool push(const T& item) noexcept {
#ifndef USE_REFERENCE_SOLUTION
        /* TODO: relaxed load head_, mask next = (h + 1) & (N - 1), acquire load tail_, write, release store head_ */
        (void)item;
        return false;
#else
        const size_t h = head_.load(std::memory_order_relaxed);
        const size_t next = (h + 1U) & (N - 1U);
        if (next == tail_.load(std::memory_order_acquire)) return false;
        buf_[h] = item;
        head_.store(next, std::memory_order_release);
        return true;
#endif
    }

    bool pop(T& out) noexcept {
#ifndef USE_REFERENCE_SOLUTION
        /* TODO: relaxed load tail_, acquire load head_, read buf_[t], release store masked next tail_ */
        (void)out;
        return false;
#else
        const size_t t = tail_.load(std::memory_order_relaxed);
        if (t == head_.load(std::memory_order_acquire)) return false;
        out = buf_[t];
        tail_.store((t + 1U) & (N - 1U), std::memory_order_release);
        return true;
#endif
    }
};

template <typename T, size_t N>
class FixedPool {
    std::array<T, N> slots_{};
    std::array<bool, N> used_{};
public:
    T* acquire() noexcept {
#ifndef USE_REFERENCE_SOLUTION
        /* TODO: find first unused slot, mark used_[i] = true, return &slots_[i]; else nullptr */
        return nullptr;
#else
        for (size_t i = 0; i < N; ++i) {
            if (!used_[i]) {
                used_[i] = true;
                return &slots_[i];
            }
        }
        return nullptr;
#endif
    }

    void release(T* ptr) noexcept {
        if (!ptr) return;
        for (size_t i = 0; i < N; ++i) {
            if (&slots_[i] == ptr) {
                used_[i] = false;
                return;
            }
        }
    }
};

int main() {
    SpscRing<uint32_t, 4> ring; /* capacity = N - 1 = 3 items */
    bool p1 = ring.push(10U) && ring.push(20U) && ring.push(30U);
    bool full_rejected = !ring.push(40U);
    uint32_t a = 0, b = 0, c = 0;
    bool popped = ring.pop(a) && ring.pop(b) && ring.pop(c);

    FixedPool<uint32_t, 2> pool;
    uint32_t *s1 = pool.acquire();
    uint32_t *s2 = pool.acquire();
    uint32_t *s3 = pool.acquire(); /* must be nullptr */
    pool.release(s1);
    uint32_t *s4 = pool.acquire(); /* reuses slot without heap fragmentation! */

    if (p1 && full_rejected && popped && a == 10U && b == 20U && c == 30U &&
        s1 && s2 && s3 == nullptr && s4 == s1) {
        std::printf("[PASS] Lab 05: Lock-free SPSC ring & deterministic FixedPool verified!\n");
        return 0;
    }
    std::printf("[TODO] Lab 05: complete SpscRing::push/pop and FixedPool::acquire in lab05_spsc_ring_pool.cpp!\n");
    return 1;
}
