from lib import *
core=[
sec('Locks, monitors &amp; parallelism (L26, L27, L28)',[
 ('Read-write lock','<code>ReentrantReadWriteLock</code>: many readers or one writer'),
 ('Upgrade ★','read → write lock deadlocks; release first (downgrade is allowed)'),
 ('wait / notifyAll','hold the monitor; <code>while (!cond) wait()</code> ★ never <code>if</code> (spurious wakeups)'),
 ('Fork/Join','split until below a threshold, then compute; idle workers steal from others’ deques'),
 ('Parallel streams','large, easily split (array/ArrayList), CPU-bound, stateless, no blocking; common pool'),
 ('<code>ScopedValue</code> (25)','<code>ScopedValue.where(KEY, v).run(…)</code>: immutable, bounded; a <code>ThreadLocal</code> for virtual threads'),
],L(26)+' · '+L(27)+' · '+L(28)+' · <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ForkJoinPool.html">ForkJoinPool</a> · <a href="https://openjdk.org/jeps/506">JEP 506</a>'),
sec('Coroutines meet callbacks (L29)',[
 ('One callback','<code>suspendCancellableCoroutine { c -&gt; … c.resume(x) }</code> + <code>invokeOnCancellation { call.cancel() }</code>'),
 ('Many callbacks','<code>callbackFlow { register { trySend(it) }; awaitClose { unregister() } }</code>'),
 ('No <code>awaitClose</code> ★','<code>IllegalStateException</code>; the listener leaks'),
 ('Channel capacity','<code>Channel()</code> rendezvous (0) · <code>BUFFERED</code> (64) · <code>UNLIMITED</code> · <code>CONFLATED</code>'),
 ('Backpressure','<code>send</code> suspends when full'),
 ('Close','<code>close()</code>: receivers drain, then <code>for (x in ch)</code> ends'),
],L(29)+' · <a href="https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/callback-flow.html">callbackFlow</a> · <a href="https://kotlinlang.org/docs/channels.html">Channels</a>'),
]
elect=[sec('Lock-free (%s)'%E(7),[
 ('CAS loop','read → compute → <code>compareAndSet</code>, else retry; compute without side effects ★'),
 ('Progress','lock-free: someone finishes · wait-free: everyone, bounded steps · obstruction-free: alone'),
 ('ABA ★','A → B → A fools CAS: stamp it (<code>AtomicStampedReference</code>) or never reuse nodes'),
 ('Queue','<code>ConcurrentLinkedQueue</code> = Michael–Scott; <code>size()</code> O(n), not exact'),
 ('VarHandle modes','plain &lt; opaque &lt; release/acquire &lt; volatile'),
 ('False sharing','hot fields on one cache line (128 B on Apple silicon): pad / <code>@Contended</code>'),
 ('<code>LongAdder</code>','striped cells, fast increments; <code>sum()</code> isn’t an atomic snapshot'),
],'<a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/invoke/VarHandle.html">VarHandle</a> · <a href="https://www.cs.rochester.edu/~scott/papers/1996_PODC_queues.pdf">Michael &amp; Scott 1996</a> · <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/atomic/LongAdder.html">LongAdder</a>')]
apply('concurrency.html',core,elect,kicker_add=', plus elective '+E(7))
