from lesson import *
C=dict(
 slug='interview-practice-classic-problems', key='cm2027_lesson_48', tags='core android springboot systems', badge='INTERVIEW',
 title='Lesson 48 — Interview Practice', short='Lesson 48 · Interview Practice',
 eyebrow='Interview Practice · Lesson 48', h1='Interview Practice: Classic Problems, Said Out Loud',
 sub='You know all of this by now. An interview tests whether you can show it in 40 minutes, while someone watches. By the end you have a method, four classic problems, and a structure for system design questions.',
 summary='A method for concurrency interviews, the classic problems, and how to structure a system design answer.',
 practice='set a timer for 25 minutes and solve <code>practice/src/exercises/kotlin/senior/Interview.kt</code> while you <strong>talk out loud</strong>. Then run <code>./gradlew test --tests \'*Interview*\'</code>. Repeat it in a week.',
 ask='<em>"Interview me. Pick one problem, do not help me, and give me honest feedback at the end."</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://greenteapress.com/wp/semaphores/','The Little Book of Semaphores')+' (free). Chapters 3 and 4 hold the classic problems.</p><p>Then keep these as references: '+link('https://leetcode.com/problem-list/concurrency/','LeetCode concurrency problems')+' and '+link('https://developer.android.com/kotlin/coroutines/coroutines-best-practices','Coroutines best practices on Android')+'.</p>',
 model='''      <h2>A Method for Any Concurrency Question</h2>
      <ol class="cite-list">
        <li><strong>Ask.</strong> How many threads? What happens when it is full or empty: wait, fail or drop? One server or many?</li>
        <li><strong>Say what must always be true.</strong> "The buffer never holds more than N items, and no item is lost." This is the <em>invariant</em>, and it is the most senior sentence in the interview.</li>
        <li><strong>Start simple.</strong> One lock around everything. Say that it is correct, and what it costs.</li>
        <li><strong>Improve only if asked</strong>, and say which problem you are solving.</li>
        <li><strong>Attack your own code.</strong> Two threads at this line? An exception here? Cancelled here? Can it deadlock?</li>
        <li><strong>Say how you would test it</strong> (Lesson 45).</li>
      </ol>
      <h3>The classics, and what each one really asks</h3>'''
 +table(['Problem','What it really asks','Key idea'],[
  ['Bounded buffer','Can you wait correctly?','<code>while</code> around <code>wait</code>, or two conditions (Lesson 31)'],
  ['Dining philosophers','Can you prevent a deadlock?','Always take the lower-numbered fork first'],
  ['Print A, B, C in turn','Can you order threads?','One semaphore per thread, or a turn variable'],
  ['Readers and writers','Do you see starvation?','<code>ReadWriteLock</code>. Then ask: can a writer wait for ever?'],
  ['Thread-safe LRU cache','Do you see that a read is also a write?','<code>get</code> changes the order, so a read lock is not enough'],
  ['Rate limiter','Can you make several steps atomic?','Calculate the refill and take a token in one step'],
  ['Singleton','Do you know about visibility?','<code>by lazy</code> or <code>object</code>. In Java, a <code>volatile</code> field.']])
 +'''<h3>System design: the same six steps every time</h3>'''
 +table(['Step','Example: "Design a chat app that works offline"'],[
  ['1. Requirements and numbers','1 million users, 20 messages a day each: about 230 a second on average, perhaps 10 times that at the peak'],
  ['2. The invariant','No message is lost, none is shown twice, and everyone sees one chat in the same order'],
  ['3. The happy path','Save locally, show it, send it, let the server give it a number, push it to the others'],
  ['4. Failures','No network, a duplicate, a dead process, a server crash between two steps'],
  ['5. Limits','What fills up first? What do you drop, and what do you never drop?'],
  ['6. Proof','Which test or metric tells you that it works?']])
 +'<p>Steps 4 and 5 are where a senior answer differs from a mid-level one. Your four projects are your examples: "In SyncForge I had this problem, and I solved it with…"</p>',
 sim_h='Dining Philosophers', sim_lead='Three people, three forks. Everyone needs two. Predict who eats.',
 sim={
  'left':dict(label='Left fork first',lanes=['Ada (1, 2)','Bo (2, 3)','Cy (3, 1)'],verdict='Deadlock. Everyone holds one fork, and waits in a circle.',steps=S(
   ('','Everyone takes the fork on the left at the same time.','ta:has 1','tb:has 2','io:has 3'),
   ('warn','Everyone now wants the fork on the right.','sw:wants 2','sw:wants 3','sw:wants 1'),
   ('bad','Nobody will ever let go.','bad:waits','bad:waits','bad:waits'))),
  'order':dict(label='Lower number first',lanes=['Ada (1, 2)','Bo (2, 3)','Cy (1, 3)'],verdict='No circle is possible, because everyone climbs in the same direction.',steps=S(
   ('','Cy must now take fork 1 before fork 3. Ada was faster.','ta:has 1','tb:has 2','sw:wants 1'),
   ('','Cy holds nothing while waiting, so fork 3 is free for Bo.','sw:wants 2','tb:has 2, 3','sw:wants 1'),
   ('good','Bo eats, and puts both forks down. Now Ada can eat.','ta:has 1, 2','idle:done','sw:wants 1'),
   ('good','Then Cy eats.','idle:done','idle:done','io:has 1, 3')))},
 compare=[
  ('LRU cache','TRAP: a read lock around get','''fun get(key: K): V? = lock.read { map[key] }
// LinkedHashMap(…, accessOrder = true):
// get MOVES the entry. Two readers at once
// can damage the linked list.''','PATTERN: say it, then lock both','''fun get(key: K): V? = synchronized(this) { map[key] }
// "A read changes the order, so I need a full
//  lock. If that gets too slow, I would split it
//  into 16 parts by hash, or use Caffeine."'''),
  ('Answering "is it thread-safe?"','TRAP: a magic word','''"Yes, I used ConcurrentHashMap."''','PATTERN: invariant, then argument','''"The rule is: each key is loaded once. Only
 computeIfAbsent writes to the map, and it is
 atomic per key. So two threads cannot both load."'''),
  ('Android question: "Load a profile and its posts"','TRAP: only the happy path','''viewModelScope.launch {
    val p = async { api.profile() }
    val posts = async { api.posts() }
    _state.value = Ok(p.await(), posts.await())
}''','PATTERN: name the failures too','''viewModelScope.launch {
    _state.value = try {
        coroutineScope {
            val p = async { api.profile() }
            val posts = async { api.posts() }
            Ok(p.await(), posts.await())
        }
    } catch (e: IOException) { Failed }
}
// "If one fails, the other is cancelled. If posts
//  are optional, I would use supervisorScope."''')],
 after_compare='''<div class="card"><h3 style="margin-top:0;">Twelve questions to answer out loud</h3>
      <p>Cover the right side. If you need more than a minute, open that lesson again.</p>'''
 +table(['Question','Lesson'],[
  ['What does <code>volatile</code> give you, and what does it not?','02'],
  ['What are the four conditions for a deadlock? Which one do you break in practice?','34'],
  ['What happens to a coroutine when it is cancelled?','08'],
  ['Why should you not catch <code>Exception</code> around a suspend call?','08'],
  ['<code>StateFlow</code> or <code>SharedFlow</code> for a snackbar?','12'],
  ['How does a Handler get code onto the main thread?','35'],
  ['What happens to your work when Android kills the process?','16'],
  ['When do virtual threads not help?','21'],
  ['What is write skew, and which isolation level stops it?','41'],
  ['How do you make a payment safe to retry?','42'],
  ['Why does a distributed lock need a fencing token?','18'],
  ['How do you publish an event only if the transaction commits?','25']])+'</div>',
 labs=[
  lab('LAB 48.1 · CLASSIC','Dining Philosophers','Fix async <code>eat(forks, left, right, meal)</code>.','<code>await forks[i].lock()</code> waits for fork <code>i</code>, and <code>forks[i].unlock()</code> puts it back. Run <code>await meal()</code> while you hold both. All philosophers must finish, and the forks must be put back even if <code>meal</code> fails.','lab_48_1_forks.js','eat',
   'async function eat(forks, left, right, meal) {\n  await forks[left].lock(); // BUG: a circle is possible\n  await forks[right].lock();\n  await meal();\n  forks[right].unlock();\n  forks[left].unlock();\n}',
   ['Take the fork with the lower number first.','const first = Math.min(left, right); const second = Math.max(left, right);','Put each unlock in its own finally block.'],
   'async function eat(forks, left, right, meal) {\n  const first = Math.min(left, right);\n  const second = Math.max(left, right);\n  await forks[first].lock();\n  try {\n    await forks[second].lock();\n    try {\n      return await meal();\n    } finally {\n      forks[second].unlock();\n    }\n  } finally {\n    forks[first].unlock();\n  }\n}',
   'fun eat(left: Fork, right: Fork, meal: () -> Unit) {\n    val (first, second) = listOf(left, right).sortedBy { it.id }\n    first.lock.withLock { second.lock.withLock { meal() } }\n}\n// Same idea as transferring money: lock the lower account id first.',
   '''async (fn) => {
          const tick = () => new Promise((r) => setTimeout(r, 1));
          const mkFork = () => { let held = false; const q = []; return { get held() { return held; }, async lock() { if (held) await new Promise((r) => q.push(r)); held = true; await tick(); }, unlock() { const next = q.shift(); if (next) next(); else held = false; } }; };
          const limit = (p, ms) => Promise.race([p, new Promise((_, rej) => setTimeout(() => rej(new Error('Deadlock: nobody can eat')), ms))]);
          return runTestCases([
            { name: 'Five philosophers all eat', run: async () => { const forks = Array.from({ length: 5 }, mkFork); let meals = 0; await limit(Promise.all([0, 1, 2, 3, 4].map((i) => fn(forks, i, (i + 1) % 5, async () => { meals++; await tick(); }))), 800); assertEq(meals, 5); } },
            { name: 'Holds both forks during the meal', run: async () => { const forks = [mkFork(), mkFork()]; let both = false; await fn(forks, 1, 0, async () => { both = forks[0].held && forks[1].held; }); assertEq(both, true); assertEq(forks[0].held || forks[1].held, false); } },
            { name: 'Puts the forks back after an error', run: async () => { const forks = [mkFork(), mkFork()]; try { await fn(forks, 0, 1, async () => { throw new Error('hot soup'); }); } catch (err) { /* expected */ } assertEq(forks[0].held || forks[1].held, false); } }
          ]);
        }'''),
  lab('LAB 48.2 · CLASSIC','LRU Cache That Loads Once','Implement <code>createLru(capacity, load)</code> with async <code>get(key)</code>.','Keep the <code>capacity</code> most recently <strong>used</strong> keys. Ten requests for the same missing key call <code>load</code> once. A failed load must not stay in the cache.','lab_48_2_lru.js','createLru',
   'function createLru(capacity, load) {\n  const map = new Map();\n  return {\n    async get(key) {\n      if (map.has(key)) return map.get(key); // BUG: does not count as "used"\n      const value = await load(key);         // BUG: ten requests, ten loads\n      map.set(key, value);                   // BUG: grows for ever\n      return value;\n    }\n  };\n}',
   ['Store the promise, not the value. Then ten requests share it.','A Map keeps insertion order. To mark a key as used, delete it and set it again.','After adding: if (map.size > capacity) map.delete(map.keys().next().value). On failure, delete the key only if it still holds this promise.'],
   'function createLru(capacity, load) {\n  const map = new Map();\n  return {\n    get(key) {\n      let promise = map.get(key);\n      if (promise) {\n        map.delete(key);\n      } else {\n        promise = Promise.resolve().then(() => load(key));\n        promise.catch(() => {\n          if (map.get(key) === promise) map.delete(key);\n        });\n      }\n      map.set(key, promise);\n      if (map.size > capacity) map.delete(map.keys().next().value);\n      return promise;\n    }\n  };\n}',
   'class Lru<K, V>(private val capacity: Int) {\n    private val map = object : LinkedHashMap<K, V>(16, 0.75f, true) {\n        override fun removeEldestEntry(e: Map.Entry<K, V>) = size > capacity\n    }\n    fun get(key: K): V? = synchronized(map) { map[key] }\n    fun put(key: K, value: V) = synchronized(map) { map[key] = value }\n}\n// In a real backend, use Caffeine. In an Android app, use LruCache.',
   '''async (fn) => { const mk = () => { const log = []; return { log, load: async (k) => { log.push(k); await new Promise((r) => setTimeout(r, 1)); if (k === 'bad') throw new Error('down'); return k.toUpperCase(); } }; }; return runTestCases([
          { name: 'Ten requests, one load', run: async () => { const s = mk(); const c = fn(2, s.load); const r = await Promise.all(Array.from({ length: 10 }, () => c.get('a'))); assertEq(r[9], 'A'); assertEq(s.log.length, 1); } },
          { name: 'Removes the least recently USED key', run: async () => { const s = mk(); const c = fn(2, s.load); await c.get('a'); await c.get('b'); await c.get('a'); await c.get('c'); await c.get('a'); assertDeepEq(s.log, ['a', 'b', 'c']); await c.get('b'); assertDeepEq(s.log, ['a', 'b', 'c', 'b']); } },
          { name: 'A failure is not cached', run: async () => { const s = mk(); const c = fn(2, s.load); for (let i = 0; i < 2; i++) { try { await c.get('bad'); } catch (err) { /* expected */ } } assertEq(s.log.length, 2); } }
        ]); }'''),
  lab('LAB 48.3 · CLASSIC','Print A, B, C in Turn','Implement <code>createTurns(n)</code> with async <code>run(i, fn)</code>.','There are <code>n</code> workers, numbered from 0. <code>run(i, fn)</code> waits until it is worker <code>i</code>\'s turn, calls <code>fn()</code>, and passes the turn to the next worker. The order must be 0, 1, 2, 0, 1, 2, however the calls arrive. If <code>fn</code> throws, the turn must still be passed on. Do not use a timer.','lab_48_3_turns.js','createTurns',
   'function createTurns(n) {\n  return {\n    async run(i, fn) { return fn(); } // BUG: whoever comes first\n  };\n}',
   ['Keep turn = 0, and one list of waiting resolvers for each worker.','if (turn !== i) await new Promise((r) => waiting[i].push(r)). The one who passes the turn wakes exactly one.','When passing: turn = (turn + 1) % n, then take one from waiting[turn] and call it. Two calls by the same worker must not both pass, so also keep a busy flag.'],
   'function createTurns(n) {\n  const waiting = Array.from({ length: n }, () => []);\n  let turn = 0;\n  let busy = false;\n  return {\n    async run(i, fn) {\n      if (turn !== i || busy) await new Promise((r) => waiting[i].push(r));\n      busy = true;\n      try {\n        return await fn();\n      } finally {\n        turn = (turn + 1) % n;\n        const next = waiting[turn].shift();\n        if (next) next(); // it stays busy: the turn is handed over directly\n        else busy = false;\n      }\n    }\n  };\n}',
   'val turns = List(3) { Semaphore(if (it == 0) 1 else 0) }\n\nfun worker(i: Int, letter: Char) = thread {\n    repeat(10) {\n        turns[i].acquire()\n        print(letter)\n        turns[(i + 1) % 3].release() // wake exactly the next one\n    }\n}',
   '''async (fn) => runTestCases([
          { name: 'In order, although they arrive backwards', run: async () => { const t = fn(3); const out = []; await Promise.all([2, 1, 0].map((i) => t.run(i, () => out.push('ABC'[i])))); assertEq(out.join(''), 'ABC'); } },
          { name: 'Several rounds', run: async () => { const t = fn(3); const out = []; await Promise.all([2, 2, 1, 0, 1, 0].map((i) => t.run(i, async () => { await new Promise((r) => setTimeout(r, 1)); out.push('ABC'[i]); }))); assertEq(out.join(''), 'ABCABC'); } },
          { name: 'An error does not stop the others', run: async () => { const t = fn(2); let ok = false; const a = t.run(0, () => { throw new Error('x'); }).catch(() => {}); const b = t.run(1, () => { ok = true; }); await Promise.race([Promise.all([a, b]), new Promise((_, rej) => setTimeout(() => rej(new Error('The turn was never passed on')), 300))]); assertEq(ok, true); } }
        ])''')],
 quizzes=[
  q('1. You are asked for a thread-safe LRU cache. What should you say first?','',['I would use a ConcurrentHashMap for this one','I would ask about the size, threads and misses','I would start with a version that has no locks','I would write the tests for the cache at once'],1,['It has no order, so it cannot be an LRU cache on its own.','A minute of questions shows that you think before you build.','Start simple. A lock-free version is hard to get right.','Good, but first you need to know what it should do.']),
  q('2. Why is a read lock not enough for <code>get</code> in an LRU cache?','',['Because a get also changes the order of the keys','Because a read lock lets only one thread enter','Because a read lock is always slower than a mutex','Because a get can return a value that has expired'],0,['Moving the entry is a write to shared state.','It lets many readers enter, and that is the problem.','Not always, and it is not the reason.','An LRU cache has no expiry unless you add it.']),
  q('3. Which sentence best shows that your bounded buffer is correct?','',['"I tested it with many threads, and it passed."','"I used the classes that the JDK recommends."','"Every change to the count is inside the lock."','"The buffer is fast enough for our purposes."'],2,['A passing test cannot prove that a race is absent.','Correct classes can be combined in a wrong way.','It names the rule and the reason why nothing can break it.','Speed is not correctness.']),
  q('4. Philosophers always take the lower-numbered fork first. Which deadlock condition does this break?','',['Mutual exclusion','Hold and wait','No preemption','Circular wait'],3,['A fork still has only one owner.','They still hold one fork while they wait for the other.','Nobody takes a fork away from anyone.','With one global order, no circle can form.']),
  q('5. In a system design interview, you have drawn the happy path. What should come next?','',['The choice of a programming language and framework','What happens when each of the arrows fails or repeats','A second diagram with more details for every class','An estimate of what the servers will cost each month'],1,['It rarely matters at this level.','Failure, retries and limits are where senior answers stand out.','Breadth first. The interviewer will ask for details.','It can come later, if they care.'])])
