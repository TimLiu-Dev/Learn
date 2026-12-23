# Concurrency Engineering Glossary

Canonical workspace terminology. Terms are promoted here once grounded in lessons and verified through practice; avoid listed aliases across all explainers and exercises.

## Terms

**Concurrency**:
Structuring a program to manage multiple tasks whose lifetimes overlap in time, even on a single CPU core.
_Avoid_: Multithreading, running in parallel

**Parallelism**:
Physically executing two or more computations at the exact same instant across multiple CPU cores.
_Avoid_: Async, concurrency

**OS Thread**:
A kernel-scheduled execution context within a process that shares the process heap and owns a dedicated call stack and register set.
_Avoid_: Lightweight thread, coroutine

**Coroutine**:
A user-space suspendable computation represented by a heap continuation object that switches cooperatively at suspension points on top of a dispatcher's thread pool.
_Avoid_: Green thread (when referring specifically to stackless Kotlin CPS coroutines), magic background task

**Preemptive Scheduling**:
Scheduler policy where the OS kernel interrupts a running thread at arbitrary CPU instructions via timer or hardware interrupts.
_Avoid_: Automatic yielding

**Cooperative Scheduling**:
Scheduling model where a running coroutine yields its underlying thread voluntarily only at explicit suspension or cancellation checkpoints.
_Avoid_: Thread preemption

**Race Condition**:
A correctness defect where program output depends on the timing or interleaving of concurrent operations accessing shared state without synchronization.
_Avoid_: Slow code, random bug

**Mutual Exclusion**:
An invariant guaranteeing that at most one execution unit holds a lock and executes a critical section at any instant.
_Avoid_: Thread-safety (too vague)

**Deadlock**:
Two or more tasks wait for each other in a circle, so none of them can ever continue.
_Avoid_: Freeze, hang (those are symptoms)

**Idempotent**:
Doing it twice has the same effect as doing it once.
_Avoid_: Safe (too vague), unique

**Check-then-act**:
A decision based on a value that another task can change before the decision is carried out. The most common race in real code.
_Avoid_: Timing issue

**Happens-before**:
The rule of the Java Memory Model which guarantees that one action is visible to another.
_Avoid_: Earlier (it is not about clock time)

**Backpressure**:
A slow consumer makes the producer wait, drop or fail, so that the queue cannot grow without limit.
_Avoid_: Buffering

**Starvation**:
A task could run, but others are always served first.
_Avoid_: Deadlock

**Cache stampede**:
Many requests reload the same expired key at the same moment.
_Avoid_: Cache miss (that is a single one)

**Fencing token**:
A number that grows with every new lock owner. Storage refuses a write that carries an older number.
_Avoid_: Lock ID (it has no order)

**Invariant**:
A rule about the data that must always be true, such as "the balance is never below 0".
_Avoid_: Requirement
