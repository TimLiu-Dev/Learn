# Mission: End-to-End Concurrency Engineering (Junior Android → Senior Engineer, 2027)

## Why
Transition from a junior Android developer with basic Kotlin Coroutines familiarity to a senior-level concurrency and systems engineer across **both** Mobile/Systems (Part 1: OS/JMM, Kotlin Coroutines & Flow, Android Production, Distributed Systems) **and** Enterprise JVM Backend (Part 2: Java 21–25+ Virtual Threads, Spring Boot, HikariCP/JPA Locking, WebFlux, Kafka, and Resilience4j) for senior 2027 roles.

## Success looks like
- Explain concurrency from hardware/OS primitives (cores, preemption, store buffers, JMM happens-before) up through Kotlin Coroutines CPS internals, Java Virtual Threads (JEP 444 / JEP 491), Spring Boot transactional boundaries, and distributed fencing tokens without treating any layer as magic.
- Diagnose and fix race conditions, deadlocks, HikariCP pool starvation, `@Async`/`@Transactional` proxy bugs, Reactor event-loop blocking, and cancellation leaks deterministically.
- Handle real job tickets: deadlocks, idempotency, duplicate requests, overselling, outages, and code review.
- Ship four projects, two per track:
  1. **SnapLoad** (Mid · Android): an image loader built with threads and `Handler`, then executors, coroutines and Flow.
  2. **PulseQueue** (Mid · Backend): job API, workers, retries and clean shutdown. Fencing tokens are the senior extension.
  3. **SyncForge** (Senior · Android): offline-first sync that survives process death.
  4. **LedgerFlow** (Senior · Backend): idempotent payments, locking, outbox and Kafka.

## Constraints
- Starting baseline: Junior Android developer with minimal Kotlin Coroutines exposure.
- Practice format: Self-contained offline HTML lessons in `./lessons/` sharing `./assets/`, with interactive visualizers, runnable code labs (tests + 3 hints + final answer), side-by-side Kotlin/Java Spring Boot code, and balanced MCQs explaining right and wrong options.
- Reference sheets live in `./reference/`.

## Optional (enough to explain, not to specialise)
- Linux kernel scheduling and futexes, C++ and the NDK, GPU, Raft, and other languages' models.

## Out of scope
- Writing kernel drivers, C++ lock-free proofs, GPU kernel tuning, and consensus proofs.
