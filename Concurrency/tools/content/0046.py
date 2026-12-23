from lesson import *
C=dict(
 slug='on-the-job-code-review', key='cm2027_lesson_46', tags='core android springboot', badge='ON THE JOB',
 title='Lesson 46 — On the Job: Code Review', short='Lesson 46 · On the Job: Code Review',
 eyebrow='On the Job · Lesson 46', h1='On the Job: Review Concurrent Code',
 sub='Tests rarely catch concurrency bugs. Reviewers can. By the end you can read a pull request with five questions in mind, find the race, and explain it in a comment that helps instead of hurts.',
 summary='Find the race in realistic pull requests, including security races, and write comments people want to read.',
 practice='open <code>practice/src/exercises/kotlin/senior/ReviewMe.kt</code>. It has four bugs. Write a review comment for each one <strong>before</strong> you fix it, then run <code>./gradlew test --tests \'*ReviewMe*\'</code>.',
 ask='<em>"Grade my review comment. Is it clear, and is it kind?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://google.github.io/eng-practices/review/reviewer/','How to do a code review (Google)')+', especially "How to write code review comments".</p><p>Then keep these as references: '+link('https://github.com/code-review-checklists/java-concurrency','Java concurrency review checklist')+', '+link('https://cwe.mitre.org/data/definitions/367.html','CWE-367: time-of-check to time-of-use')+' and '+link('https://portswigger.net/web-security/race-conditions','Race conditions (PortSwigger Web Security Academy)')+'.</p>',
 model='''      <h2>Five Questions for Every Pull Request</h2>
      <ol class="cite-list">
        <li><strong>What is shared, and what protects it?</strong> Look for <code>var</code>, maps and lists in singletons, <code>@Service</code> classes, <code>object</code>s and ViewModels.</li>
        <li><strong>Is there a check followed by an act?</strong> Look for <code>if</code> followed by a write, and for a read, then a <code>suspend</code> call, then a write.</li>
        <li><strong>What cancels this work, and what happens then?</strong> Look for <code>GlobalScope</code>, <code>catch (e: Exception)</code> and a missing <code>finally</code>.</li>
        <li><strong>What limits it when ten times more arrives?</strong> Look for unbounded queues, <code>async</code> in a loop, and missing timeouts.</li>
        <li><strong>If it runs twice, is the result still right?</strong> Look for retries, message handlers and scheduled jobs.</li>
      </ol>
      <h3>Lines that deserve a second look</h3>'''
 +table(['You see','Ask'],[
  ['<code>list.parallelStream().forEach { result.add(it) }</code>','Is <code>result</code> thread-safe? Use <code>map</code> and <code>toList</code>. It also shares the common pool with everyone, so never block in it.'],
  ['<code>synchronized</code> around a callback or an HTTP call','What if the callback needs the same lock?'],
  ['<code>state.value = state.value.copy(…)</code>','Why not <code>update { }</code>?'],
  ['<code>lateinit var</code> or a lazy field in a singleton','Can two threads create it at once? Kotlin\'s <code>by lazy</code> is safe.'],
  ['<code>Thread.sleep</code> in a test','What is it waiting for?'],
  ['<code>runBlocking</code> outside <code>main</code> and tests','Which thread does it block?']])
 +'''<h3>When a race is a security hole</h3>
      <p>Attackers send 30 copies of a request in the same instant, on purpose. Each of these is check-then-act:</p>
      <ul class="cite-list">
        <li>Redeem one gift card 30 times.</li>
        <li>Withdraw the same balance twice.</li>
        <li>Try 1,000 PINs before the counter reaches "3 attempts".</li>
      </ul>
      <p>The fix is the one you know: let the database decide in one statement, or with a constraint. Say in the review that this is a <strong>security</strong> problem. That changes its priority.</p>
      <h3>Write a comment that gets fixed</h3>'''
 +table(['Part','Example'],[
  ['What can happen','"Two requests can both pass this <code>if</code> and create two sessions."'],
  ['When','"It needs two logins within about a millisecond, for example a double tap."'],
  ['One way to fix it','"<code>computeIfAbsent</code> would make it one step."'],
  ['How serious','"I think this blocks the merge, since it logs people out."']])
 +'<p>Comment on the code, not on the person. If you are not sure, ask: "What happens if two threads get here together?" Often the author finds the answer, and learns more that way.</p>',
 sim_h='A Gift Card and 3 Requests', sim_lead='The card is worth $50. Predict the attacker\'s balance.',
 sim={
  'bad':dict(label='The pull request',lanes=['Request 1','Request 2','Request 3','Balance'],verdict='$150 from a $50 card. Every request passed the check before any of them marked the card.',steps=S(
   ('','All three arrive in the same millisecond.','ta:used?','tb:used?','io:used?','idle:$0'),
   ('warn','All three read used = false.','ta:no','tb:no','io:no','idle:$0'),
   ('bad','Each one adds $50 and marks the card.','bad:+$50','bad:+$50','bad:+$50','bad:$150'))),
  'good':dict(label='After your review',lanes=['Request 1','Request 2','Request 3','Balance'],verdict='UPDATE … WHERE used = false changed one row in total.',steps=S(
   ('','All three run the same UPDATE. The row lock lets one through.','ta:UPDATE','idle:waits','idle:waits','idle:$0'),
   ('good','It changed 1 row, so request 1 adds the money and commits.','ta:1 row','idle:waits','idle:waits','ta:$50'),
   ('good','The others change 0 rows and answer "already used".','idle:done','tb:0 rows','io:0 rows','ta:$50')))},
 compare=[
  ('Pull request 1: "Add login sessions"','WHAT YOU GET','''@Service
class Sessions {
    private val byUser = HashMap<Long, Session>()

    fun get(id: Long): Session {
        if (id !in byUser) byUser[id] = create(id)
        return byUser[id]!!
    }
}''','WHAT YOU SUGGEST','''@Service
class Sessions {
    private val byUser = ConcurrentHashMap<Long, Session>()

    fun get(id: Long): Session =
        byUser.computeIfAbsent(id, ::create)
}
// Next question: who removes old sessions?
// This map only ever grows.'''),
  ('Pull request 2: "Speed up the import"','WHAT YOU GET','''suspend fun import(ids: List<Long>) = coroutineScope {
    val done = mutableListOf<Item>()
    ids.forEach { id ->
        launch(Dispatchers.IO) { done += api.load(id) }
    }
    done // returned before anything has finished
}''','WHAT YOU SUGGEST','''suspend fun import(ids: List<Long>) = coroutineScope {
    val limit = Semaphore(8)
    ids.map { id ->
        async { limit.withPermit { api.load(id) } }
    }.awaitAll()
}
// Three bugs: a shared list, no waiting, no limit'''),
  ('Pull request 3: "Redeem gift cards"','WHAT YOU GET','''@Transactional
fun redeem(code: String, user: Long) {
    val card = cards.findByCode(code)
    require(!card.used) { "Already used" }
    card.used = true
    accounts.add(user, card.value)
}''','WHAT YOU SUGGEST','''@Transactional
fun redeem(code: String, user: Long) {
    // UPDATE cards SET used = true
    // WHERE code = :code AND used = false
    require(cards.markUsed(code) == 1) { "Already used" }
    accounts.add(user, cards.valueOf(code))
}
// Please add a test with 20 parallel requests.''')],
 after_compare='',
 labs=[
  lab('LAB 46.1 · SECURITY','Close the Race in the PIN Check','Fix async <code>tryPin(store, user, pin)</code>. At most 3 wrong attempts are allowed.','<code>await store.attempts(user)</code> may be old by the time you use it. <code>await store.addAttempt(user)</code> adds one and returns the <strong>new</strong> total in one step. <code>await store.check(user, pin)</code> returns whether the PIN is right. Return <code>"locked"</code>, <code>"wrong"</code> or <code>"ok"</code>. The PIN must be checked at most 3 times, even with 50 requests at once. On success, call <code>await store.reset(user)</code>.','lab_46_1_pin.js','tryPin',
   'async function tryPin(store, user, pin) {\n  if (await store.attempts(user) >= 3) return "locked"; // BUG: 50 requests pass here\n  const ok = await store.check(user, pin);\n  if (ok) { await store.reset(user); return "ok"; }\n  await store.addAttempt(user);\n  return "wrong";\n}',
   ['Count the attempt BEFORE you check the PIN, not after.','const n = await store.addAttempt(user) gives each request its own number.','if (n > 3) return "locked"; then check the PIN.'],
   'async function tryPin(store, user, pin) {\n  const n = await store.addAttempt(user);\n  if (n > 3) return "locked";\n  if (!(await store.check(user, pin))) return "wrong";\n  await store.reset(user);\n  return "ok";\n}',
   'UPDATE users SET attempts = attempts + 1\nWHERE id = :id\nRETURNING attempts;\n-- "Reserve first, then act" is the general pattern:\n-- take the seat, the attempt or the quota before you do the work.',
   '''async (fn) => {
          const tick = () => new Promise((r) => setTimeout(r, 1));
          const mk = () => { const s = { n: 0, checks: 0 }; return { s, async attempts() { const v = s.n; await tick(); return v; }, async addAttempt() { const v = ++s.n; await tick(); return v; }, async check(_, pin) { s.checks++; await tick(); return pin === '1234'; }, async reset() { s.n = 0; } }; };
          return runTestCases([
            { name: 'The right PIN works, and resets the counter', run: async () => { const st = mk(); assertEq(await fn(st, 'ada', '0000'), 'wrong'); assertEq(await fn(st, 'ada', '1234'), 'ok'); assertEq(st.s.n, 0); } },
            { name: 'Locked after three wrong ones', run: async () => { const st = mk(); const r = []; for (let i = 0; i < 4; i++) r.push(await fn(st, 'ada', '0000')); assertDeepEq(r, ['wrong', 'wrong', 'wrong', 'locked']); } },
            { name: '50 guesses at once get 3 checks', run: async () => { const st = mk(); await Promise.all(Array.from({ length: 50 }, (_, i) => fn(st, 'ada', String(i)))); assertEq(st.s.checks, 3, `The attacker got ${st.s.checks} guesses`); } }
          ]);
        }'''),
  lab('LAB 46.2 · CACHES','The Old Value That Came Back','Fix <code>createStore(db)</code> with async <code>read(key)</code> and <code>write(key, value)</code>.','A slow <code>read</code> can put an old value back into the cache after a <code>write</code> has removed it. Give each key a version, and raise it on every write. A read stores its result only if the version is still the one it started with. A write must also clear the key <strong>after</strong> the database has changed.','lab_46_2_cache.js','createStore',
   'function createStore(db) {\n  const cache = new Map();\n  return {\n    async read(key) {\n      if (cache.has(key)) return cache.get(key);\n      const value = await db.get(key);\n      cache.set(key, value); // BUG: may be older than a write that has just finished\n      return value;\n    },\n    async write(key, value) {\n      cache.delete(key);\n      await db.set(key, value);\n    }\n  };\n}',
   ['Keep versions in a Map, and treat a missing one as 0.','read: const before = version(key); after the await, cache only if version(key) === before.','write: await db.set first, then raise the version and delete the cached value.'],
   'function createStore(db) {\n  const cache = new Map();\n  const versions = new Map();\n  const version = (key) => versions.get(key) || 0;\n  return {\n    async read(key) {\n      if (cache.has(key)) return cache.get(key);\n      const before = version(key);\n      const value = await db.get(key);\n      if (version(key) === before) cache.set(key, value);\n      return value;\n    },\n    async write(key, value) {\n      await db.set(key, value);\n      versions.set(key, version(key) + 1);\n      cache.delete(key);\n    }\n  };\n}',
   '// Across servers this is harder. Common answers:\n//  - a short expiry, so that a wrong value does not live long\n//  - store the row version with the value, and refuse older ones\n//  - let one place, such as a change stream, update the cache',
   '''async (fn) => {
          const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
          const mk = (v) => { const s = { v, gets: 0, slow: 0 }; return { s, async get() { s.gets++; const x = s.v; await sleep(s.slow); return x; }, async set(_, x) { await sleep(1); s.v = x; } }; };
          return runTestCases([
            { name: 'Caches reads', run: async () => { const db = mk('a'); const st = fn(db); await st.read('k'); await st.read('k'); assertEq(db.s.gets, 1); } },
            { name: 'You read what was written', run: async () => { const db = mk('a'); const st = fn(db); await st.read('k'); await st.write('k', 'b'); assertEq(await st.read('k'), 'b'); } },
            { name: 'A slow read cannot bring back the old value', run: async () => { const db = mk('old'); const st = fn(db); db.s.slow = 20; const r = st.read('k'); await sleep(2); await st.write('k', 'new'); await r; db.s.slow = 0; assertEq(await st.read('k'), 'new', 'The old value is stuck in the cache'); } },
            { name: 'Nor can a read during the write', run: async () => { const db = mk('old'); const st = fn(db); const w = st.write('k', 'new'); await st.read('k'); await w; assertEq(await st.read('k'), 'new'); } }
          ]);
        }'''),
  lab('LAB 46.3 · LIMITS','async in a Loop','Implement <code>mapLimit(items, limit, fn)</code>.','Run <code>await fn(item)</code> for every item, with at most <code>limit</code> at the same time. Return the results in item order. When one fails, reject with that error and <strong>start no more</strong>.','lab_46_3_limit.js','mapLimit',
   'async function mapLimit(items, limit, fn) {\n  return Promise.all(items.map(fn)); // BUG: 10,000 requests at once\n}',
   ['Start limit workers. Each one takes the next index until there are none left.','let next = 0; and in a worker: while (next < items.length) { const i = next++; results[i] = await fn(items[i]); }','On an error, set next = items.length so that the other workers stop, then throw it again.'],
   'async function mapLimit(items, limit, fn) {\n  const results = new Array(items.length);\n  let next = 0;\n  const worker = async () => {\n    while (next < items.length) {\n      const i = next++;\n      try {\n        results[i] = await fn(items[i]);\n      } catch (err) {\n        next = items.length;\n        throw err;\n      }\n    }\n  };\n  await Promise.all(Array.from({ length: limit }, worker));\n  return results;\n}',
   'suspend fun <A, B> List<A>.mapLimit(limit: Int, f: suspend (A) -> B): List<B> =\n    coroutineScope {\n        val permits = Semaphore(limit)\n        map { async { permits.withPermit { f(it) } } }.awaitAll()\n    }',
   '''async (fn) => {
          const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
          return runTestCases([
            { name: 'Results are in order', run: async () => assertDeepEq(await fn([3, 1, 2], 2, async (n) => { await sleep(n); return n * 10; }), [30, 10, 20]) },
            { name: 'Uses the limit, and never more', run: async () => { let a = 0; let peak = 0; await fn(Array.from({ length: 20 }, (_, i) => i), 4, async () => { a++; peak = Math.max(peak, a); await sleep(1); a--; }); assertEq(peak, 4); } },
            { name: 'Stops after a failure', run: async () => { let n = 0; let msg = ''; try { await fn(Array.from({ length: 50 }, (_, i) => i), 2, async (i) => { n++; await sleep(1); if (i === 2) throw new Error('boom'); }); } catch (err) { msg = err.message; } await sleep(10); assertEq(msg, 'boom'); assertEq(n < 8, true, `Started ${n} items`); } }
          ]);
        }''')],
 quizzes=[
  q('1. What is your main comment on this Spring service?','@Service class Stats {\n    private var total = 0\n    fun onSale(amount: Int) { total += amount }\n}',['The amount should be a Long for larger sales','The class needs an interface to be testable','The field is shared by all requests, unprotected','The function should be suspend for performance'],2,['That may be true, but it is not the bug.','It does not affect correctness.','One instance serves every request thread, so updates are lost. A restart also sets it to zero.','Nothing here waits.']),
  q('2. Which one is a race that an attacker can use?','',['if (coupon.left > 0) { apply(); coupon.left-- }','val token = SecureRandom().nextLong().toString()','if (password.length < 12) throw WeakPassword()','logger.info("Login of user {} was refused", id)'],0,['Many requests can pass the check before the first decrement.','Random values are not shared state.','A pure check with no action that depends on shared state.','Logging does not decide anything.']),
  q('3. What is wrong here?','val names = ArrayList<String>()\nusers.parallelStream().forEach { names.add(it.name) }',['The stream is slower than an ordinary for loop','The list is not thread-safe, so names can be lost','The names must be sorted before they are added','The stream has to be closed when it is finished'],1,['Perhaps, but it is not the worst problem.','It can also throw. Use users.map { it.name }.','Order is a separate question.','Streams over collections do not need closing.']),
  q('4. Which review comment is most likely to get the bug fixed?','',['"This code is not thread-safe. Please fix it."','"Did you test this? It looks wrong to me."','"We never write code like this in our team."','"Two taps can both pass here. Try update {}?"'],3,['The author does not know what can happen, or when.','It puts the author on the defensive.','It is about the person, and it explains nothing.','It says what can happen, when, and how to fix it.']),
  q('5. A PR calls <code>listener.onChange()</code> while holding a lock. Why is that risky?','',['The listener may take another lock, or call back','The listener will be called more than one time','The listener cannot read any values in the lock','The listener runs on a different thread by then'],0,['You do not control what it does. Copy the listeners inside the lock, and call them outside.','A lock does not cause that.','It can read whatever it likes.','It runs on the same thread, with the lock held.'])])
