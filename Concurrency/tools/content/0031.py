from lesson import q
C=dict(
 slug='monitors-wait-notify-conditions-rwlocks', key='cm2027_lesson_31', tags='core springboot android', badge='LOCKS',
 title='Lesson 31 — wait/notify, Conditions and Read-Write Locks', short='Lesson 31 · Waiting for a Condition',
 eyebrow='Foundations · Lesson 31', h1='<code>wait</code>/<code>notify</code>, <code>Condition</code> and Read-Write Locks',
 sub='A lock keeps others out. Sometimes a thread also has to wait until something becomes true, such as "the queue has an item". By the end you can build a correct bounded buffer, a favourite interview question.',
 summary='Wait for something to become true without burning CPU. Lost wake-ups, spurious wake-ups, and the bounded buffer.',
 practice='open <code>practice/</code>, finish <code>src/exercises/java/foundations/BoundedBuffer.java</code>, then run <code>./gradlew test --tests \'*BoundedBuffer*\'</code>.',
 ask='<em>"Show me a case where notify() instead of notifyAll() hangs forever."</em>',
 sources='''<p style="margin-top:0;"><strong>Read this one:</strong> <a href="https://docs.oracle.com/javase/tutorial/essential/concurrency/guardmeth.html" target="_blank" rel="noopener">Guarded Blocks (Oracle's Java Tutorials)</a>.</p>
        <p>Then keep these as references: <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/locks/Condition.html" target="_blank" rel="noopener"><code>Condition</code></a> (its example is a bounded buffer), <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/locks/ReentrantReadWriteLock.html" target="_blank" rel="noopener"><code>ReentrantReadWriteLock</code></a> and <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/locks/StampedLock.html" target="_blank" rel="noopener"><code>StampedLock</code></a>.</p>''',
 model='''      <h2>A Lock With a Waiting Room</h2>
      <p class="section-lead">Every Java object has a <strong>monitor</strong>: one lock, plus a waiting room. <code>synchronized</code> uses the lock. <code>wait()</code> and <code>notifyAll()</code> use the waiting room.</p>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Call</th><th>What happens</th></tr></thead>
          <tbody>
            <tr><td><code>wait()</code></td><td><strong>Releases the lock</strong> and goes to sleep, as one step. Before it returns, it takes the lock again.</td></tr>
            <tr><td><code>notify()</code></td><td>Wakes one waiting thread. You do not choose which.</td></tr>
            <tr><td><code>notifyAll()</code></td><td>Wakes all of them. They then take turns getting the lock.</td></tr>
          </tbody>
        </table>
      </div>
      <p>All three must be called while holding that object's lock, or they throw <code>IllegalMonitorStateException</code>.</p>
      <div class="callout warn"><strong>The rule to memorise: always wait in a <code>while</code> loop.</strong> Being woken means "check again", not "it is true". Another thread may have taken the item first, and Java also permits <em>spurious</em> wake-ups with no notify at all.</div>
      <h3>The modern versions</h3>
      <div class="two-col">
        <div class="card">
          <h3 style="margin-top:0; color:var(--accent);"><code>ReentrantLock</code> + <code>Condition</code></h3>
          <p style="color:var(--text-muted); margin-bottom:0;">The same idea with <strong>several waiting rooms</strong> per lock, such as <code>notFull</code> and <code>notEmpty</code>. You wake only the threads that can use the change. It also adds <code>tryLock</code> with a timeout.</p>
        </div>
        <div class="card">
          <h3 style="margin-top:0; color:var(--purple);"><code>ReentrantReadWriteLock</code></h3>
          <p style="color:var(--text-muted); margin-bottom:0;">Many readers <em>or</em> one writer. It helps when reads are long and writes are rare. For short reads a plain lock is often just as fast, so measure. You cannot upgrade: asking for the write lock while holding the read lock <strong>deadlocks yourself</strong>.</p>
        </div>
      </div>
      <p><code>StampedLock</code> goes further with optimistic reads: read without locking, then check that no write happened. It is not reentrant, so keep it for measured hot spots.</p>
      <div class="callout tip"><strong>At work, reach for a finished tool first.</strong> <code>BlockingQueue</code> already is this bounded buffer (Lesson 32), and <code>CountDownLatch</code> is "wait until N things are done". Learn <code>wait</code> to read old code, pass interviews and understand those tools.</div>''',
 sim_h='A Buffer With One Slot', sim_lead='Two consumers wait, and one item arrives. Predict what the second consumer gets.',
 sim={
  'if':dict(label='wait() inside if',lanes=['Buffer','Consumer A','Consumer B','Producer'],verdict='B continued without checking again and removed from an empty queue.',steps=[
   dict(slots=[['idle','empty'],['idle','wait()'],['idle','wait()'],None],msg='Both consumers find it empty and wait. Waiting releases the lock.'),
   dict(slots=[['ta','1 item'],None,None,['ta','put, notifyAll']],msg='The producer adds one item and wakes everybody.'),
   dict(slots=[['idle','empty'],['ta','takes it'],['idle','needs lock'],None],type='good',msg='A gets the lock first and takes the item.'),
   dict(slots=[['bad','empty!'],None,['bad','remove()'],None],type='bad',msg='B resumes after its if and removes from an empty queue: NoSuchElementException.')]),
  'while':dict(label='wait() inside while',lanes=['Buffer','Consumer A','Consumer B','Producer'],verdict='Each woken thread checks again. Nobody acts on old news.',steps=[
   dict(slots=[['idle','empty'],['idle','wait()'],['idle','wait()'],None],msg='Both consumers wait.'),
   dict(slots=[['ta','1 item'],None,None,['ta','put, notifyAll']],msg='One item arrives and both wake.'),
   dict(slots=[['idle','empty'],['ta','takes it'],['idle','needs lock'],None],type='good',msg='A takes the item.'),
   dict(slots=[['idle','empty'],None,['idle','wait() again'],None],type='good',msg='B checks the condition again, sees empty, and goes back to waiting.')]),
  'lost':dict(label='Check without the lock',lanes=['Buffer','Consumer','Producer'],verdict='A lost wake-up. This is why Java makes you hold the lock to call wait().',steps=[
   dict(slots=[['idle','empty'],['sw','sees empty'],None],type='warn',msg='The consumer checks without a lock and is about to wait.'),
   dict(slots=[['ta','1 item'],None,['ta','put, notify']],type='warn',msg='The producer adds an item and notifies. Nobody is waiting yet, so the signal is gone.'),
   dict(slots=[['ta','1 item'],['bad','waits forever'],None],type='bad',msg='The consumer now goes to sleep, with an item sitting right there.')])},
 compare=[
  ('Pattern 1: The bounded buffer','TRAP: if, and notify()','''synchronized void put(T item) throws InterruptedException {
    if (items.size() == capacity) wait();
    items.add(item); // may exceed capacity
    notify();        // may wake another producer
}''','PATTERN: while, and notifyAll()','''synchronized void put(T item) throws InterruptedException {
    while (items.size() == capacity) wait();
    items.add(item);
    notifyAll();
}'''),
  ('Pattern 2: Separate waiting rooms','TRAP: everybody shares one','''// Producers and consumers wait together, so
// notifyAll() wakes 50 threads to serve one.
synchronized (lock) {
    while (items.isEmpty()) lock.wait();
}''','PATTERN: one Condition per reason','''private val lock = ReentrantLock()
private val notEmpty = lock.newCondition()
private val notFull = lock.newCondition()

fun take(): T = lock.withLock {
    while (items.isEmpty()) notEmpty.await()
    items.removeFirst().also { notFull.signal() }
}'''),
  ('Pattern 3: Never upgrade a read lock','TRAP: deadlocks with itself','''rw.readLock().lock();
if (cache == null) {
    rw.writeLock().lock(); // waits for all readers,
    cache = load();        // including this thread
}''','PATTERN: release, lock, check again','''rw.readLock().lock();
try {
    if (cache != null) return cache;
} finally {
    rw.readLock().unlock();
}
rw.writeLock().lock();
try {
    if (cache == null) cache = load(); // re-check
    return cache;
} finally {
    rw.writeLock().unlock();
}''')],
 after_compare='''      <div class="callout tip"><strong>In coroutines:</strong> do not call <code>wait()</code>. It blocks the thread. Use <code>Channel</code>, <code>Mutex</code>, or <code>stateFlow.first { it.isReady }</code>, which is "wait until this is true" in one line.</div>''',
 labs=[
  dict(card=('LAB 31.1 · BOUNDED BUFFER','Make put and take Wait','Finish <code>createBuffer(capacity)</code> with async <code>put(item)</code> and <code>take()</code>.','<code>await monitor.wait()</code> sleeps until <code>monitor.notifyAll()</code>. <code>put</code> waits while the buffer is full and <code>take</code> waits while it is empty. Both wake everyone after a change.','lab_31_1_buffer.js'),
   fn='createBuffer',starter='function createBuffer(capacity) {\n  const items = [];\n  let waiting = [];\n  const monitor = {\n    wait: () => new Promise((wake) => waiting.push(wake)),\n    notifyAll() { const w = waiting; waiting = []; w.forEach((wake) => wake()); }\n  };\n  return {\n    async put(item) {\n      // TODO: wait while full\n      items.push(item);\n    },\n    async take() {\n      // TODO: wait while empty\n      return items.shift();\n    },\n    size: () => items.length\n  };\n}',
   hints=['Check the condition with while, not if.','while (items.length === capacity) await monitor.wait();','After items.push and after items.shift, call monitor.notifyAll().'],
   solution='function createBuffer(capacity) {\n  const items = [];\n  let waiting = [];\n  const monitor = {\n    wait: () => new Promise((wake) => waiting.push(wake)),\n    notifyAll() { const w = waiting; waiting = []; w.forEach((wake) => wake()); }\n  };\n  return {\n    async put(item) {\n      while (items.length === capacity) await monitor.wait();\n      items.push(item);\n      monitor.notifyAll();\n    },\n    async take() {\n      while (items.length === 0) await monitor.wait();\n      const item = items.shift();\n      monitor.notifyAll();\n      return item;\n    },\n    size: () => items.length\n  };\n}',
   kotlin='class BoundedBuffer<T>(private val capacity: Int) {\n    private val items = ArrayDeque<T>()\n    private val lock = ReentrantLock()\n    private val notFull = lock.newCondition()\n    private val notEmpty = lock.newCondition()\n\n    fun put(item: T) = lock.withLock {\n        while (items.size == capacity) notFull.await()\n        items.addLast(item)\n        notEmpty.signal()\n    }\n\n    fun take(): T = lock.withLock {\n        while (items.isEmpty()) notEmpty.await()\n        items.removeFirst().also { notFull.signal() }\n    }\n}',
   tests='''async (fn) => {
          const tick = () => new Promise((r) => setTimeout(r, 5));
          return runTestCases([
            { name: 'take waits for an item', run: async () => { const b = fn(2); let got = 'nothing yet'; b.take().then((v) => { got = v; }); await tick(); assertEq(got, 'nothing yet'); await b.put('x'); await tick(); assertEq(got, 'x'); } },
            { name: 'put waits for space', run: async () => { const b = fn(1); await b.put(1); let done = false; b.put(2).then(() => { done = true; }); await tick(); assertEq(done, false, 'put returned while full'); assertEq(b.size(), 1); assertEq(await b.take(), 1); await tick(); assertEq(done, true); } },
            { name: 'One item wakes two consumers but serves one', run: async () => { const b = fn(2); const got = []; b.take().then((v) => got.push(v)); b.take().then((v) => got.push(v)); await tick(); await b.put('a'); await tick(); assertDeepEq(got, ['a']); await b.put('b'); await tick(); assertDeepEq(got, ['a', 'b']); } },
            { name: '100 items through 2 slots, in order', run: async () => { const b = fn(2); const got = []; const p = (async () => { for (let i = 0; i < 100; i++) await b.put(i); })(); for (let i = 0; i < 100; i++) got.push(await b.take()); await p; assertDeepEq(got, Array.from({ length: 100 }, (_, i) => i)); } }
          ]);
        }'''),
  dict(card=('LAB 31.2 · LATCH','Wait Until N Things Are Done','Implement <code>createLatch(count)</code>, a small <code>CountDownLatch</code>.','<code>countDown()</code> lowers the count, never below zero. <code>await()</code> returns a promise that resolves once the count is zero, or at once if it already is. <code>getCount()</code> returns the count.','lab_31_2_latch.js'),
   fn='createLatch',starter='function createLatch(count) {\n  return {\n    countDown() { count--; },\n    await() { return Promise.resolve(); }, // BUG: never waits\n    getCount() { return count; }\n  };\n}',
   hints=['Keep a list of resolve functions for callers that are waiting.','await(): if count is 0, return Promise.resolve(). Otherwise store the resolver.','In countDown(), return early at 0. When the count reaches 0, call every stored resolver.'],
   solution='function createLatch(count) {\n  let waiting = [];\n  return {\n    countDown() {\n      if (count === 0) return;\n      count--;\n      if (count === 0) {\n        waiting.forEach((wake) => wake());\n        waiting = [];\n      }\n    },\n    await() {\n      if (count === 0) return Promise.resolve();\n      return new Promise((wake) => waiting.push(wake));\n    },\n    getCount() { return count; }\n  };\n}',
   kotlin='val ready = CountDownLatch(3)\nrepeat(3) {\n    thread {\n        warmUp(it)\n        ready.countDown()\n    }\n}\nif (!ready.await(5, TimeUnit.SECONDS)) error("Warm-up timed out")\n// Always pass a timeout: a crashed worker never counts down.',
   tests='''async (fn) => {
          const tick = () => new Promise((r) => setTimeout(r, 5));
          return runTestCases([
            { name: 'Waits for every countDown', run: async () => { const l = fn(2); let open = false; l.await().then(() => { open = true; }); l.countDown(); await tick(); assertEq(open, false, 'Opened too early'); l.countDown(); await tick(); assertEq(open, true); } },
            { name: 'Wakes every waiter', run: async () => { const l = fn(1); let n = 0; for (let i = 0; i < 3; i++) l.await().then(() => n++); l.countDown(); await tick(); assertEq(n, 3); } },
            { name: 'Late callers pass straight through', run: async () => { const l = fn(1); l.countDown(); let open = false; l.await().then(() => { open = true; }); await tick(); assertEq(open, true); } },
            { name: 'Never goes below zero', run: () => { const l = fn(1); l.countDown(); l.countDown(); assertEq(l.getCount(), 0); } }
          ]);
        }'''),
  dict(card=('LAB 31.3 · READ-WRITE LOCK','Who May Enter?','Implement <code>createRwLock()</code> with <code>tryRead()</code>, <code>tryWrite()</code>, <code>unlockRead()</code> and <code>unlockWrite()</code>.','The try methods return <code>true</code> or <code>false</code> without waiting. Many readers may share. A writer needs the lock alone: no readers and no other writer.','lab_31_3_rwlock.js'),
   fn='createRwLock',starter='function createRwLock() {\n  let readers = 0;\n  let writing = false;\n  return {\n    tryRead() { readers++; return true; },   // BUG: ignores the writer\n    tryWrite() { writing = true; return true; }, // BUG: ignores everyone\n    unlockRead() { readers--; },\n    unlockWrite() { writing = false; }\n  };\n}',
   hints=['A reader is refused only when someone is writing.','A writer is refused when someone is writing or readers is above 0.','Return false before you change any state.'],
   solution='function createRwLock() {\n  let readers = 0;\n  let writing = false;\n  return {\n    tryRead() {\n      if (writing) return false;\n      readers++;\n      return true;\n    },\n    tryWrite() {\n      if (writing || readers > 0) return false;\n      writing = true;\n      return true;\n    },\n    unlockRead() { readers--; },\n    unlockWrite() { writing = false; }\n  };\n}',
   kotlin='private val rw = ReentrantReadWriteLock()\nprivate val settings = HashMap<String, String>()\n\nfun get(key: String) = rw.read { settings[key] }\nfun put(key: String, value: String) = rw.write { settings[key] = value }\n// Note: Kotlin\'s write { } releases your read lock first, so re-check state inside.',
   tests='''async (fn) => runTestCases([
          { name: 'Readers share', run: () => { const l = fn(); assertEq(l.tryRead(), true); assertEq(l.tryRead(), true); } },
          { name: 'A writer keeps everyone out', run: () => { const l = fn(); assertEq(l.tryWrite(), true); assertEq(l.tryRead(), false); assertEq(l.tryWrite(), false); l.unlockWrite(); assertEq(l.tryRead(), true); } },
          { name: 'A writer waits for the last reader', run: () => { const l = fn(); l.tryRead(); l.tryRead(); assertEq(l.tryWrite(), false); l.unlockRead(); assertEq(l.tryWrite(), false); l.unlockRead(); assertEq(l.tryWrite(), true); } },
          { name: 'Upgrading your own read lock fails', run: () => { const l = fn(); l.tryRead(); assertEq(l.tryWrite(), false); } }
        ])''')],
 quizzes=[
  q('1. What does <code>wait()</code> do with the lock it is holding?','',['Keeps it, so that no other thread can enter','Releases it, then takes it back before returning','Releases it, and returns without taking it back','Passes it directly to the thread that notifies'],1,['Then nobody could ever change the condition, and it would wait forever.','That lets another thread change the state, and your code after wait() is protected again.','The code after wait() is still inside synchronized, so it must hold the lock.','The notifying thread already holds the lock and keeps it until it leaves its block.']),
  q('2. Why must <code>wait()</code> sit inside a <code>while</code> loop?','',['Because waiting once would use too much CPU time','Because the loop makes the notification arrive sooner','Because the condition may be false again after waking','Because the compiler rejects any wait outside loops'],2,['A waiting thread uses no CPU either way.','The loop does not affect when a notification arrives.','Another thread may have acted first, or the wake-up may be spurious. Check again every time.','It compiles without a loop. That is what makes the bug easy to write.']),
  q('3. Producers and consumers wait on the same monitor. Why is <code>notify()</code> risky here?','',['It might wake a thread that cannot use the change','It might wake every waiting thread at the same time','It might release the lock before the update is done','It might throw when there are no threads waiting'],0,['A producer may wake another producer, which goes back to waiting. The consumer never hears, and everything can hang.','That is notifyAll(). notify() wakes one.','notify() does not release the lock. Leaving the synchronized block does.','With nobody waiting, notify() simply does nothing.']),
  q('4. A thread holds the read lock of a <code>ReentrantReadWriteLock</code> and calls <code>writeLock().lock()</code>. What happens?','',['The read lock is upgraded to a write lock','The call throws an illegal state exception','The other readers are asked to leave first','The thread waits for itself and never continues'],3,['Upgrading is not supported. Only downgrading, from write to read, is.','Nothing is thrown, which makes this hard to spot.','Readers are never asked to leave. The writer waits for them.','The writer needs zero readers, and this thread is one of them. Release the read lock first, then check again.']),
  q('5. You need a thread-safe queue that waits when full. What should you use at work?','',['A synchronized list with your own wait calls','A loop that sleeps briefly and checks again','An ArrayBlockingQueue from the standard library','A ConcurrentLinkedQueue with a size check'],2,['It can work, but it is code you must prove correct for no gain.','Polling wastes CPU and reacts late.','put() and take() already do the waiting, correctly and tested. Lesson 32 uses it.','That queue never waits, and checking size before adding is a race.'])])
