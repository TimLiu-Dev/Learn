from lesson import q
C=dict(
 slug='executors-blockingqueue-scheduling-completablefuture', key='cm2027_lesson_32', tags='core springboot android', badge='POOLS',
 title='Lesson 32 — Executors, BlockingQueue and CompletableFuture', short='Lesson 32 · Executors',
 eyebrow='Foundations · Lesson 32', h1='Executors, <code>BlockingQueue</code> and <code>CompletableFuture</code>',
 sub='Creating a thread per task is slow and has no limit. An executor reuses a few threads and queues the rest. By the end you can configure one that survives overload, and shut it down without losing work.',
 summary='What a pool does with your 101st task. Queues, rejection, scheduling, futures and clean shutdown.',
 practice='open <code>practice/</code>, fix <code>src/exercises/kotlin/foundations/Pools.kt</code>, then run <code>./gradlew test --tests \'*Pools*\'</code>.',
 ask='<em>"How do I pick the queue size for my pool?"</em>',
 sources='''<p style="margin-top:0;"><strong>Read this one:</strong> the class description of <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ThreadPoolExecutor.html" target="_blank" rel="noopener"><code>ThreadPoolExecutor</code></a>. It is one of the best pages in the Java docs.</p>
        <p>Then keep these as references: <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/BlockingQueue.html" target="_blank" rel="noopener"><code>BlockingQueue</code></a>, <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ScheduledExecutorService.html" target="_blank" rel="noopener"><code>ScheduledExecutorService</code></a> and <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/CompletableFuture.html" target="_blank" rel="noopener"><code>CompletableFuture</code></a>. Lesson 04 explains work stealing and coroutine dispatchers.</p>''',
 model='''      <h2>What Happens to Your Next Task?</h2>
      <p class="section-lead">A <code>ThreadPoolExecutor</code> asks four questions, always in this order. Most people guess the middle two the wrong way round.</p>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Question</th><th>If yes</th></tr></thead>
          <tbody>
            <tr><td>1. Fewer than <code>corePoolSize</code> threads?</td><td>Start a new thread</td></tr>
            <tr><td>2. Room in the queue?</td><td><strong>Queue it</strong></td></tr>
            <tr><td>3. Fewer than <code>maximumPoolSize</code> threads?</td><td>Start an extra thread</td></tr>
            <tr><td>4. None of these?</td><td>Reject it, using the handler you chose</td></tr>
          </tbody>
        </table>
      </div>
      <div class="callout warn"><strong>What this means:</strong> extra threads appear only when the queue is <em>full</em>. With an unbounded queue that never happens, so <code>maximumPoolSize</code> does nothing and waiting tasks pile up until memory runs out. <code>Executors.newFixedThreadPool(n)</code> has exactly that queue. <code>newCachedThreadPool()</code> has the opposite problem: no limit on threads.</div>
      <div class="two-col" style="margin-top:18px;">
        <div class="card">
          <h3 style="margin-top:0; color:var(--accent);">When it is full</h3>
          <p style="color:var(--text-muted); margin-bottom:0;"><code>AbortPolicy</code> (the default) throws <code>RejectedExecutionException</code>. <code>CallerRunsPolicy</code> makes the submitting thread do the task, which slows down the source of the work. Never use it from Android's main thread. The two discard policies drop tasks silently.</p>
        </div>
        <div class="card">
          <h3 style="margin-top:0; color:var(--purple);">How many threads?</h3>
          <p style="color:var(--text-muted); margin-bottom:0;">For computing: about the number of cores. For waiting on I/O: start from <code>cores × (1 + wait time ÷ compute time)</code>, then load test. A database pool may be the real limit, whatever this formula says.</p>
        </div>
      </div>
      <h3>BlockingQueue: three ways to insert</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>When full or empty</th><th>Insert</th><th>Remove</th></tr></thead>
          <tbody>
            <tr><td>Waits</td><td><code>put(x)</code></td><td><code>take()</code></td></tr>
            <tr><td>Gives up after a time limit</td><td><code>offer(x, time, unit)</code></td><td><code>poll(time, unit)</code></td></tr>
            <tr><td>Answers at once</td><td><code>offer(x)</code> → <code>false</code></td><td><code>poll()</code> → <code>null</code></td></tr>
            <tr><td>Throws</td><td><code>add(x)</code></td><td><code>remove()</code></td></tr>
          </tbody>
        </table>
      </div>
      <h3>Two silent failures</h3>
      <p><strong><code>submit()</code> hides exceptions.</strong> They are stored in the <code>Future</code>, and if nobody calls <code>get()</code>, nobody finds out. <strong>A repeating task that throws once never runs again</strong>, also without a message. Catch and log inside the task.</p>''',
 sim_h='Core 1, Queue 1, Max 2: Send Four Tasks', sim_lead='No task finishes while you watch. Predict where each one goes.',
 sim={
  'bounded':dict(label='Bounded queue',lanes=['Thread 1','Queue','Thread 2'],verdict='The queue filled before the second thread was created. Task 4 was refused quickly.',steps=[
   dict(slots=[['ta','task 1'],None,None],msg='Task 1: below core size, so start a thread.'),
   dict(slots=[None,['sw','task 2'],None],msg='Task 2: core is full and the queue has room, so it waits.'),
   dict(slots=[None,None,['tb','task 3']],type='warn',msg='Task 3: the queue is full, so an extra thread starts. Task 3 runs BEFORE task 2.'),
   dict(slots=[None,None,['bad','task 4 ✗']],type='bad',msg='Task 4: threads and queue are full, so it is rejected.')]),
  'unbounded':dict(label='newFixedThreadPool(1)',lanes=['Thread 1','Queue (no limit)','Memory'],verdict='Nothing is ever refused, so overload shows up as delay and then OutOfMemoryError.',steps=[
   dict(slots=[['ta','task 1'],None,['io','low']],msg='Task 1 runs.'),
   dict(slots=[None,['sw','tasks 2–4'],['io','low']],msg='Everything else is queued. No other thread will ever start.'),
   dict(slots=[None,['sw','+50,000'],['sw','rising']],type='warn',msg='Tasks arrive faster than one thread can finish them.'),
   dict(slots=[None,['bad','+500,000'],['bad','OOM']],type='bad',msg='The queue uses all of the memory and the process dies.')]),
  'caller':dict(label='CallerRunsPolicy',lanes=['Thread 1','Queue','Caller'],verdict='The sender was slowed to the speed of the pool. This is simple backpressure.',steps=[
   dict(slots=[['ta','task 1'],None,['io','submit']],msg='Core 1, max 1, queue 1. Task 1 runs.'),
   dict(slots=[None,['sw','task 2'],['io','submit']],msg='Task 2 is queued.'),
   dict(slots=[None,None,['ta','runs task 3']],type='good',msg='No room, so the caller runs task 3 itself.'),
   dict(slots=[['ta','task 2'],['idle','empty'],['idle','busy']],type='good',msg='While the caller is busy it cannot submit more, and the pool catches up.')])},
 compare=[
  ('Pattern 1: Put a limit on everything','TRAP: hidden unbounded queue','''val pool = Executors.newFixedThreadPool(8)
// 1 million queued tasks? Accepted.''','PATTERN: bounded, with a policy','''val pool = ThreadPoolExecutor(
    8, 8, 0L, TimeUnit.MILLISECONDS,
    ArrayBlockingQueue(200),
    ThreadPoolExecutor.CallerRunsPolicy(),
)'''),
  ('Pattern 2: Keep a repeating task alive','TRAP: one failure ends it for good','''scheduler.scheduleAtFixedRate(
    { refreshPrices() }, // throws once: never runs again
    0, 30, TimeUnit.SECONDS,
)''','PATTERN: catch inside the task','''scheduler.scheduleWithFixedDelay({
    try {
        refreshPrices()
    } catch (e: Exception) {
        log.error("Refresh failed", e)
    }
}, 0, 30, TimeUnit.SECONDS)
// FixedDelay waits 30s AFTER each run ends.'''),
  ('Pattern 3: Combine results without blocking','TRAP: get() in the middle','''User u = userFuture.get();   // blocks a thread
List<Order> o = orderFuture.get();
return new Page(u, o);''','PATTERN: compose, time out, name the pool','''CompletableFuture<User> user =
    supplyAsync(() -> api.user(id), ioPool);
CompletableFuture<List<Order>> orders =
    supplyAsync(() -> api.orders(id), ioPool);

return user.thenCombine(orders, Page::new)
    .orTimeout(2, TimeUnit.SECONDS);
// Without ioPool it uses the shared common pool.
// orTimeout fails the future. It does not stop
// the HTTP calls that are still running.''')],
 after_compare='''      <div class="callout tip"><strong>In Kotlin code you own,</strong> prefer <code>async</code>/<code>await</code>: they cancel siblings and read top to bottom. You still need this lesson, because <code>Dispatchers</code>, OkHttp, WorkManager and Spring all run on executors. Convert one with <code>pool.asCoroutineDispatcher()</code>.</div>''',
 labs=[
  dict(card=('LAB 32.1 · POOL RULES','Where Does the Task Go?','Implement <code>place({ threads, core, max, queued, capacity })</code>.','Every current thread is busy. Return <code>"core thread"</code>, <code>"queue"</code>, <code>"extra thread"</code> or <code>"reject"</code>. An unbounded queue has <code>capacity: Infinity</code>.','lab_32_1_place.js'),
   fn='place',starter='function place({ threads, core, max, queued, capacity }) {\n  if (threads < core) return "core thread";\n  // BUG: most people guess this order\n  if (threads < max) return "extra thread";\n  if (queued < capacity) return "queue";\n  return "reject";\n}',
   hints=['Look at the four questions in the mental model again.','The pool prefers waiting in the queue over creating extra threads.','Swap the two middle checks.'],
   solution='function place({ threads, core, max, queued, capacity }) {\n  if (threads < core) return "core thread";\n  if (queued < capacity) return "queue";\n  if (threads < max) return "extra thread";\n  return "reject";\n}',
   kotlin='val pool = ThreadPoolExecutor(1, 2, 30, TimeUnit.SECONDS, ArrayBlockingQueue(1))\nrepeat(4) { n ->\n    try {\n        pool.execute { Thread.sleep(1_000) }\n        println("task ${n + 1}: threads=${pool.poolSize} queued=${pool.queue.size}")\n    } catch (e: RejectedExecutionException) {\n        println("task ${n + 1}: rejected")\n    }\n}\npool.shutdown()',
   tests='''async (fn) => runTestCases([
          { name: 'Below core size: a new thread', run: () => assertEq(fn({ threads: 0, core: 2, max: 4, queued: 0, capacity: 10 }), 'core thread') },
          { name: 'Core is busy: queue first', run: () => assertEq(fn({ threads: 2, core: 2, max: 4, queued: 0, capacity: 10 }), 'queue') },
          { name: 'Queue is full: an extra thread', run: () => assertEq(fn({ threads: 2, core: 2, max: 4, queued: 10, capacity: 10 }), 'extra thread') },
          { name: 'Everything is full: reject', run: () => assertEq(fn({ threads: 4, core: 2, max: 4, queued: 10, capacity: 10 }), 'reject') },
          { name: 'With an unbounded queue, max is never used', run: () => assertEq(fn({ threads: 2, core: 2, max: 999, queued: 1000000, capacity: Infinity }), 'queue') }
        ])'''),
  dict(card=('LAB 32.2 · DEADLINE','Keep What Arrived in Time','Implement <code>fetchAllOrNull(tasks, timeoutMs)</code>.','Start every task at once. Return results in task order. A task that fails, or is not finished after <code>timeoutMs</code>, gives <code>null</code>. All tasks share <strong>one</strong> deadline.','lab_32_2_deadline.js'),
   fn='fetchAllOrNull',starter='async function fetchAllOrNull(tasks, timeoutMs) {\n  // BUG: one after another, no deadline, and one failure loses everything\n  const results = [];\n  for (const task of tasks) results.push(await task());\n  return results;\n}',
   hints=['Create one deadline promise that resolves to null after timeoutMs, and share it.','Turn a failure into null with .catch(() => null).','Promise.all(tasks.map((t) => Promise.race([t().catch(() => null), deadline])))'],
   solution='async function fetchAllOrNull(tasks, timeoutMs) {\n  const deadline = new Promise((r) => setTimeout(() => r(null), timeoutMs));\n  return Promise.all(\n    tasks.map((task) => Promise.race([task().catch(() => null), deadline]))\n  );\n}',
   kotlin='fun <T> fetchAllOrNull(\n    pool: ExecutorService, tasks: List<Callable<T>>, timeoutMs: Long,\n): List<T?> =\n    pool.invokeAll(tasks, timeoutMs, TimeUnit.MILLISECONDS)\n        .map { runCatching { it.get() }.getOrNull() }\n// invokeAll also cancels (interrupts) whatever is late.',
   tests='''async (fn) => {
          const after = (ms, v) => async () => { await new Promise((r) => setTimeout(r, ms)); return v; };
          return runTestCases([
            { name: 'Keeps task order', run: async () => assertDeepEq(await fn([after(20, 'a'), after(1, 'b')], 200), ['a', 'b']) },
            { name: 'A failure becomes null', run: async () => assertDeepEq(await fn([after(1, 'a'), async () => { throw new Error('boom'); }, after(1, 'c')], 200), ['a', null, 'c']) },
            { name: 'A late task becomes null', run: async () => assertDeepEq(await fn([after(1, 'a'), after(600, 'late')], 60), ['a', null]) },
            { name: 'Tasks overlap and share one deadline', run: async () => { const t0 = performance.now(); await fn([after(600, 1), after(600, 2), after(600, 3)], 80); const ms = performance.now() - t0; assertEq(ms < 200, true, `Took ${Math.round(ms)}ms`); } }
          ]);
        }'''),
  dict(card=('LAB 32.3 · SHUTDOWN','Finish, Then Force','Implement <code>shutdownGracefully(pool, seconds)</code>.','Stop accepting tasks, then wait up to <code>seconds</code>. If tasks remain, call <code>shutdownNow()</code>. Return <code>"clean"</code> or <code>"forced"</code>. If waiting itself fails, force the shutdown and rethrow.','lab_32_3_shutdown.js'),
   fn='shutdownGracefully',starter='async function shutdownGracefully(pool, seconds) {\n  pool.shutdownNow(); // BUG: interrupts running tasks and drops queued ones\n  return "clean";\n}',
   hints=['pool.shutdown() stops new tasks but lets existing ones finish.','await pool.awaitTermination(seconds) returns true when everything finished in time.','Wrap the wait in try/catch. In catch, call pool.shutdownNow() and throw the error again.'],
   solution='async function shutdownGracefully(pool, seconds) {\n  pool.shutdown();\n  try {\n    if (await pool.awaitTermination(seconds)) return "clean";\n    pool.shutdownNow();\n    return "forced";\n  } catch (err) {\n    pool.shutdownNow();\n    throw err;\n  }\n}',
   kotlin='fun ExecutorService.shutdownGracefully(seconds: Long): Boolean {\n    shutdown()\n    try {\n        if (awaitTermination(seconds, TimeUnit.SECONDS)) return true\n        shutdownNow() // interrupts, so tasks must respond (Lesson 30)\n        return false\n    } catch (e: InterruptedException) {\n        shutdownNow()\n        Thread.currentThread().interrupt()\n        return false\n    }\n}',
   tests='''async (fn) => {
          const pool = (result) => { const log = []; return { log, shutdown() { log.push('shutdown'); }, async awaitTermination(s) { log.push('await ' + s); if (result instanceof Error) throw result; return result; }, shutdownNow() { log.push('now'); } }; };
          return runTestCases([
            { name: 'Finishes cleanly without forcing', run: async () => { const p = pool(true); assertEq(await fn(p, 5), 'clean'); assertDeepEq(p.log, ['shutdown', 'await 5']); } },
            { name: 'Forces after the time limit', run: async () => { const p = pool(false); assertEq(await fn(p, 5), 'forced'); assertDeepEq(p.log, ['shutdown', 'await 5', 'now']); } },
            { name: 'Forces and rethrows if interrupted', run: async () => { const p = pool(new Error('interrupted')); let msg = ''; try { await fn(p, 5); } catch (err) { msg = err.message; } assertEq(msg, 'interrupted'); assertDeepEq(p.log, ['shutdown', 'await 5', 'now']); } }
          ]);
        }''')],
 quizzes=[
  q('1. This pool gets 50 long tasks at once. How many threads run?','new ThreadPoolExecutor(\n    4, 20, 60, TimeUnit.SECONDS,\n    new LinkedBlockingQueue<>()); // no capacity',['Four, because the queue never becomes full','Twenty, because that is the maximum size','Fifty, because every task gets a thread','Ten, because the queue holds the others'],0,['Extra threads start only when the queue refuses a task. This one accepts everything.','The maximum applies only once the queue is full, which never happens here.','A pool never exceeds its maximum size.','The queue holds the 46 tasks that the four threads are not running.']),
  q('2. A price refresh runs every 30 seconds. It stopped at 02:14 with no error in the log. What is the likely cause?','',['The scheduler ran out of threads at night','The queue rejected the task when it was full','The task threw, which cancels all later runs','The clock change confused the fixed schedule'],2,['It would resume once a thread became free.','A repeating task is not resubmitted by you, and a rejection would throw.','One uncaught exception ends the schedule, and it is kept silently in the ScheduledFuture. Catch and log inside.','The scheduler uses elapsed time, not the wall clock.']),
  q('3. <code>pool.submit { error("boom") }</code> prints nothing. Where did the exception go?','',['It was printed by the default handler instead','It was stored inside the returned Future','It was thrown to the thread that submitted','It was dropped because the pool restarted'],1,['That happens with execute(), not with submit().','Call get() on it and you receive an ExecutionException. If you ignore the Future, use execute() or log inside the task.','The submitter has already moved on.','Pools do not restart on a failure.']),
  q('4. When is <code>CallerRunsPolicy</code> a bad choice?','',['When the tasks are submitted by a server loop','When the queue has a small fixed capacity','When several producers share the same pool','When the tasks are submitted by the UI thread'],3,['Slowing that loop is usually exactly what you want.','That is when it is useful.','Each producer slows down on its own, which works well.','The caller would run the slow task itself, and the app would freeze. Reject or drop there instead.']),
  q('5. <code>future.orTimeout(2, SECONDS)</code> fires. What happens to the HTTP call inside it?','',['It is interrupted and its connection is closed','It keeps running, and its result is ignored','It is retried once with the same time limit','It moves to the common pool and continues'],1,['CompletableFuture never interrupts the thread doing the work.','Only the future fails. Set timeouts on the HTTP client as well, or slow calls will fill the pool.','Nothing is retried unless you write it.','Work does not move between pools.'])])
