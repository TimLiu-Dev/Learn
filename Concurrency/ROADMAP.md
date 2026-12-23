# Roadmap

Built one module at a time. Each is checked before the next starts. Order inside the course is set in `tools/path.py`.

## Batch 1: Foundations (done 2026-12-22)
- [x] `practice/` project: real threads, 6 exercises, 15 tests
- [x] 30 Threads, Runnable, interruption
- [x] 31 wait/notify, Condition, read-write locks
- [x] 32 Executors, BlockingQueue, scheduling, CompletableFuture
- [x] 33 Concurrent collections, LongAdder, false sharing
- [x] 34 On the Job: deadlocks
- [x] Stage 1 exam and the "Which tool?" sheet

## Batch 2: Mid-level (done 2026-12-22)
Android
- [x] 35 Looper, Handler, MessageQueue, HandlerThread, sync barriers, Android 17's lock-free queue
- [x] 36 Binder threads, ANRs, StrictMode, Perfetto
- [x] 37 Moving old code to coroutines: AsyncTask, callbacks, RxJava
- [x] 38 On the Job: idempotency end to end
- [x] 39 On the Job: Android tickets (stale search, rotation, token refresh, leaks, flaky tests). Include debounce vs throttle, Paging, WebSockets, OkHttp Dispatcher and Authenticator.
- [x] 40 Project: SnapLoad
- [x] Practice exercises and exam

Backend
- [x] 41 SQL isolation, row locks, database deadlocks
- [x] 42 Redis, cache stampedes, sagas
- [x] 43 On the Job: backend tickets (overselling, pool exhaustion, cron on every server, retry storms). Include leader election, deadlines, load shedding, ordering, "exactly once".
- [x] Rework 0020 PulseQueue as the mid-level backend project
- [x] Split Stage 4 into mid and senior backend
- [x] Practice exercises and exam

## Batch 3: Senior (done 2026-12-22)
- [x] 44 Debugging: thread dumps, JFR, coroutine dumps, leaks
- [x] 45 Proof and measurement: JCStress, Lincheck, JMH, load tests, Amdahl's and Little's laws
- [x] 46 On the Job: code review
- [x] 47 On the Job: incidents and design docs. Include tracing across services.
- [x] 48 Interview practice
- [x] Merge the virtual-thread overlap in 0017 and 0021
- [x] Fix labs 2.2 and 20.1, which accept wrong answers
- [x] Kotlin Multiplatform note, security races, parallel streams, `select`
- [x] Senior exams

## Batch 4: Optional, Beyond the JVM (done 2026-12-22)
- [x] 49 Linux kernel
- [x] 50 C++ and the NDK
- [x] 51 GPU
- [x] 52 Raft
- [x] 53 Other languages
