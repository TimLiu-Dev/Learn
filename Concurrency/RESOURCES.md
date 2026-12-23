# Concurrency Engineering Resources

## Knowledge (Part 1 · Core, Kotlin, Android & Distributed)

- [Kotlin Coroutines Guide (Official JetBrains Docs)](https://kotlinlang.org/docs/coroutines-guide.html)
  Primary reference for structured concurrency, `CoroutineContext`, dispatchers, cancellation, channels, and Flow. Use for: Lessons 06–12.
- [Kotlin Coroutine Context and Dispatchers](https://kotlinlang.org/docs/coroutine-context-and-dispatchers.html)
  Canonical specification for `Dispatchers.Default`, `Dispatchers.IO`, `Main`, `withContext`, and `ThreadLocal.asContextElement`. Use for: Lessons 04, 09.
- [Kotlin Asynchronous Flow](https://kotlinlang.org/docs/flow.html)
  Official reference for cold flows, context preservation, `flowOn`, `buffer`, `conflate`, `StateFlow`, and `SharedFlow`. Use for: Lessons 11–12.
- [Android Developers: Best Practices for Coroutines in Android](https://developer.android.com/kotlin/coroutines/coroutines-best-practices)
  Official Android guidance on injecting dispatchers, main-safety, structured scopes, and avoiding `GlobalScope`. Use for: Lessons 07, 13–14.
- [Android Developers: Lifecycle-aware Coroutine Scopes & `repeatOnLifecycle`](https://developer.android.com/topic/libraries/architecture/coroutines)
  Authoritative guide on UI collection safety (`repeatOnLifecycle`, `collectAsStateWithLifecycle`) and `viewModelScope`. Use for: Lesson 14.
- [Android Developers: WorkManager Guide & `CoroutineWorker`](https://developer.android.com/topic/libraries/architecture/workmanager)
  Primary reference for deferrable, persistent background work surviving process death and Doze constraints. Use for: Lesson 16 & Project 3.
- [Android Developers: Room & SQLite WAL Mode](https://developer.android.com/training/data-storage/room)
  Official documentation on Room transactions, reactive DAO `Flow` queries, and SQLite Write-Ahead Logging concurrency. Use for: Lesson 15 & Project 3.
- [JSR-133: Java Memory Model and Thread Specification](https://jcp.org/en/jsr/detail?id=133)
  Formal specification of happens-before, `volatile`, `final` safe publication, and monitor locks on the JVM. Use for: Lessons 02–03.
- [JEP 444: Virtual Threads (OpenJDK)](https://openjdk.org/jeps/444)
  Primary specification for Java 21+ lightweight virtual threads and carrier thread mounting/unmounting. Use for: Lessons 17, 21.
- [Martin Kleppmann: "How to do distributed locking"](https://martin.kleppmann.com/2016/02/08/how-to-do-distributed-locking.html)
  Foundational critique explaining GC pauses, lease expiration races, and why fencing tokens at the storage layer are mandatory. Use for: Lesson 18 & Project 2.
- [CashApp Turbine & `kotlinx-coroutines-test`](https://github.com/cashapp/turbine)
  Industry-standard testing library and virtual-time patterns for deterministic Kotlin `Flow` verification. Use for: Lesson 13.

- [Coroutines basics (Kotlin docs)](https://kotlinlang.org/docs/coroutines-basics.html)
  Beginner introduction to `suspend`, `launch`, `async` and scopes. Use for: Bridge A.
- [Kotlin flows on Android](https://developer.android.com/kotlin/flow) and [StateFlow and SharedFlow](https://developer.android.com/kotlin/flow/stateflow-and-sharedflow)
  First introduction to Flow, with a direct StateFlow vs LiveData comparison. Use for: Bridge B, Lessons 11-12.
- [kotlinx.coroutines changelog](https://github.com/Kotlin/kotlinx.coroutines/blob/master/CHANGES.md)
  Check before trusting any coroutine API detail. 1.12 (RC in December 2026) deprecates `NonCancellable` in favour of `nonCancellable { }`.
- [User-initiated data transfer jobs](https://developer.android.com/develop/background-work/background-tasks/uidt) and [foreground service timeouts](https://developer.android.com/develop/background-work/services/fgs/timeout)
  Current limits on long uploads. Use for: Lesson 16.

## Knowledge (Part 2 · Java 21–25+ & Spring Boot Senior Backend 2027)

- [JEP 491: Synchronize Virtual Threads without Pinning (OpenJDK)](https://openjdk.org/jeps/491)
  Java 24 specification moving monitor locks from carrier threads to virtual threads, eliminating `synchronized` pinning. Use for: Lesson 21.
- [Spring Boot Reference: Virtual Threads & Task Execution](https://docs.spring.io/spring-boot/reference/features/task-execution-and-scheduling.html)
  Official Spring Boot documentation for `spring.threads.virtual.enabled=true`, `SimpleAsyncTaskExecutor`, `@Async`, and `TaskDecorator`. Use for: Lessons 21–22.
- [Spring Framework Reference: WebFlux & Reactive Core](https://docs.spring.io/spring-framework/reference/web/webflux.html)
  Official Reactor/WebFlux guide covering event-loop concurrency, `Schedulers.boundedElastic()`, and non-blocking backpressure. Use for: Lesson 23.
- [Spring Data JPA: Locking & Transactions](https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html)
  Canonical guide for `@Version` optimistic locking, `@Lock(LockModeType.PESSIMISTIC_WRITE)`, and HikariCP connection boundaries. Use for: Lesson 24 & Project 4.
- [Spring for Apache Kafka Reference](https://docs.spring.io/spring-kafka/reference/)
  Official documentation on `ConcurrentMessageListenerContainer`, partition concurrency, manual acks, and `@TransactionalEventListener` outbox patterns. Use for: Lesson 25 & Project 4.
- [Resilience4j Official Documentation](https://resilience4j.readme.io/docs)
  Primary guide for Bulkheads, Rate Limiters, Circuit Breakers, and Spring Boot graceful shutdown integration. Use for: Lesson 26 & Project 4.

- [JEP 543: Structured Concurrency](https://openjdk.org/jeps/543)
  Final in JDK 28 (March 2027). Preview in 25-27. Use for: Lesson 21.
- [Spring Framework: Resilience Features](https://docs.spring.io/spring-framework/reference/core/resilience.html)
  Built-in `@Retryable` and `@ConcurrencyLimit` since Spring 7. Use for: Lessons 24, 26.

## Knowledge (Threads, On the Job, Senior and Optional, added December 2026)

- [Java concurrency tutorial, `java.util.concurrent`](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/package-summary.html)
  Package overview, including the happens-before rules of each class. Use for: Lessons 30-33.
- [Little Book of Semaphores](https://greenteapress.com/wp/semaphores/)
  Free book with the classic problems. Use for: Lessons 31 and 48.
- [ANRs](https://developer.android.com/topic/performance/vitals/anr) and [JNI tips](https://developer.android.com/ndk/guides/jni-tips)
  Current limits and rules from Android. Use for: Lessons 36 and 50.
- [PostgreSQL: Transaction Isolation](https://www.postgresql.org/docs/current/transaction-iso.html)
  What each level really promises. Use for: Lesson 41.
- [`jcmd`](https://docs.oracle.com/en/java/javase/25/docs/specs/man/jcmd.html), [JCStress](https://github.com/openjdk/jcstress), [JMH samples](https://github.com/openjdk/jmh/tree/master/jmh-samples/src/main/java/org/openjdk/jmh/samples), [Lincheck](https://kotlinlang.org/docs/lincheck-guide.html)
  The tools for finding, proving and measuring. Use for: Lessons 44-45.
- [Google: how to do a code review](https://google.github.io/eng-practices/review/reviewer/) and [Postmortem Culture](https://sre.google/sre-book/postmortem-culture/)
  How teams work on hard problems. Use for: Lessons 46-47.
- [The Raft paper](https://raft.github.io/raft.pdf) and [EEVDF scheduler](https://docs.kernel.org/scheduler/sched-eevdf.html)
  Primary sources for the optional part. Use for: Lessons 49 and 52.

## Wisdom (Communities)

- [Kotlin Slack (`#coroutines` channel)](https://surveys.jetbrains.com/s3/kotlin-slack-sign-up)
  Direct discussions with JetBrains coroutines maintainers and senior Android/Kotlin engineers.
- [r/androiddev](https://www.reddit.com/r/androiddev/) & [r/java](https://www.reddit.com/r/java/)
  Engineering communities for production war stories, Compose/Room patterns, and Java Virtual Threads / Spring Boot benchmarks.
