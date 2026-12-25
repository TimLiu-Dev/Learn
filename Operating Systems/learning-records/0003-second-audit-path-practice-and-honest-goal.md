# Second Audit: Study Path, Real Practice and an Honest Goal

Status: active (updates 0002: lesson counts, study order and goal)

## Context
On 2026-12-23, before Lesson 01, the learner asked again for a full check of the plan, the lessons and their use, for the goal "mid-level, then senior".

## Decisions
1. **Goal:** mid-level in 2027. Senior needs production years, so the career plan lists the evidence to collect.
2. **Three new lessons:** 00 (C, memory, ARM64) because the learner is new to C; 21 (drivers, device tree, GKI) and 22 (debugging, patches) because platform jobs ask for them.
3. **Study order differs from file numbers:** interrupts (17) before Milestone 1, ELF (18) before Milestone 4, design and interviews (16) last.
4. **Practice on a real kernel** for every lesson, because labs in JavaScript alone do not teach C or tools.
5. **Capstone wording:** the starter contains tested algorithms, not a finished kernel. Résumé lines only for finished milestones, with measured numbers.

## Errors that were fixed
- The capstone kernel crashed after its first line in QEMU, because the test had never been run. It now boots, and the tests run in QEMU.
- Wrong or outdated facts in 18 lessons, and quiz answers that could be guessed from their length or position.

## Implications for teaching
- Now: 23 lessons, 69 labs, 138 questions, 23 practice exercises, 56 review cards.
- Start with Lesson 00. If its labs and quiz are easy, go on the same day.
- Not tested: the `adb` commands on a phone or emulator.

## Third check, 2026-12-24
- Milestones 2 to 5 now have reference solutions too. All five were tested on macOS and on ARM64 Linux.
- Three independent reviews of all lessons found about 50 more errors and 19 places where a needed term was missing. All are fixed. Examples: Binder is Rust only since Linux 7.4; acquire/release does not prevent store buffering; edge-triggered epoll.
- KUnit and the kernel build in Lesson 22 were run on Linux 7.4 in the VM.
