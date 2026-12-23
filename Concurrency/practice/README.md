# Practice project: real threads, real tests

The browser labs are single-threaded models. Here the races and deadlocks are real.

1. Open this folder in Android Studio or IntelliJ, or use the terminal.
2. Pick an exercise in `src/exercises` and replace the `TODO`.
3. Run its tests, for example: `./gradlew test --tests '*ThreadBasics*'`
4. Stuck or finished? Compare with the same file in `src/solutions`.
   To see the answers pass: `./gradlew test -Psolution`

Every exercise starts with at least one failing test. That is expected. Needs JDK 21 or newer.

## Foundations (`foundations`)

| Exercise | Lesson | Language |
|---|---|---|
| `Dashboard` | Bridge A: Coroutine Basics | Kotlin |
| `ThreadBasics` | 30: Threads and Runnable | Java |
| `BoundedBuffer` | 31: Monitors and Conditions | Java |
| `Pools` | 32: Executors | Kotlin |
| `HitCounter` | 33: Concurrent Collections | Kotlin |
| `Bank` | 34: Deadlocks | Kotlin |

## Mid-level Android (`mobile`)

| Exercise | Lesson |
|---|---|
| `MiniLooper` | 35: Looper and MessageQueue |
| `Watchdog` | 36: ANRs |
| `Adapters` | 37: Old Code to Coroutines |
| `TokenStore` | 39: Android Tickets |
| `ImageLoader` | 40: Project SnapLoad |

## Mid-level backend (`backend`)

These start a real PostgreSQL by themselves. The first run downloads it.

| Exercise | Lesson |
|---|---|
| `Payments` | 38: Idempotency |
| `TicketShop` | 41: SQL Isolation |
| `HotCache` | 42: Cache Stampedes |
| `Bulkhead` | 43: Backend Tickets |

`IsolationDemoTest` has nothing to fix. Read it next to Lesson 41.

## Senior (`senior`)

| Exercise | Lesson |
|---|---|
| `TreiberStack` | 45: Prove It, checked with Lincheck |
| `ReviewMe` | 46: Code Review |
| `Interview` | 48: Interview Practice |

## Tools (`proof`)

| Command | What it shows | Lesson |
|---|---|---|
| `./gradlew :proof:mystery -Pcase=1` (also 2, 3) | A program that hangs. Find out why with `jcmd`. | 44 |
| `./gradlew :proof:jcstress` | The "impossible" result of two reordered writes | 45 |
| `./gradlew :proof:jmh1` and `:proof:jmh8` | Three counters with 1 and with 8 threads | 45 |
