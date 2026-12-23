# Design Patterns, Senior Android & Java Spring Boot Resources

## Knowledge

- [Guide: Android App Architecture & Domain Layer — Android Developers](https://developer.android.com/topic/architecture)
  Official guidance on UI/Domain/Data layering, Use Cases, Dependency Inversion with Hilt, and Offline-First SSOT. Use for: Part 1 (L0001, L0005, L0019–L0023).
- [Catalog: Design Patterns & Refactoring — Refactoring.Guru](https://refactoring.guru/design-patterns)
  Canonical visual catalog of 22 of the 23 Gang of Four patterns (it leaves out Interpreter), code smells, and "Replace Inheritance with Delegation" refactorings. Use for: L0003–L0018.
- [Docs: Kotlin Delegation (`by`)](https://kotlinlang.org/docs/delegation.html) & [Sealed Classes](https://kotlinlang.org/docs/sealed-classes.html) & [Flow](https://kotlinlang.org/docs/coroutines-flow.html)
  Official Kotlin references for delegation, algebraic hierarchies, and reactive `StateFlow`/`SharedFlow`. Use for: Part 1.
- [Docs: Oracle Java 25 Documentation & Pattern Matching](https://docs.oracle.com/en/java/javase/25/language/pattern-matching.html) & [Sealed Classes](https://docs.oracle.com/en/java/javase/25/language/sealed-classes-and-interfaces.html)
  Official Java language specs for Records, Sealed hierarchies, Pattern Matching `switch`, and Virtual Threads (Project Loom). Use for: Part 2 (L0024, L0027).
- [Docs: Spring Boot Reference & Spring Modulith](https://docs.spring.io/spring-boot/reference/)
  Official Spring Boot documentation covering IoC/DI, Virtual Threads (`spring.threads.virtual.enabled=true`), `@Transactional` proxies, and modular event publication. Use for: Part 2 (L0024–L0033).
- [Docs: Resilience4j User Guide](https://resilience4j.readme.io/docs/getting-started-3)
  Official reference on CircuitBreaker, Retry, RateLimiter, Bulkhead, and Spring AOP aspect ordering. Use for: Part 2 (L0031, L0033).

- [Catalog: Code Smells — Refactoring.Guru](https://refactoring.guru/refactoring/smells)
  The vocabulary for spotting a problem before you reach for a pattern. Use for: L0040.
- [Guide: Build an Offline-First App — Android Developers](https://developer.android.com/topic/architecture/data-layer/offline-first)
  Official guidance on local-first reads, queued writes and sync. Use for: L0019, L0021.
- [Sample: Now in Android](https://github.com/android/nowinandroid)
  A complete, modular, tested app by the Android team. Read it beside L0019–L0023 and look for the patterns.
- [Catalog: Microservice Patterns — microservices.io](https://microservices.io/patterns/data/saga.html)
  Saga, transactional outbox and related patterns. Use for: L0029, L0030.

- [OWASP API Security: Broken Object Level Authorization](https://owasp.org/API-Security/editions/2023/en/0xa1-broken-object-level-authorization/)
  The most common serious API flaw. Use for: L0042.
- [Martin Fowler: Parallel Change](https://martinfowler.com/bliki/ParallelChange.html) & [Google AIP-180](https://google.aip.dev/180)
  Changing APIs and schemas without breaking clients. Use for: L0043.
- [Spring Guide: Building a RESTful Web Service](https://spring.io/guides/gs/rest-service)
  The shortest official introduction. Use for: L0041.

## Wisdom (Communities)

- [Kotlin Official Slack (`kotlinlang`)](https://slack.kotlinlang.org/) — [Community Portal](https://kotlinlang.org/community/)
  Active `#android`, `#coroutines`, and `#multiplatform` channels for real-world architecture critiques.
- `r/androiddev`, `r/Kotlin`, & `r/java` / `r/SpringBoot` (Reddit)
  Practitioner discussions on Jetpack Compose, Spring Boot Virtual Threads, transaction pitfalls, and senior system-design prep.
