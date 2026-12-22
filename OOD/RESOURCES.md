# Object-Oriented Design & Low-Level Design Resources

## Knowledge

- [Guide: Low-Level Design in a Hurry — Hello Interview](https://www.hellointerview.com/learn/low-level-design/in-a-hurry/introduction)
  How the round is run and paced, plus worked problems. Use for: `0000`, and extra problems after each mock.
- [Article: Meta's AI-Enabled Coding Interview — Hello Interview](https://www.hellointerview.com/blog/meta-ai-enabled-coding)
  Format, tools and candidate reports. Use for: rounds that start from an existing codebase.
- [Article: Mobile System Design Exercise, Image Library — ProAndroidDev](https://proandroiddev.com/mobile-system-design-exercise-image-library-83999eb0ad3c)
  A worked Android library design. Use for: `0017`.
- [Catalog: Design Patterns — Refactoring Guru](https://refactoring.guru/design-patterns)
  Short, illustrated pattern pages. Use for: looking up a pattern quickly (`0016`).

- [Book: _Patterns of Enterprise Application Architecture_ — Martin Fowler](https://martinfowler.com/books/eaa.html)
  Foundational reference on enterprise domain patterns. Use for: Rich Domain Model, Value Object (`Money`), Unit of Work, Optimistic Offline Lock, and Plugin/Registry seams.
- [Article: "AnemicDomainModel" — Martin Fowler (Bliki)](https://martinfowler.com/bliki/AnemicDomainModel.html)
  Canonical critique of getter/setter data bags with externalized service proceduralism. Use for: Lesson 0001 invariant encapsulation defense.
- [Book: _Domain-Driven Design: Tackling Complexity in the Heart of Software_ — Eric Evans](https://www.domainlanguage.com/ddd/)
  Primary source on tactical DDD modeling. Use for: Entities vs. Value Objects, Specification pattern (`0003`), Aggregate Root boundaries (`0010`), and Domain Events.
- [Book: _Design Patterns: Elements of Reusable Object-Oriented Software_ — Gamma, Helm, Johnson, Vlissides (GoF)](https://en.wikipedia.org/wiki/Design_Patterns)
  Original catalog of compositional object patterns. Use for: Strategy (`0002`), Composite & Command (`0003`), State (`0004`), Chain of Responsibility (`0012`), and Observer (`0013`).
- [Book: _Java Concurrency in Practice_ — Brian Goetz et al.](https://jcip.net/)
  Gold-standard text on thread-safe object construction. Use for: Check-then-act races, `ReentrantReadWriteLock`, lock-order deadlock avoidance (`0005`), and atomic CAS (`0011`).
- [Book: _Release It! Design and Deploy Production-Ready Software_ (2nd Ed.) — Michael T. Nygard](https://pragprog.com/titles/mnee2/release-it-second-edition/)
  Definitive engineering text on stability patterns. Use for: Single-probe `HALF_OPEN` Circuit Breakers, Bulkheads, and fast-fail timeouts (`0012`).
- [Book: _Designing Data-Intensive Applications_ — Martin Kleppmann](https://dataintensive.net/)
  Authoritative bridge between local state and distributed reliability. Use for: Optimistic concurrency version numbers, linearizability vs. idempotency, and event logs (`0010`, `0015`).
- [Pattern Catalog: _Microservices Patterns_ (Transactional Outbox & Saga) — Chris Richardson](https://microservices.io/patterns/data/saga.html)
  Production blueprints for cross-service consistency without 2PC. Use for: Transactional Outbox (`0010`) and Orchestrated Saga reverse compensations (`0015`).
- [Engineering Blog: "Designing robust and predictable APIs with idempotency" — Stripe Engineering](https://stripe.com/blog/idempotency)
  Real-world architecture for atomic request deduplication, in-flight locks, and safe retries. Use for: Reservation holds (`0007`) and NexusFlow idempotency (`0015`).
- [Engineering Blog: "Scaling your API with rate limiters" — Stripe Engineering](https://stripe.com/blog/rate-limiters)
  Production breakdown of Token Bucket burst control and load shedding. Use for: Lazy mathematical refill and multi-tenant rate limiting (`0011`).
- [Engineering Blog: "H3: Uber's Hexagonal Hierarchical Spatial Index" — Uber Engineering](https://www.uber.com/blog/h3/)
  Real-world geospatial partitioning for sub-millisecond driver-rider matching. Use for: Spatial cell indexing and `gridDisk` (formerly k-ring) neighbor search (`0013`).
- [Official Docs: Kotlin 2.5 Language Reference (Data Classes, Sealed Interfaces & Inline Value Classes)](https://kotlinlang.org/docs/inline-classes.html)
  Primary reference for your #1 interview language. Use for: `@JvmInline value class`, `data object` FSM states, and K2 idioms across all modules.
- [Official Docs: Python 3.15 Free-Threaded Mode (PEP 703 / PEP 779) & `dataclasses`](https://docs.python.org/3/howto/free-threading-python.html)
  Primary reference for Python concurrency in 2027. Use for: `@dataclass(frozen=True, slots=True)`, `Protocol`, and why explicit locks are mandatory under no-GIL builds.
- [Official Docs: Java 25 LTS — Records, Sealed Types, Virtual Threads & Scoped Values (JEP 506)](https://openjdk.org/projects/jdk/25/)
  Primary reference for modern enterprise Java interviews. Use for: Compact record constructors, exhaustive pattern `switch`, `SequencedMap`, and `ScopedValue` context propagation.

## Wisdom (Communities)

- [r/softwarearchitecture](https://www.reddit.com/r/softwarearchitecture/)
  Practitioner community debating domain boundaries, DDD trade-offs, and over-engineering vs. pragmatism. Use for: Stress-testing aggregate boundary and pattern choices.
- [LeetCode Discuss — Object-Oriented Design & System Design Interview Experiences](https://leetcode.com/discuss/interview-question?currentPage=1&orderBy=hot&query=low+level+design)
  Recent candidate debriefs from Google, Meta, Amazon, Uber, Stripe, and Airbnb LLD rounds. Use for: Tracking current prompts and formats; each post is one person's account.
- [Pramp / Exponent Peer Mock Interviews](https://www.tryexponent.com/practice)
  Live 45-minute peer mock sessions under real verbal and whiteboard pressure. Use for: Practicing verbal pacing after completing the blank-whiteboard mock labs (`0008`, `0014`).

## Gaps

- Public benchmarks on how specific companies score AI-copilot prompting during 2027 LLD loops continue to evolve rapidly; rely on live peer mocks and recent LeetCode Discuss debriefs to calibrate company-specific AI tool policies before each loop.
