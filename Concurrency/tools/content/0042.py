from lesson import *
C=dict(
 slug='redis-cache-stampede-sagas', key='cm2027_lesson_42', tags='springboot systems', badge='DISTRIBUTED',
 title='Lesson 42 — Redis, Cache Stampedes and Sagas', short='Lesson 42 · Redis &amp; Sagas',
 eyebrow='Mid-Level Backend · Lesson 42', h1='Redis, Cache Stampedes and Sagas',
 sub='Once you run several servers, a <code>Mutex</code> only protects one of them. By the end you can share state through Redis safely, survive a popular key expiring, and undo work that spans several services.',
 summary='Share state between servers, survive a hot key expiring, and undo work across services.',
 practice='open <code>practice/</code>, fix <code>src/exercises/kotlin/backend/HotCache.kt</code>, then run <code>./gradlew test --tests \'*HotCache*\'</code>.',
 ask='<em>"Should I use a Redis lock or a database constraint for this?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://redis.io/docs/latest/develop/clients/patterns/distributed-locks/','Distributed Locks with Redis')+', then '+link('https://martin.kleppmann.com/2016/02/08/how-to-do-distributed-locking.html','Martin Kleppmann\'s reply')+'. Reading both sides is worth more than either one.</p><p>Then keep these as references: '+link('https://redis.io/docs/latest/develop/programmability/eval-intro/','Lua scripts in Redis')+', '+link('https://cseweb.ucsd.edu/~avattani/papers/cache_stampede.pdf','Optimal Probabilistic Cache Stampede Prevention')+' and '+link('https://microservices.io/patterns/data/saga.html','The saga pattern')+'.</p>',
 model='''      <h2>Redis Runs One Command at a Time</h2>
      <p class="section-lead">Redis executes commands one after another, so each single command is atomic. Two commands are not. It is the same rule as <code>ConcurrentHashMap</code> (Lesson 33), now between servers.</p>'''
 +table(['You need','Trap','Use'],[
  ['A counter','<code>GET</code>, add, <code>SET</code>','<code>INCR</code>'],
  ['Claim something once','<code>EXISTS</code>, then <code>SET</code>','<code>SET key id NX PX 30000</code>'],
  ['Several steps as one','Several calls','A Lua script. Nothing else runs in the middle.'],
  ['Count and expire','<code>INCR</code>, crash, no <code>EXPIRE</code>','Both in one script']])
 +'''<h3>A lock in Redis is a lease</h3>
      <p>It expires by itself, so that a crashed server does not hold it for ever. That has a price: a server that pauses too long still <em>believes</em> it has the lock.</p>
      <ul class="cite-list">
        <li><strong>Put your own random ID in it</strong>, and delete it only if the ID is still yours. Otherwise you delete the next owner\'s lock.</li>
        <li><strong>Use it to avoid duplicate work, not to guarantee correctness.</strong> If a mistake costs money, let the database decide with a constraint or a fencing token (Lesson 18).</li>
      </ul>
      <h3>Cache stampede: a popular key expires</h3>
      <p>1,000 requests a second read a cached page that takes 2 seconds to build. When it expires, about 2,000 requests start building it, and the database falls over. Three defences, often used together:</p>'''
 +table(['Defence','How'],[
  ['Single flight','One caller per server rebuilds, and the others wait for it'],
  ['Serve stale','Return the old value at once, and refresh in the background'],
  ['Spread the expiry','Random extra time on each key, or a chance to refresh early that grows as the expiry gets closer']])
 +'''<h3>Sagas: when one transaction cannot cover it</h3>
      <p>Book a trip: flight, hotel, card. These are three services with three databases, so there is no common rollback. A <strong>saga</strong> runs the steps in order and gives each one an <strong>undo</strong>. If the card fails, cancel the hotel, then the flight.</p>
      <ul class="cite-list">
        <li>Save progress after each step, so that a restarted server can continue.</li>
        <li>Steps and undos must be <strong>idempotent</strong>, since they will be repeated (Lesson 38).</li>
        <li>Put steps that cannot be undone, such as sending an email, last.</li>
        <li>Others can see the half-finished state. Show it honestly: "Booking in progress".</li>
      </ul>''',
 sim_h='The Hot Key Expires', sim_lead='Five requests arrive while a value is being rebuilt. Predict how many queries reach the database.',
 sim={
  'none':dict(label='No protection',lanes=['Requests','Cache','Database'],verdict='Five identical slow queries. With 1,000 requests a second it is an outage.',steps=S(
   ('','The key expires.','ta:req 1','sw:expired','io:query 1'),
   ('warn','More requests arrive before the first one is done.','ta:req 2–5','bad:miss ×4','bad:query 2–5'),
   ('bad','The database slows down, so the rebuild takes longer and more requests miss.','bad:waiting','bad:empty','bad:overload'))),
  'single':dict(label='Single flight',lanes=['Requests','Cache','Database'],verdict='One query, but everyone waited 2 seconds for it.',steps=S(
   ('','Request 1 misses and starts the rebuild.','ta:req 1','sw:expired','io:query 1'),
   ('good','Requests 2 to 5 join it.','idle:req 2–5 wait','sw:loading','io:query 1'),
   ('good','All five get the result.','ta:5 answers','ta:fresh','idle:'))),
  'stale':dict(label='Serve stale',lanes=['Requests','Cache','Database'],verdict='One query, and nobody waited. The price is data that is slightly old.',steps=S(
   ('','The value is older than its soft limit, but it is still there.','ta:req 1','sw:stale','io:'),
   ('good','Request 1 gets the old value now and starts a refresh in the background.','ta:answer','sw:stale','io:query 1'),
   ('good','Requests 2 to 5 get the old value as well.','ta:4 answers','sw:stale','io:query 1'),
   ('good','The refresh is done, and new requests get the new value.','ta:req 6','ta:fresh','idle:')))},
 compare=[
  ('Pattern 1: Release only your own lock','TRAP: plain DEL','''SET lock:report 1 NX PX 30000
-- the work takes 40 seconds, the lock expires,
-- and another server takes it...
DEL lock:report   -- deletes THEIR lock''','PATTERN: compare, then delete, in one script','''SET lock:report 7f3a… NX PX 30000

-- release.lua
if redis.call("GET", KEYS[1]) == ARGV[1] then
    return redis.call("DEL", KEYS[1])
end
return 0'''),
  ('Pattern 2: A rate limit with an end','TRAP: a crash leaves a user blocked for ever','''val n = redis.incr("rate:$user")
if (n == 1L) redis.expire("rate:$user", 60)
// crash between the two: the counter never expires''','PATTERN: one script','''-- limit.lua
local n = redis.call("INCR", KEYS[1])
if n == 1 then
    redis.call("EXPIRE", KEYS[1], 60)
end
return n'''),
  ('Pattern 3: A saga that survives a restart','TRAP: undo in a catch block','''try {
    flight.book(); hotel.book(); card.charge()
} catch (e: Exception) {
    hotel.cancel(); flight.cancel()
} // power cut after hotel.book()?
  // Nobody ever cancels.''','PATTERN: save each step','''saga.start(tripId)               // a row in your DB
for (step in steps) {
    step.run(tripId)             // idempotent
    saga.markDone(tripId, step)
}
// A scheduled job finds sagas that stopped halfway
// and continues them, or runs the undos in reverse.''')],
 after_compare='<div class="callout tip"><strong>Do you need Redis at all?</strong> For one server, use memory. For correctness, use the database you already have. Redis is worth it for speed: caches, rate limits, sessions and short-lived coordination.</div>',
 labs=[
  lab('LAB 42.1 · LEASE','Lock and Unlock Safely','Implement <code>createLocks(now)</code> with <code>acquire(name, owner, ttlMs)</code> and <code>release(name, owner)</code>.','<code>now()</code> gives the time. <code>acquire</code> returns <code>true</code> if the lock is free or has expired. <code>release</code> deletes it only if <code>owner</code> still holds it, and returns whether it did.','lab_42_1_lease.js','createLocks',
   'function createLocks(now) {\n  const locks = new Map();\n  return {\n    acquire(name, owner, ttlMs) {\n      if (locks.has(name)) return false; // BUG: a crashed owner blocks everyone for ever\n      locks.set(name, { owner });\n      return true;\n    },\n    release(name, owner) { return locks.delete(name); } // BUG: deletes anybody\\\'s lock\n  };\n}'.replace("\\\\\\'","\\'"),
   ['Store the expiry with the owner: { owner, until: now() + ttlMs }.','A lock counts as held only while now() < until.','In release, read the entry and delete it only if it is not expired and entry.owner === owner.'],
   'function createLocks(now) {\n  const locks = new Map();\n  const held = (name) => {\n    const lock = locks.get(name);\n    return lock && now() < lock.until ? lock : null;\n  };\n  return {\n    acquire(name, owner, ttlMs) {\n      if (held(name)) return false;\n      locks.set(name, { owner, until: now() + ttlMs });\n      return true;\n    },\n    release(name, owner) {\n      if (held(name)?.owner !== owner) return false;\n      locks.delete(name);\n      return true;\n    }\n  };\n}',
   'val id = UUID.randomUUID().toString()\nval mine = redis.opsForValue().setIfAbsent("lock:report", id, Duration.ofSeconds(30))\nif (mine == true) {\n    try { buildReport() }\n    finally { redis.execute(releaseScript, listOf("lock:report"), id) }\n}',
   '''async (fn) => runTestCases([
          { name: 'One owner at a time', run: () => { const l = fn(() => 0); assertEq(l.acquire('r', 'a', 100), true); assertEq(l.acquire('r', 'b', 100), false); assertEq(l.release('r', 'a'), true); assertEq(l.acquire('r', 'b', 100), true); } },
          { name: 'A crashed owner loses it after the time limit', run: () => { let t = 0; const l = fn(() => t); l.acquire('r', 'a', 100); t = 99; assertEq(l.acquire('r', 'b', 100), false); t = 100; assertEq(l.acquire('r', 'b', 100), true); } },
          { name: 'A slow owner cannot release the next one', run: () => { let t = 0; const l = fn(() => t); l.acquire('r', 'a', 100); t = 150; l.acquire('r', 'b', 100); assertEq(l.release('r', 'a'), false); assertEq(l.acquire('r', 'c', 100), false, 'B still holds the lock'); } }
        ])'''),
  lab('LAB 42.2 · STAMPEDE','Serve Stale, Refresh Once','Implement <code>createCache(load, softMs, now)</code> with async <code>get()</code> for one hot key.','First use: load, and share that load between callers. Younger than <code>softMs</code>: return it. Older: return the <strong>old</strong> value at once and start one refresh in the background. If a refresh fails, keep the old value, and let the next <code>get</code> try again.','lab_42_2_stale.js','createCache',
   'function createCache(load, softMs, now) {\n  let value, loadedAt;\n  return {\n    async get() {\n      if (loadedAt === undefined || now() - loadedAt >= softMs) {\n        value = await load(); // BUG: everyone loads, and everyone waits\n        loadedAt = now();\n      }\n      return value;\n    }\n  };\n}',
   ['Write a refresh() that returns the running load if there is one.','If there is no value yet: return refresh(). If it is stale: call refresh() without await, and return the old value.','A background failure needs refresh().catch(() => {}), and inFlight must be cleared in finally.'],
   'function createCache(load, softMs, now) {\n  let entry = null;\n  let inFlight = null;\n  const refresh = () => {\n    if (!inFlight) {\n      inFlight = (async () => {\n        try {\n          entry = { value: await load(), at: now() };\n          return entry.value;\n        } finally {\n          inFlight = null;\n        }\n      })();\n    }\n    return inFlight;\n  };\n  return {\n    async get() {\n      if (!entry) return refresh();\n      if (now() - entry.at >= softMs) refresh().catch(() => {});\n      return entry.value;\n    }\n  };\n}',
   '// Caffeine does this for you, inside one server:\nval cache = Caffeine.newBuilder()\n    .refreshAfterWrite(Duration.ofMinutes(1))   // serve old, refresh in background\n    .expireAfterWrite(Duration.ofMinutes(10))   // hard limit\n    .build<String, Page> { key -> buildPage(key) }',
   '''async (fn) => {
          const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
          return runTestCases([
            { name: 'The first five callers share one load', run: async () => { let n = 0; const c = fn(async () => { await sleep(3); return ++n; }, 100, () => 0); assertDeepEq(await Promise.all([c.get(), c.get(), c.get(), c.get(), c.get()]), [1, 1, 1, 1, 1]); } },
            { name: 'Stale: old value now, one refresh behind it', run: async () => { let n = 0; let t = 0; const c = fn(async () => { await sleep(5); return ++n; }, 100, () => t); await c.get(); t = 99; assertEq(await c.get(), 1); assertEq(n, 1); t = 100; assertDeepEq(await Promise.all([c.get(), c.get(), c.get()]), [1, 1, 1]); await sleep(20); assertEq(n, 2, 'Expected exactly one refresh'); assertEq(await c.get(), 2); } },
            { name: 'A failed refresh keeps the old value', run: async () => { let n = 0; let t = 0; const c = fn(async () => { if (++n === 2) throw new Error('db down'); return 'v' + n; }, 100, () => t); await c.get(); t = 200; assertEq(await c.get(), 'v1'); await sleep(5); assertEq(await c.get(), 'v1'); await sleep(5); assertEq(await c.get(), 'v3'); } }
          ]);
        }'''),
  lab('LAB 42.3 · SAGA','Undo in Reverse','Implement async <code>runSaga(steps)</code>.','Each step is <code>{ name, run, undo }</code>, and both functions are async. Run them in order. If one fails, call <code>undo</code> for the steps that <strong>finished</strong>, last one first. An undo that fails is tried again, up to 3 times. Return <code>{ ok: true }</code>, or <code>{ ok: false, failed: name, stuck: [names whose undo never worked] }</code>.','lab_42_3_saga.js','runSaga',
   'async function runSaga(steps) {\n  for (const step of steps) {\n    try {\n      await step.run();\n    } catch (err) {\n      for (const s of steps) await s.undo(); // BUG: undoes everything, in the wrong order\n      return { ok: false, failed: step.name, stuck: [] };\n    }\n  }\n  return { ok: true };\n}',
   ['Keep a list called done, and push each step after its run() succeeds.','After a failure, loop over done.reverse().','For each undo, try up to 3 times. If all of them fail, add the name to stuck and continue with the next.'],
   'async function runSaga(steps) {\n  const done = [];\n  for (const step of steps) {\n    try {\n      await step.run();\n      done.push(step);\n    } catch (err) {\n      const stuck = [];\n      for (const s of done.reverse()) {\n        let undone = false;\n        for (let i = 0; i < 3 && !undone; i++) {\n          try { await s.undo(); undone = true; } catch (e) { /* try again */ }\n        }\n        if (!undone) stuck.push(s.name);\n      }\n      return { ok: false, failed: step.name, stuck };\n    }\n  }\n  return { ok: true };\n}',
   '// "stuck" is a real state. Alert a person: money may be held.\n// If run() TIMED OUT, you do not know whether it worked.\n// Undo that step as well, and make undo safe when there is nothing to undo.',
   '''async (fn) => {
          const mk = (log, failing = {}) => ['flight', 'hotel', 'card'].map((name) => ({ name, run: async () => { if (failing.run === name) throw new Error('x'); log.push('+' + name); }, undo: async () => { if ((failing.undo?.[name] || 0) > 0) { failing.undo[name]--; throw new Error('y'); } log.push('-' + name); } }));
          return runTestCases([
            { name: 'All steps succeed', run: async () => { const log = []; assertDeepEq(await fn(mk(log)), { ok: true }); assertDeepEq(log, ['+flight', '+hotel', '+card']); } },
            { name: 'Undoes finished steps in reverse', run: async () => { const log = []; assertDeepEq(await fn(mk(log, { run: 'card' })), { ok: false, failed: 'card', stuck: [] }); assertDeepEq(log, ['+flight', '+hotel', '-hotel', '-flight']); } },
            { name: 'Nothing to undo when the first step fails', run: async () => { const log = []; await fn(mk(log, { run: 'flight' })); assertDeepEq(log, []); } },
            { name: 'Retries an undo, and reports one that is stuck', run: async () => { const log = []; const r = await fn(mk(log, { run: 'card', undo: { hotel: 99, flight: 2 } })); assertDeepEq(r.stuck, ['hotel']); assertDeepEq(log, ['+flight', '+hotel', '-flight']); } }
          ]);
        }''')],
 quizzes=[
  q('1. Why is <code>INCR</code> safe with 50 servers, while <code>GET</code> + <code>SET</code> is not?','',['INCR is sent over a faster network connection','INCR is one command, so nothing runs in the middle','INCR locks the whole database for one second','INCR is copied to all of the replicas first'],1,['Speed is not what makes it safe.','Redis runs commands one at a time. Between GET and SET, others can act.','No lock is needed.','Replication happens afterwards.']),
  q('2. A server takes a 30-second Redis lock, then pauses for 40 seconds. What is true when it wakes up?','',['Its lock was extended by Redis while the server was paused','Its process gets an exception straight from the Redis client','It believes it has the lock, but another may own it','It still has the lock, as only the owner can free it'],2,['Nothing renews it during the pause.','It finds out only if it asks.','That is why correctness needs a fencing token or a constraint.','The lock expires by itself after 30 seconds.']),
  q('3. A cached page is built in 2 seconds and read 1,000 times a second. It expires. About how many builds start without protection?','',['About 2,000, until the first build is finished','About 1, since the cache blocks the other reads','About 50, since that is the usual pool size','About 1,000,000, as each read tries many times'],0,['1,000 per second for 2 seconds, and more if the database slows down.','An ordinary cache does not do that.','A pool limits the queries running at once. The rest still queue.','Each request starts one build.']),
  q('4. In a trip saga the card charge fails. The flight and the hotel are booked. What comes next?','',['Roll back the shared transaction of all three','Charge the card again until it has worked','Leave both, and let the customer cancel them','Cancel the hotel first, and then the flight'],3,['There is no shared transaction. Each service has its own database.','A declined card will not change its mind.','The customer would pay for a trip they do not have.','Undo in reverse order, each with an idempotent call.']),
  q('5. You must make sure that a coupon is used only once, across all servers. What is the most reliable choice?','',['A unique constraint in the orders database','A Redis lock that lasts for thirty seconds','A Mutex inside of the coupon service class','A cache entry that marks the coupon as used'],0,['It cannot expire or be evicted, and it commits together with the order.','Locks can expire while the work is still running.','That protects one server only.','Cache entries can be evicted.'])])
