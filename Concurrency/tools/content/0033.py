from lesson import q
C=dict(
 slug='concurrent-collections-longadder-false-sharing', key='cm2027_lesson_33', tags='core springboot android', badge='COLLECTIONS',
 title='Lesson 33 — Concurrent Collections, LongAdder and False Sharing', short='Lesson 33 · Concurrent Collections',
 eyebrow='Foundations · Lesson 33', h1='Concurrent Collections, <code>LongAdder</code> and False Sharing',
 sub='A thread-safe map does not make your code thread-safe. By the end you can pick the right collection and spot the race that survives a <code>ConcurrentHashMap</code>, a common code review catch.',
 summary='Choose the right collection, and find the race that survives a <code>ConcurrentHashMap</code>.',
 practice='open <code>practice/</code>, fix <code>src/exercises/kotlin/foundations/HitCounter.kt</code>, then run <code>./gradlew test --tests \'*HitCounter*\'</code>. Run the broken version a few times first and watch the count change.',
 ask='<em>"Is a ConcurrentHashMap still safe if I call size() before put()?"</em>',
 sources='''<p style="margin-top:0;"><strong>Read this one:</strong> the class description of <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ConcurrentHashMap.html" target="_blank" rel="noopener"><code>ConcurrentHashMap</code></a>.</p>
        <p>Then keep these as references: <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/atomic/LongAdder.html" target="_blank" rel="noopener"><code>LongAdder</code></a>, <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/CopyOnWriteArrayList.html" target="_blank" rel="noopener"><code>CopyOnWriteArrayList</code></a> and <a href="https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/invoke/VarHandle.html" target="_blank" rel="noopener"><code>VarHandle</code></a>.</p>''',
 model='''      <h2>Safe Calls, Unsafe Sequences</h2>
      <p class="section-lead">Each method on a concurrent collection is atomic. <strong>Two calls in a row are not.</strong> Another thread can act between them.</p>
      <div class="table-wrap">
        <table>
          <thead><tr><th>You need</th><th>Use</th><th>Know this</th></tr></thead>
          <tbody>
            <tr><td>A shared map or set</td><td><code>ConcurrentHashMap</code>, <code>newKeySet()</code></td><td>Reads do not lock. No <code>null</code> keys or values.</td></tr>
            <tr><td>A listener list</td><td><code>CopyOnWriteArrayList</code></td><td>Every write copies the whole array. Only for few writes and many reads.</td></tr>
            <tr><td>Hand work to another thread</td><td><code>ArrayBlockingQueue</code></td><td>Waits when full, so it limits memory (Lesson 32)</td></tr>
            <tr><td>A queue that never waits</td><td><code>ConcurrentLinkedQueue</code></td><td>No size limit, and <code>size()</code> walks the whole list</td></tr>
            <tr><td>A sorted map</td><td><code>ConcurrentSkipListMap</code></td><td>Keeps keys in order</td></tr>
            <tr><td>A busy counter</td><td><code>LongAdder</code></td><td>Fast to add, only approximate to read while others are adding</td></tr>
          </tbody>
        </table>
      </div>
      <h3>One call instead of two</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Instead of</th><th>Write</th></tr></thead>
          <tbody>
            <tr><td><code>if (!map.containsKey(k)) map.put(k, v)</code></td><td><code>map.putIfAbsent(k, v)</code></td></tr>
            <tr><td><code>map.put(k, map.get(k) + 1)</code></td><td><code>map.merge(k, 1, Integer::sum)</code></td></tr>
            <tr><td><code>get</code>, create if missing, <code>put</code></td><td><code>map.computeIfAbsent(k, ::create)</code></td></tr>
            <tr><td><code>if (k !in set) set.add(k)</code></td><td><code>if (set.add(k)) …</code></td></tr>
          </tbody>
        </table>
      </div>
      <div class="callout warn"><strong>Keep those lambdas short.</strong> While <code>computeIfAbsent</code> runs, other updates to that part of the map wait. Do not make network calls in it, and never change the same map from inside it.</div>
      <h3>Why counters get slow: false sharing</h3>
      <p>CPUs move memory in <strong>cache lines</strong>, usually 64 bytes. If two cores write to two <em>different</em> variables on the same line, the line bounces between them as if they shared one variable. <code>LongAdder</code> avoids this: under contention it spreads the count over several padded cells and adds them up when you call <code>sum()</code>. You will rarely fix false sharing by hand. You should recognise it when more threads make code slower.</p>''',
 sim_h='Two Threads Count a Page View', sim_lead='The map starts at 10, and both threads record one hit. Predict the final value.',
 sim={
  'getput':dict(label='get, then put',lanes=['Thread A','Thread B','map["/home"]'],verdict='11, not 12. Every call was thread-safe and a hit was still lost.',steps=[
   dict(slots=[['ta','get → 10'],None,['idle','10']],msg='A reads 10.'),
   dict(slots=[None,['tb','get → 10'],['idle','10']],type='warn',msg='B also reads 10, before A has written.'),
   dict(slots=[['ta','put 11'],None,['ta','11']],msg='A writes 11.'),
   dict(slots=[None,['bad','put 11'],['bad','11']],type='bad',msg='B writes 11 on top. A\'s hit is gone.')]),
  'merge':dict(label='merge()',lanes=['Thread A','Thread B','map["/home"]'],verdict='12. Read and write happen as one step for that key.',steps=[
   dict(slots=[['ta','merge +1'],['idle','waits'],['ta','11']],type='good',msg='A reads and writes in one atomic step. B waits a moment, for this key only.'),
   dict(slots=[None,['tb','merge +1'],['tb','12']],type='good',msg='B sees 11 and writes 12.')]),
  'adder':dict(label='LongAdder',lanes=['Core 1 cell','Core 2 cell','sum()'],verdict='No fighting over one memory location. The cost moves to reading.',steps=[
   dict(slots=[['ta','+1'],['tb','+1'],None],type='good',msg='Under contention, each thread adds to its own cell at the same time.'),
   dict(slots=[['ta','+1'],['tb','+1'],None],type='good',msg='Neither waits for the other. The cells sit on separate cache lines.'),
   dict(slots=[None,None,['io','2 + 2 = 4']],msg='sum() adds the cells. If others are still adding, it can miss the newest.')])},
 compare=[
  ('Pattern 1: Claim something once','TRAP: check, then act','''val used = ConcurrentHashMap.newKeySet<String>()

fun redeem(code: String) {
    if (code in used) return
    used.add(code)     // two threads get here
    giveDiscount()     // discount given twice
}''','PATTERN: let add() decide','''fun redeem(code: String) {
    if (!used.add(code)) return
    giveDiscount()
}
// On several servers, a unique constraint
// in the database plays this role.'''),
  ('Pattern 2: Creating a value on first use','TRAP: Kotlin getOrPut','''// On a ConcurrentMap this is safe to call,
// but may run connect() twice and throw
// one of the connections away.
pool.getOrPut(host) { connect(host) }''','PATTERN: computeIfAbsent','''// Runs at most once per key.
// Keep the function quick.
pool.computeIfAbsent(host) { Connection(it) }'''),
  ('Pattern 3: Listeners that unsubscribe themselves','TRAP: plain list','''val listeners = mutableListOf<Listener>()

fun fire() = listeners.forEach {
    it.onEvent() // calls remove(this):
}                // ConcurrentModificationException''','PATTERN: iterate over a snapshot','''val listeners = CopyOnWriteArrayList<Listener>()

fun fire() = listeners.forEach { it.onEvent() }
// Each loop sees the list as it was when it began.''')],
 after_compare='''      <div class="callout tip"><strong>And VarHandle?</strong> It gives atomic operations on an ordinary field without a separate <code>AtomicInteger</code> object. Libraries use it to save memory. In application code, use the <code>Atomic*</code> classes.</div>''',
 labs=[
  dict(card=('LAB 33.1 · COMPUTE IF ABSENT','Load Each Key Once','Fix <code>getOrLoad(cache, key, load)</code>. <code>cache</code> is a <code>Map</code>.','Callers asking for the same key at the same time must share <strong>one</strong> <code>load(key)</code>. If the load fails, everyone waiting gets the error, and the next call tries again.','lab_33_1_get_or_load.js'),
   fn='getOrLoad',starter='async function getOrLoad(cache, key, load) {\n  if (cache.has(key)) return cache.get(key);\n  const value = await load(key); // BUG: others arrive during this wait\n  cache.set(key, value);\n  return value;\n}',
   hints=['The gap is between has() and set(). Fill the cache before you wait.','Store the promise itself: cache.set(key, load(key)).','Remove it on failure: const p = load(key).catch((err) => { cache.delete(key); throw err; });'],
   solution='async function getOrLoad(cache, key, load) {\n  if (!cache.has(key)) {\n    cache.set(key, load(key).catch((err) => {\n      cache.delete(key);\n      throw err;\n    }));\n  }\n  return cache.get(key);\n}',
   kotlin='private val cache = ConcurrentHashMap<String, CompletableFuture<User>>()\n\nfun getOrLoad(id: String): CompletableFuture<User> {\n    val mine = CompletableFuture<User>()\n    cache.putIfAbsent(id, mine)?.let { return it }   // someone else is loading\n    CompletableFuture.supplyAsync({ api.user(id) }, ioPool).whenComplete { user, err ->\n        if (err != null) { cache.remove(id, mine); mine.completeExceptionally(err) }\n        else mine.complete(user)\n    }\n    return mine\n}',
   tests='''async (fn) => {
          const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
          return runTestCases([
            { name: 'Ten callers, one load', run: async () => { let n = 0; const c = new Map(); const r = await Promise.all(Array.from({ length: 10 }, () => fn(c, 'a', async (k) => { n++; await sleep(5); return k + '!'; }))); assertEq(n, 1, `Loaded ${n} times`); assertEq(r.every((v) => v === 'a!'), true); } },
            { name: 'Different keys load separately', run: async () => { let n = 0; const c = new Map(); const load = async (k) => { n++; return k; }; assertDeepEq(await Promise.all([fn(c, 'a', load), fn(c, 'b', load)]), ['a', 'b']); assertEq(n, 2); } },
            { name: 'A failure reaches callers and is not cached', run: async () => { const c = new Map(); let n = 0; const load = async () => { if (++n === 1) throw new Error('down'); return 'ok'; }; let msg = ''; try { await fn(c, 'a', load); } catch (err) { msg = err.message; } assertEq(msg, 'down'); assertEq(await fn(c, 'a', load), 'ok'); } }
          ]);
        }'''),
  dict(card=('LAB 33.2 · LONGADDER','Spread the Counter','Implement <code>createAdder(cells)</code> with <code>add(threadId, n)</code>, <code>sum()</code> and <code>cells()</code>.','Thread <code>t</code> adds to cell <code>t % cells</code>, so different threads touch different memory. <code>sum()</code> adds up all the cells. <code>cells()</code> returns a copy of the array.','lab_33_2_adder.js'),
   fn='createAdder',starter='function createAdder(cells) {\n  let total = 0; // BUG: every thread fights over this one value\n  return {\n    add(threadId, n) { total += n; },\n    sum() { return total; },\n    cells() { return [total]; }\n  };\n}',
   hints=['Start with new Array(cells).fill(0).','values[threadId % cells] += n;','sum() is a reduce. cells() returns [...values], so callers cannot change yours.'],
   solution='function createAdder(cells) {\n  const values = new Array(cells).fill(0);\n  return {\n    add(threadId, n) { values[threadId % cells] += n; },\n    sum() { return values.reduce((a, b) => a + b, 0); },\n    cells() { return [...values]; }\n  };\n}',
   kotlin='private val hits = ConcurrentHashMap<String, LongAdder>()\n\nfun hit(page: String) = hits.computeIfAbsent(page) { LongAdder() }.increment()\nfun count(page: String) = hits[page]?.sum() ?: 0\n// Use AtomicLong instead when each caller needs its own exact number, such as an ID.',
   tests='''async (fn) => runTestCases([
          { name: 'Threads use different cells', run: () => { const a = fn(4); a.add(0, 5); a.add(1, 7); assertDeepEq(a.cells(), [5, 7, 0, 0]); } },
          { name: 'Extra threads share by remainder', run: () => { const a = fn(2); a.add(0, 1); a.add(2, 1); a.add(5, 1); assertDeepEq(a.cells(), [2, 1]); } },
          { name: 'sum adds every cell', run: () => { const a = fn(3); for (let t = 0; t < 9; t++) a.add(t, 2); assertEq(a.sum(), 18); } },
          { name: 'cells() is a copy', run: () => { const a = fn(2); a.cells()[0] = 99; assertEq(a.sum(), 0); } }
        ])'''),
  dict(card=('LAB 33.3 · COPY ON WRITE','Unsubscribe During an Event','Implement <code>createListeners()</code> with <code>add(fn)</code>, <code>remove(fn)</code> and <code>fire(event)</code>.','A listener may add or remove listeners while <code>fire</code> is running. That <code>fire</code> must still call everyone who was subscribed when it began. Changes count from the next <code>fire</code>.','lab_33_3_cow.js'),
   fn='createListeners',starter='function createListeners() {\n  const list = [];\n  return {\n    add(fn) { list.push(fn); },\n    remove(fn) { const i = list.indexOf(fn); if (i >= 0) list.splice(i, 1); },\n    fire(event) { for (const fn of list) fn(event); } // BUG: list changes under the loop\n  };\n}',
   hints=['Never change the array that a loop might be reading.','Make list a let, and replace it with a new array on every change.','add: list = [...list, fn]. remove: list = list.filter((f) => f !== fn).'],
   solution='function createListeners() {\n  let list = [];\n  return {\n    add(fn) { list = [...list, fn]; },\n    remove(fn) { list = list.filter((f) => f !== fn); },\n    fire(event) { for (const fn of list) fn(event); }\n  };\n}',
   kotlin='private val listeners = CopyOnWriteArrayList<(Event) -> Unit>()\n\nfun add(l: (Event) -> Unit) { listeners.add(l) }\nfun remove(l: (Event) -> Unit) { listeners.remove(l) }\nfun fire(e: Event) = listeners.forEach { it(e) }\n// A removed listener may still get one last call.',
   tests='''async (fn) => runTestCases([
          { name: 'Calls every listener in order', run: () => { const l = fn(); const got = []; l.add((e) => got.push('a' + e)); l.add((e) => got.push('b' + e)); l.fire(1); assertDeepEq(got, ['a1', 'b1']); } },
          { name: 'Removing yourself does not skip the next one', run: () => { const l = fn(); const got = []; const once = () => { got.push('once'); l.remove(once); }; l.add(once); l.add(() => got.push('b')); l.fire(); l.fire(); assertDeepEq(got, ['once', 'b', 'b']); } },
          { name: 'A listener added during fire waits for the next one', run: () => { const l = fn(); let late = 0; let added = false; l.add(() => { if (!added) { added = true; l.add(() => late++); } }); l.fire(); assertEq(late, 0); l.fire(); assertEq(late, 1); } }
        ])''')],
 quizzes=[
  q('1. <code>stock</code> is a <code>ConcurrentHashMap</code>. Is this safe with many threads?','if (stock.get(id) > 0) {\n    stock.put(id, stock.get(id) - 1)\n}',['Yes, because every call on the map is atomic','Yes, because the map locks the key for you','No, because another thread can act between calls','No, because the map cannot hold any numbers'],2,['Each call is atomic, but the sequence of three is not.','The lock is held only during each single call.','Two threads can both see 1 and both sell it. Put the check and the update inside one compute().','Boxed integers are perfectly fine as values.']),
  q('2. Which structure fits a list of 5 listeners that is read on every sensor event and rarely changed?','',['CopyOnWriteArrayList, as writes are very rare','LinkedBlockingQueue, as events arrive in order','ConcurrentSkipListMap, as listeners need sorting','ConcurrentLinkedQueue, as reads never use locks'],0,['Reads are free of locks and each loop sees a stable snapshot. The copying cost hardly ever occurs.','A queue hands each element to one consumer. Here everyone gets each event.','Nothing here needs sorting.','It works, but a loop may see changes halfway through, and it gains nothing here.']),
  q('3. When is <code>AtomicLong</code> better than <code>LongAdder</code>?','',['When a great many threads increment constantly','When the total is only read once per minute','When memory is plentiful and speed matters most','When each caller needs its own unique number'],3,['That is what LongAdder is best at.','Rare reads favour LongAdder.','LongAdder uses more memory to gain that speed.','incrementAndGet() returns an exact new value. LongAdder.increment() returns nothing.']),
  q('4. Two threads update two different <code>long</code> fields of one object, and adding the second thread made it slower. What is the likely cause?','',['The two fields are guarded by the same monitor','The fields share a cache line that keeps moving','The garbage collector is scanning both the fields','The threads were both pinned to a single core'],1,['No lock is mentioned, and the fields are separate.','This is false sharing. Each write forces the other core to fetch the line again.','Primitive fields are not scanned by the garbage collector.','Then it would be about as fast as one thread, not slower.']),
  q('5. What is wrong here?','cache.computeIfAbsent(id) {\n    api.fetchUserBlocking(id) // takes 2 seconds\n}',['Other updates to the map may wait two seconds','The function could run many times for one key','The result may be stored under the wrong key','The map will throw since the lambda is slow'],0,['Part of the map is locked while the function runs, so unrelated keys can wait too. Store a future instead, as in Lab 33.1.','computeIfAbsent runs it at most once per key.','The key is fixed before the lambda starts.','There is no time limit, so you get slowness without any error.'])])
