---
status: active
---

# Starting baseline: Kotlin/Android 1 YoE, beginner in C/Linux/Embedded

The user has roughly 1 year of experience with Kotlin/Android and self-reports knowing essentially nothing yet about C, modern C++, Linux internals, microcontrollers, RTOS, or electronics/hardware. They also do not own embedded hardware yet and are not planning to buy a full kit immediately.

## Implications

- Start at **Phase 0 / Phase 1 bridge concepts**: binary/hex, memory addresses, pointers, stack vs. heap vs. `.data`/`.bss`/`.rodata`, and how compiled C differs from JVM/Kotlin managed memory.
- Use Kotlin/Android concepts as occasional mental bridges (e.g., comparing pointers/references to object references, GC to manual/RAII lifetime, and later leveraging their real Kotlin strength heavily in Phase 4 AOSP client apps).
- Design all exercises to be **simulation-first** with zero required hardware purchases.
