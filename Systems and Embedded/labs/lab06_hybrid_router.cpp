/* Lab 06 (Lessons 0028 & 0029 — Path C): KV-Cache Budget & Hybrid Smart Routing Gate
 * Run: cd labs && make lab06
 */
#include <cstdint>
#include <cstdio>

enum class RouteTarget { LOCAL_SLM, CLOUD_API, DEGRADE_SAFE };

struct Request {
    bool has_raw_pii;
    bool high_complexity;
    uint32_t sla_ms;
};

struct DeviceHealth {
    bool online;
    bool thermal_severe;
    bool low_memory;
    bool cloud_budget_ok;
};

/* Task A: Compute exact KV-cache bytes:
 *   2 (K & V) * layers * kv_heads * head_dim * seq_len * (kv_bits / 8)
 * Support kv_bits == 16 (2 B), 8 (1 B), or 4 (divide by 2).
 */
uint64_t kv_cache_bytes(uint32_t layers, uint32_t kv_heads, uint32_t head_dim,
                        uint32_t seq_len, uint32_t kv_bits) {
#ifndef USE_REFERENCE_SOLUTION
    /* TODO: implement exact 64-bit KV-cache byte formula (avoid 32-bit overflow!) */
    (void)layers; (void)kv_heads; (void)head_dim; (void)seq_len; (void)kv_bits;
    return 0ULL;
#else
    const uint64_t elems = 2ULL * layers * kv_heads * head_dim * seq_len;
    return (elems * kv_bits) / 8ULL;
#endif
}

/* Task B: Deterministic Smart Routing Gate (matches Lesson 0029 policy):
 *   1. If offline: return DEGRADE_SAFE when low_memory is true, else LOCAL_SLM.
 *   2. If has_raw_pii: never leave device -> return LOCAL_SLM (or DEGRADE_SAFE if low_memory).
 *   3. If thermal_severe OR low_memory: return CLOUD_API if cloud_budget_ok, else DEGRADE_SAFE.
 *   4. If !high_complexity OR sla_ms <= 300: return LOCAL_SLM.
 *   5. Otherwise: return CLOUD_API if cloud_budget_ok, else LOCAL_SLM.
 */
RouteTarget choose_route(const Request& req, const DeviceHealth& dev) {
#ifndef USE_REFERENCE_SOLUTION
    /* TODO: implement the 5 deterministic routing rules above */
    (void)req; (void)dev;
    return RouteTarget::DEGRADE_SAFE;
#else
    if (!dev.online) {
        return dev.low_memory ? RouteTarget::DEGRADE_SAFE : RouteTarget::LOCAL_SLM;
    }
    if (req.has_raw_pii) {
        return dev.low_memory ? RouteTarget::DEGRADE_SAFE : RouteTarget::LOCAL_SLM;
    }
    if (dev.thermal_severe || dev.low_memory) {
        return dev.cloud_budget_ok ? RouteTarget::CLOUD_API : RouteTarget::DEGRADE_SAFE;
    }
    if (!req.high_complexity || req.sla_ms <= 300U) {
        return RouteTarget::LOCAL_SLM;
    }
    return dev.cloud_budget_ok ? RouteTarget::CLOUD_API : RouteTarget::LOCAL_SLM;
#endif
}

int main() {
    /* 26 layers, 4 kv_heads, 128 dim, 4096 ctx, FP16 (16-bit) -> 218,103,808 bytes (208 MiB) */
    uint64_t kv = kv_cache_bytes(26U, 4U, 128U, 4096U, 16U);

    RouteTarget r_off  = choose_route({false, true, 2000U}, {false, false, false, true});
    RouteTarget r_pii  = choose_route({true,  true, 2000U}, {true,  false, false, true});
    RouteTarget r_hot  = choose_route({false, false, 250U}, {true,  true,  false, true});
    RouteTarget r_fast = choose_route({false, false, 200U}, {true,  false, false, true});
    RouteTarget r_cld  = choose_route({false, true, 2000U}, {true,  false, false, true});

    if (kv == 218103808ULL &&
        r_off  == RouteTarget::LOCAL_SLM &&
        r_pii  == RouteTarget::LOCAL_SLM &&
        r_hot  == RouteTarget::CLOUD_API &&
        r_fast == RouteTarget::LOCAL_SLM &&
        r_cld  == RouteTarget::CLOUD_API) {
        std::printf("[PASS] Lab 06: KV-cache math (%llu MiB) & Smart Routing Gate verified!\n",
                    (unsigned long long)(kv / (1024ULL * 1024ULL)));
        return 0;
    }
    std::printf("[TODO] Lab 06: got kv=%llu. Implement kv_cache_bytes & choose_route in lab06_hybrid_router.cpp!\n",
                (unsigned long long)kv);
    return 1;
}
