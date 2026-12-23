from lesson import q
C=dict(
 slug='on-the-job-deadlocks', key='cm2027_lesson_34', tags='core springboot android', badge='ON THE JOB',
 title='Lesson 34 — On the Job: Deadlocks in Real Code', short='Lesson 34 · On the Job: Deadlocks',
 eyebrow='Foundations · Lesson 34 · On the Job', h1='On the Job: Find, Fix and Prevent Deadlocks',
 sub='A ticket says: "Transfers sometimes hang. CPU is at 0%. A restart fixes it." By the end you can take a thread dump, name the cause, fix it, and write the test that keeps it fixed.',
 summary='A ticket, a real thread dump, and five deadlocks you will meet: locks, database rows, pools, <code>runBlocking</code> and <code>Mutex</code>.',
 practice='open <code>practice/</code>, fix <code>src/exercises/kotlin/foundations/Bank.kt</code>, then run <code>./gradlew test --tests \'*Bank*\'</code>. The broken version really deadlocks, and the test reports it after 5 seconds.',
 ask='<em>"Here is a thread dump from work, with names removed. Where is the deadlock?"</em>',
 sources='''<p style="margin-top:0;"><strong>Read this one:</strong> <a href="https://www.postgresql.org/docs/current/explicit-locking.html" target="_blank" rel="noopener">Explicit Locking (PostgreSQL docs)</a>, section "Deadlocks". The advice applies to any kind of lock.</p>
        <p>Then keep these as references: <a href="https://docs.oracle.com/javase/tutorial/essential/concurrency/deadlock.html" target="_blank" rel="noopener">Deadlock (Oracle's Java Tutorials)</a>, <a href="https://developer.android.com/topic/performance/vitals/anr" target="_blank" rel="noopener">ANRs (Android)</a> and <a href="https://docs.oracle.com/en/java/javase/25/docs/specs/man/jcmd.html" target="_blank" rel="noopener"><code>jcmd</code></a>.</p>''',
 model='''      <h2>Everyone Is Waiting for Someone</h2>
      <p class="section-lead">A deadlock is a <strong>circle of waiting</strong>. Transfer 1 holds account A and wants B. Transfer 2 holds B and wants A. Neither will ever move.</p>
      <p>It needs four things at once. Remove any one and it cannot happen:</p>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Needed</th><th>How to remove it</th></tr></thead>
          <tbody>
            <tr><td>Only one thread can hold the resource</td><td>Use immutable data, or give it a single owner</td></tr>
            <tr><td>Threads hold one while waiting for another</td><td>Take one lock at a time, and never call unknown code while holding one</td></tr>
            <tr><td>Nobody can take it away</td><td><code>tryLock</code> with a time limit, then release and retry</td></tr>
            <tr><td>The waiting forms a circle</td><td><strong>Always lock in the same order.</strong> This is the usual fix.</td></tr>
          </tbody>
        </table>
      </div>
      <h3>Step 1: take a thread dump</h3>
      <p>On a server or laptop, run <code>jcmd &lt;pid&gt; Thread.print</code>. This is real output from two transfers, shortened:</p>
<pre>Found one Java-level deadlock:
=============================
"transfer-1":
  waiting to lock monitor 0x0000007b79248a80 (object 0x0000007e79953740, ...),
  which is held by "transfer-2"
"transfer-2":
  waiting to lock monitor 0x0000007b79248b60 (object 0x0000007e79953730, ...),
  which is held by "transfer-1"

"transfer-1":
	at Dl.transfer(Dl.java:4)
	- waiting to lock &lt;0x0000007e79953740&gt;
	- locked &lt;0x0000007e79953730&gt;</pre>
      <p>Read it as: who <em>waits</em> for which address, and who has <em>locked</em> that address. On Android, an ANR trace in Play Console or <code>adb bugreport</code> shows the same information for your app.</p>
      <div class="callout warn"><strong>No "Found one Java-level deadlock"?</strong> You can still have one. The JVM detects circles of locks. It does not see waiting for a pool, a database row, or a suspended coroutine.</div>
      <h3>Five deadlocks you will meet</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Where</th><th>What you see</th><th>Fix</th></tr></thead>
          <tbody>
            <tr><td>Two locks, opposite order</td><td>Two <code>BLOCKED</code> threads, each naming the other</td><td>One global order, such as lowest ID first</td></tr>
            <tr><td>Database rows</td><td>PostgreSQL error <code>40P01</code>. The database cancels one transaction for you.</td><td>Update rows in ID order, and retry the cancelled transaction</td></tr>
            <tr><td>A pool waiting for itself</td><td>Every worker is <code>WAITING</code> in <code>Future.get()</code></td><td>Separate pools, or compose without blocking</td></tr>
            <tr><td><code>runBlocking</code> on the main thread</td><td>ANR, with main parked in <code>runBlocking</code></td><td><code>launch</code> or <code>suspend</code> instead</td></tr>
            <tr><td><code>Mutex</code> locked twice</td><td>A coroutine that never resumes, and idle threads</td><td>Split out a private function that expects the lock to be held</td></tr>
          </tbody>
        </table>
      </div>''',
 sim_h='Reproduce the Ticket', sim_lead='Predict the step at which nothing can move any more.',
 sim={
  'order':dict(label='Opposite order',lanes=['Transfer A→B','Transfer B→A','Account A','Account B'],verdict='A circle. Both wait forever at 0% CPU, just like the ticket.',steps=[
   dict(slots=[['ta','lock A'],None,['ta','held by 1'],None],msg='Transfer 1 locks account A.'),
   dict(slots=[None,['tb','lock B'],None,['tb','held by 2']],type='warn',msg='Transfer 2 locks account B.'),
   dict(slots=[['bad','wants B'],None,None,['tb','held by 2']],type='bad',msg='Transfer 1 wants B and waits.'),
   dict(slots=[None,['bad','wants A'],['ta','held by 1'],None],type='bad',msg='Transfer 2 wants A and waits. The circle is closed.')]),
  'fixed':dict(label='Lowest ID first',lanes=['Transfer A→B','Transfer B→A','Account A','Account B'],verdict='Both start with A, so one simply waits its turn.',steps=[
   dict(slots=[['ta','lock A'],None,['ta','held by 1'],None],msg='Transfer 1 locks A.'),
   dict(slots=[None,['idle','wants A'],None,None],type='good',msg='Transfer 2 also starts with A, and waits holding nothing.'),
   dict(slots=[['ta','lock B, move'],None,None,['ta','held by 1']],type='good',msg='B is free, so transfer 1 finishes and releases both.'),
   dict(slots=[None,['tb','lock A, B'],['tb','held by 2'],['tb','held by 2']],type='good',msg='Transfer 2 takes its turn.')]),
  'pool':dict(label='Pool waits for itself',lanes=['Worker 1','Worker 2','Queue'],verdict='No locks are involved, so the JVM reports no deadlock. Every worker waits for work that needs a worker.',steps=[
   dict(slots=[['ta','report 1'],['tb','report 2'],['idle','empty']],msg='Two reports fill a pool of two threads.'),
   dict(slots=[['ta','submit part'],['tb','submit part'],['sw','2 parts']],type='warn',msg='Each submits a sub-task to the SAME pool.'),
   dict(slots=[['bad','get()'],['bad','get()'],['bad','2 parts']],type='bad',msg='Both block on get(). No thread is left to run the parts.')])},
 compare=[
  ('Ticket 1: Transfers hang','TRAP: order depends on the caller','''fun transfer(from: Account, to: Account, amount: Long) {
    from.lock.withLock {
        to.lock.withLock { move(from, to, amount) }
    }
}''','PATTERN: one order for everyone','''fun transfer(from: Account, to: Account, amount: Long) {
    val (first, second) =
        if (from.id < to.id) from to to else to to from
    first.lock.withLock {
        second.lock.withLock { move(from, to, amount) }
    }
}'''),
  ('Ticket 2: The app freezes when opening settings','TRAP: main waits for main','''// Called on the main thread
fun loadName(): String = runBlocking {
    withContext(Dispatchers.Main) {
        nameField.text.toString()
    } // needs main, which is blocked right here
}''','PATTERN: suspend all the way up','''suspend fun loadName(): String =
    withContext(Dispatchers.Main) {
        nameField.text.toString()
    }

// Caller:
viewModelScope.launch { show(loadName()) }'''),
  ('Ticket 3: Sync never finishes','TRAP: Mutex is not reentrant','''private val mutex = Mutex()

suspend fun sync() = mutex.withLock {
    upload()
    refresh() // locks again: waits forever
}
suspend fun refresh() = mutex.withLock { load() }''','PATTERN: one locked door, private inside','''suspend fun sync() = mutex.withLock {
    upload()
    refreshLocked()
}
suspend fun refresh() = mutex.withLock { refreshLocked() }

/** Call only while holding [mutex]. */
private suspend fun refreshLocked() = load()''')],
 after_compare='''      <div class="callout tip"><strong>Prove it stays fixed.</strong> A deadlock test needs three things: many threads, both directions at once, and a <strong>time limit</strong>, so that a deadlock fails the test instead of hanging the build.</div>
      <div class="card">
        <h3 style="margin-top:0;">What to write in the pull request</h3>
        <p><strong>Cause:</strong> <code>transfer(A, B)</code> and <code>transfer(B, A)</code> took the two account locks in opposite order.</p>
        <p><strong>Fix:</strong> always lock the lower account ID first.</p>
        <p><strong>Proof:</strong> a new test runs 80,000 transfers in both directions. It fails before the change and passes after.</p>
        <p style="margin-bottom:0;"><strong>Still at risk:</strong> any new code that locks two accounts must use the same order. It is documented on <code>Account.lock</code>.</p>
      </div>''',
 labs=[
  dict(card=('LAB 34.1 · DETECT','Find the Circle','Implement <code>findDeadlock(waitsFor)</code>, which is what the JVM does for a thread dump.','<code>waitsFor</code> maps each waiting thread to the thread it waits for, such as <code>{ t1: "t2", t2: "t1" }</code>. Return the names in the circle, sorted, or <code>null</code>. Threads that only wait <em>behind</em> the circle are not part of it.','lab_34_1_detect.js'),
   fn='findDeadlock',starter='function findDeadlock(waitsFor) {\n  // BUG: only finds circles of exactly two\n  for (const t of Object.keys(waitsFor)) {\n    if (waitsFor[waitsFor[t]] === t) return [t, waitsFor[t]].sort();\n  }\n  return null;\n}',
   hints=['From each thread, follow waitsFor step by step and remember the path.','If the chain ends, that start is safe. If you reach a name already on the path, you found a circle.','The circle is path.slice(path.indexOf(current)). Anything before it is only waiting behind.'],
   solution='function findDeadlock(waitsFor) {\n  for (const start of Object.keys(waitsFor)) {\n    const path = [];\n    let current = start;\n    while (current && !path.includes(current)) {\n      path.push(current);\n      current = waitsFor[current];\n    }\n    if (current) return path.slice(path.indexOf(current)).sort();\n  }\n  return null;\n}',
   kotlin='val bean = ManagementFactory.getThreadMXBean()\nbean.findDeadlockedThreads()?.let { ids ->\n    bean.getThreadInfo(ids, true, true).forEach(::println)\n}\n// Works on servers. ManagementFactory does not exist on Android.',
   tests='''async (fn) => runTestCases([
          { name: 'Two threads', run: () => assertDeepEq(fn({ t1: 't2', t2: 't1' }), ['t1', 't2']) },
          { name: 'Three threads in a circle', run: () => assertDeepEq(fn({ a: 'b', b: 'c', c: 'a' }), ['a', 'b', 'c']) },
          { name: 'A long line is not a deadlock', run: () => assertEq(fn({ a: 'b', b: 'c', c: 'd' }), null) },
          { name: 'Leaves out threads waiting behind the circle', run: () => assertDeepEq(fn({ x: 'a', a: 'b', b: 'a' }), ['a', 'b']) }
        ])'''),
  dict(card=('LAB 34.2 · PREVENT','Lock in One Order','Implement <code>withAll(locks, block)</code>.','Each lock has <code>id</code>, <code>lock()</code> and <code>unlock()</code>. Lock in rising <code>id</code> order, run <code>block()</code>, return its result, then unlock in <strong>reverse</strong> order, even if it throws. Do not reorder the caller\'s array.','lab_34_2_order.js'),
   fn='withAll',starter='function withAll(locks, block) {\n  for (const l of locks) l.lock(); // BUG: the order depends on the caller\n  const result = block();\n  for (const l of locks) l.unlock();\n  return result;\n}',
   hints=['sort() changes the array it is called on, so copy it first.','const ordered = [...locks].sort((a, b) => a.id - b.id);','Put the unlocks in finally, looping over ordered.reverse().'],
   solution='function withAll(locks, block) {\n  const ordered = [...locks].sort((a, b) => a.id - b.id);\n  for (const l of ordered) l.lock();\n  try {\n    return block();\n  } finally {\n    for (const l of ordered.reverse()) l.unlock();\n  }\n}',
   kotlin='-- The same rule in SQL: lock both rows in ID order first.\nSELECT id, balance FROM accounts\nWHERE id IN (7, 3)\nORDER BY id\nFOR UPDATE;',
   tests='''async (fn) => {
          const make = () => { const log = []; const L = (id) => ({ id, lock: () => log.push('+' + id), unlock: () => log.push('-' + id) }); return { log, L }; };
          return runTestCases([
            { name: 'Same order whatever the caller passes', run: () => { const { log, L } = make(); fn([L(9), L(10), L(2)], () => log.push('work')); assertDeepEq(log, ['+2', '+9', '+10', 'work', '-10', '-9', '-2']); } },
            { name: 'Returns the result', run: () => { const { L } = make(); assertEq(fn([L(1)], () => 42), 42); } },
            { name: 'Unlocks after a failure', run: () => { const { log, L } = make(); let msg = ''; try { fn([L(2), L(1)], () => { throw new Error('no money'); }); } catch (err) { msg = err.message; } assertEq(msg, 'no money'); assertDeepEq(log, ['+1', '+2', '-2', '-1']); } },
            { name: 'Leaves the caller\\'s array alone', run: () => { const { L } = make(); const a = [L(2), L(1)]; fn(a, () => 0); assertDeepEq(a.map((l) => l.id), [2, 1]); } }
          ]);
        }'''),
  dict(card=('LAB 34.3 · RECOVER','Retry the Database\'s Victim','Implement <code>withDeadlockRetry(tx, maxAttempts, sleep)</code>.','Run <code>await tx()</code>. If it throws an error whose <code>code</code> is <code>"40P01"</code>, call <code>await sleep(attempt)</code> and run the <strong>whole</strong> transaction again, up to <code>maxAttempts</code> runs in total. Rethrow any other error at once.','lab_34_3_retry.js'),
   fn='withDeadlockRetry',starter='async function withDeadlockRetry(tx, maxAttempts, sleep) {\n  while (true) {\n    try {\n      return await tx();\n    } catch (err) {\n      // BUG: retries every error, forever, with no pause\n    }\n  }\n}',
   hints=['Use for (let attempt = 1; ; attempt++) so that you know which attempt this is.','Rethrow when err.code is not "40P01", or when attempt has reached maxAttempts.','Otherwise await sleep(attempt) and let the loop continue.'],
   solution='async function withDeadlockRetry(tx, maxAttempts, sleep) {\n  for (let attempt = 1; ; attempt++) {\n    try {\n      return await tx();\n    } catch (err) {\n      if (err.code !== "40P01" || attempt === maxAttempts) throw err;\n      await sleep(attempt);\n    }\n  }\n}',
   kotlin='// Spring 7: the retry must wrap the transaction, so put it on an OUTER bean.\n@Retryable(includes = [PessimisticLockingFailureException::class],\n           maxRetries = 2, delay = 50, jitter = 25)\nfun transfer(cmd: Transfer) = transferTx.execute(cmd) // @Transactional inside\n// Retries are safe because the cancelled transaction was fully rolled back.',
   tests='''async (fn) => {
          const dead = () => Object.assign(new Error('deadlock detected'), { code: '40P01' });
          const failing = (n, make) => { let calls = 0; return { tx: async () => { if (++calls <= n) throw make(); return 'done'; }, calls: () => calls }; };
          const attempt = async (p) => { try { return await p; } catch (err) { return 'threw ' + err.message; } };
          return runTestCases([
            { name: 'Succeeds after two deadlocks', run: async () => { const t = failing(2, dead); const naps = []; assertEq(await fn(t.tx, 3, async (n) => { naps.push(n); }), 'done'); assertEq(t.calls(), 3); assertDeepEq(naps, [1, 2]); } },
            { name: 'Gives up at the limit', run: async () => { const t = failing(5, dead); assertEq(await attempt(fn(t.tx, 3, async () => {})), 'threw deadlock detected'); assertEq(t.calls(), 3); } },
            { name: 'Never retries other errors', run: async () => { const t = failing(1, () => new Error('no money')); assertEq(await attempt(fn(t.tx, 3, async () => {})), 'threw no money'); assertEq(t.calls(), 1); } }
          ]);
        }''')],
 quizzes=[
  q('1. A service hangs at 0% CPU, but the thread dump reports no deadlock. All 20 pool threads are <code>WAITING</code> in <code>Future.get()</code>. What is the likely cause?','',['The threads are waiting on tasks in their own pool','The threads are stuck inside one endless busy loop','The threads are blocked by a slow garbage collection','The threads are waiting to enter the same monitor'],0,['The sub-tasks are queued behind the threads that wait for them. Use a separate pool, or compose the futures.','A busy loop would use CPU, and the threads would be RUNNABLE.','A collection ends, and it uses CPU.','Those threads would be BLOCKED, and the JVM would name the owner.']),
  q('2. Which change removes the deadlock in the transfer code?','',['Marking both of the balance fields as volatile','Using a fair lock so the threads take turns','Locking the account with the lower ID first','Adding a third lock around the second account'],2,['volatile affects visibility, not lock order.','Fairness orders the waiters for one lock. The circle across two locks remains.','With one global order, a circle cannot form.','More locks give more ways to form a circle, unless that one is taken first by everyone.']),
  q('3. PostgreSQL reports error <code>40P01</code> to one of your requests. What should the code do?','',['Show the error, as the data may now be corrupt','Run the whole transaction again after a short wait','Repeat only the statement that has just failed','Raise the lock timeout and keep on waiting'],1,['The cancelled transaction was rolled back completely, so the data is fine.','The other transaction can now finish, so a second try usually works. Also fix the row order, so it stays rare.','The transaction is aborted. Every further statement in it fails.','Waiting longer cannot open a circle.']),
  q('4. What happens when this is called on Android\'s main thread?','runBlocking {\n    withContext(Dispatchers.Main) { updateTitle() }\n}',['It runs normally since it is already on main','It throws because the main thread cannot be blocked','It runs the block later on a background thread','It hangs, as main is waiting for work on main'],3,['withContext posts to the main queue, and nobody is reading that queue.','Nothing stops you from blocking main. The system reports an ANR later.','Dispatchers.Main never uses a background thread.','The block needs the main thread, which is parked inside runBlocking. The result is an ANR.']),
  q('5. You add <code>tryLock(1, SECONDS)</code>, and both threads give up and retry at the same moment, again and again. What is this called?','',['Livelock, and a random delay will usually fix it','Starvation, and a larger thread pool would fix it','Deadlock, and a third lock would usually fix it','Lost update, and an atomic counter would fix it'],0,['They are active but make no progress. Random delays (jitter) break the symmetry.','Starvation is one thread never getting its turn while others progress.','They are not stuck waiting. They keep acting.','No data is overwritten here.'])])
