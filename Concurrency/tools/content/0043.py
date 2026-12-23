from lesson import *
C=dict(
 slug='on-the-job-backend-tickets', key='cm2027_lesson_43', tags='springboot systems', badge='ON THE JOB',
 title='Lesson 43 — On the Job: Backend Tickets', short='Lesson 43 · On the Job: Backend Tickets',
 eyebrow='On the Job · Lesson 43', h1='On the Job: Eight Backend Tickets',
 sub='Backend concurrency bugs often look like something else: "the site is slow", "the report was sent three times". By the end you can go from the symptom to the cause, and stop a small problem from becoming an outage.',
 summary='Overselling, empty connection pools, a cron job that runs three times, retry storms and events out of order.',
 practice='open <code>practice/</code>, build a bulkhead in <code>src/exercises/kotlin/backend/Bulkhead.kt</code>, then run <code>./gradlew test --tests \'*Bulkhead*\'</code>.',
 ask='<em>"Our p99 doubled, but CPU is at 20%. Where do I look first?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://sre.google/sre-book/addressing-cascading-failures/','Addressing Cascading Failures (Google SRE book)')+'.</p><p>Then keep these as references: '+link('https://sre.google/sre-book/handling-overload/','Handling Overload')+', '+link('https://aws.amazon.com/builders-library/timeouts-retries-and-backoff-with-jitter/','Timeouts, retries and backoff with jitter (AWS)')+' and '+link('https://github.com/brettwooldridge/HikariCP/wiki/About-Pool-Sizing','About Pool Sizing (HikariCP)')+'.</p>',
 model='''      <h2>Ticket → Cause → Fix</h2>
      <p class="section-lead">Cover the two right-hand columns and try to name the cause yourself.</p>'''
 +table(['Ticket','Likely cause','Fix'],[
  ['1. "We sold 103 tickets for 100 seats"','Read, check, write','One atomic <code>UPDATE</code> (Lesson 41)'],
  ['2. "Connection is not available, request timed out after 30000ms"','Connections held during HTTP calls, or leaked','Shorter transactions, and calls outside them (Lesson 24)'],
  ['3. "The daily report was sent three times"','<code>@Scheduled</code> runs on every server','Claim the run in the database'],
  ['4. "A 10-second blip became a 30-minute outage"','Every client and layer retried','Retry in one layer, with jitter and a budget'],
  ['5. "Everything is slow, and CPU is low"','Threads are waiting for one slow dependency','Timeouts and a bulkhead'],
  ['6. "The order says SHIPPED, then goes back to PAID"','Events were applied out of order','Order by key, and ignore older versions'],
  ['7. "The queue keeps growing"','Consumers are slower than producers','Measure the lag. Add partitions and consumers, or make each message cheaper.'],
  ['8. "Requests fail during every deploy"','The process stopped before its work was done','Graceful shutdown (Lesson 26)']])
 +'''<h3>How a retry storm grows</h3>
      <p>Three layers each try 3 times. One user click becomes 3 × 3 × 3 = <strong>27</strong> calls to the database, which was already struggling. Rules:</p>
      <ul class="cite-list">
        <li><strong>Retry in one layer only</strong>, normally the one closest to the failure.</li>
        <li><strong>Add jitter</strong>, or all clients come back at the same second.</li>
        <li><strong>Set a budget:</strong> retries may add at most, say, 10% more traffic. When it is used up, fail.</li>
        <li>Never retry a <code>400</code>. It will not get better.</li>
      </ul>
      <h3>Pass the deadline along</h3>
      <p>The user waits 2 seconds. If the gateway has already used 1.8 of them, the next service should know that only 0.2 are left. Without this, servers work hard on answers that nobody is waiting for. gRPC passes deadlines for you. Over HTTP, send a header and subtract at each step.</p>
      <h3>Say no early</h3>
      <p>A server that accepts everything gives everyone a slow failure. <strong>Load shedding</strong> refuses the extra requests at once with <code>503</code> and <code>Retry-After</code>, so the others stay fast. A <strong>bulkhead</strong> gives each dependency its own small limit, so one slow partner cannot take every thread.</p>
      <h3>Order and "exactly once"</h3>
      <p>Kafka keeps order <strong>within one partition</strong>. Use the order ID as the message key, and all events of an order stay in order. Retries and dead-letter topics can still move things around, so put a version number in each event and ignore old ones.</p>''',
 sim_h='A Payment Partner Becomes Slow', sim_lead='The partner now takes 30 seconds instead of 100ms. Predict what happens to pages that do not use it.',
 sim={
  'none':dict(label='No limits',lanes=['200 threads','Partner','Home page'],verdict='The whole site is down because of one partner that most pages never use.',steps=S(
   ('','20 payment requests a second, each waiting 30 seconds.','ta:20 busy','sw:30s each','ta:OK'),
   ('warn','After 5 seconds, 100 threads are waiting.','sw:100 busy','sw:30s each','ta:OK'),
   ('bad','After 10 seconds, all 200 threads are waiting. Nobody can serve the home page.','bad:200 busy','sw:30s each','bad:down'))),
  'bulkhead':dict(label='Bulkhead + timeout',lanes=['200 threads','Partner','Home page'],verdict='Payments fail quickly. Everything else works.',steps=S(
   ('','At most 20 threads may call the partner, with a 2-second timeout.','ta:20 busy','sw:30s each','ta:OK'),
   ('good','Request 21 is refused at once: "Payments are busy, try again".','ta:20 busy','sw:20 max','ta:OK'),
   ('good','180 threads stay free for the rest of the site.','ta:180 free','sw:20 max','ta:OK'))),
  'cron':dict(label='Cron on 3 servers',lanes=['Server 1','Server 2','Server 3','job_runs'],verdict='The unique constraint picked one winner. No leader election was needed.',steps=S(
   ('warn','At 09:00, @Scheduled fires on all three servers.','ta:09:00','tb:09:00','io:09:00','idle:empty'),
   ('','Each one tries to insert (report, 2027-03-01).','ta:INSERT','tb:INSERT','io:INSERT','sw:unique'),
   ('good','One insert succeeds. The others change 0 rows and stop.','ta:1 row','idle:0 rows','idle:0 rows','ta:claimed'),
   ('good','Server 1 sends the report.','ta:send','idle:done','idle:done','ta:done')))},
 compare=[
  ('Ticket 3: The report was sent three times','TRAP: runs on every server','''@Scheduled(cron = "0 0 9 * * *")
fun dailyReport() {
    mail.send(buildReport())
}''','PATTERN: claim the run','''@Scheduled(cron = "0 0 9 * * *", zone = "UTC")
fun dailyReport() {
    val claimed = jdbc.update("""
        INSERT INTO job_runs(job, run_date)
        VALUES ('daily-report', ?)
        ON CONFLICT DO NOTHING""", LocalDate.now(clock))
    if (claimed == 1) mail.send(buildReport())
}
// If the winner crashes, nobody sends it. Add a
// status and a time limit if that matters, or use
// a library such as ShedLock.'''),
  ('Ticket 2: The connection pool is empty','TRAP: HTTP inside the transaction','''@Transactional
fun checkout(id: Long) {
    val order = orders.findById(id).get()
    val r = paymentApi.charge(order) // 3 seconds,
    order.paid(r)                    // holding a
}                                    // connection''','PATTERN: short, HTTP, short','''fun checkout(id: Long) {
    val order = tx.execute { orders.markPaying(id) }
    val r = paymentApi.charge(order, key = order.payKey)
    tx.execute { orders.markPaid(id, r) }
}
// Crashed in between? A job finds old PAYING orders
// and asks the provider, using the same key.'''),
  ('Ticket 6: The status goes backwards','TRAP: last message wins','''fun on(e: OrderEvent) {
    db.update("UPDATE orders SET status = ? WHERE id = ?",
        e.status, e.orderId)
}''','PATTERN: newest version wins','''fun on(e: OrderEvent) {
    db.update("""UPDATE orders SET status = ?, version = ?
                 WHERE id = ? AND version < ?""",
        e.status, e.version, e.orderId, e.version)
} // an old event changes 0 rows''')],
 after_compare='',
 labs=[
  lab('LAB 43.1 · TICKET 4','A Retry Budget','Implement <code>createBudget(ratio)</code> with <code>onRequest()</code> and <code>tryRetry()</code>.','Retries may be at most <code>ratio</code> of all first attempts so far. <code>tryRetry()</code> returns <code>true</code> and counts the retry if it still fits, and otherwise <code>false</code>. With ratio 0.1 and 100 requests, exactly 10 retries are allowed.','lab_43_1_budget.js','createBudget',
   'function createBudget(ratio) {\n  return {\n    onRequest() {},\n    tryRetry() { return true; } // BUG: everyone retries during an outage\n  };\n}',
   ['Count requests and retries separately.','One more retry fits when retries + 1 <= requests * ratio.','Increase retries only when you return true.'],
   'function createBudget(ratio) {\n  let requests = 0;\n  let retries = 0;\n  return {\n    onRequest() { requests++; },\n    tryRetry() {\n      if (retries + 1 > requests * ratio) return false;\n      retries++;\n      return true;\n    }\n  };\n}',
   '// During an outage every request fails. Compare the load on the sick service:\n//   3 attempts each: 300% of normal traffic\n//   10% budget:      110% of normal traffic\n// Real ones count over a sliding window, such as the last 10 seconds.',
   '''async (fn) => runTestCases([
          { name: '100 requests allow 10 retries', run: () => { const b = fn(0.1); for (let i = 0; i < 100; i++) b.onRequest(); let ok = 0; for (let i = 0; i < 50; i++) if (b.tryRetry()) ok++; assertEq(ok, 10); } },
          { name: 'No traffic, no retries', run: () => assertEq(fn(0.5).tryRetry(), false) },
          { name: 'New traffic allows new retries', run: () => { const b = fn(0.5); b.onRequest(); b.onRequest(); assertEq(b.tryRetry(), true); assertEq(b.tryRetry(), false); b.onRequest(); b.onRequest(); assertEq(b.tryRetry(), true); } }
        ])'''),
  lab('LAB 43.2 · TICKET 6','Events Out of Order','Implement <code>apply(state, event)</code> and return the new state.','<code>state</code> maps an order ID to <code>{ status, version }</code>. Apply an event only if its <code>version</code> is higher than the stored one, or if the order is new. Never change the <code>state</code> object you were given.','lab_43_2_order.js','apply',
   'function apply(state, event) {\n  state[event.id] = { status: event.status, version: event.version }; // BUG: old events win\n  return state;\n}',
   ['Look up the current entry: const current = state[event.id].','If current exists and event.version <= current.version, return state as it is.','Otherwise return { ...state, [event.id]: { status, version } }.'],
   'function apply(state, event) {\n  const current = state[event.id];\n  if (current && event.version <= current.version) return state;\n  return { ...state, [event.id]: { status: event.status, version: event.version } };\n}',
   'UPDATE orders SET status = :status, version = :version\nWHERE id = :id AND version < :version;\n-- This works when each event carries the FULL new status.\n-- If events are changes ("add 10"), you may not skip any: wait for the missing one.',
   '''async (fn) => runTestCases([
          { name: 'Any order gives the same result', run: () => { const ev = [{ id: 7, status: 'CREATED', version: 1 }, { id: 7, status: 'PAID', version: 2 }, { id: 7, status: 'SHIPPED', version: 3 }]; for (const o of [[0, 1, 2], [2, 0, 1], [1, 2, 0], [2, 1, 0]]) assertDeepEq(o.reduce((s, i) => fn(s, ev[i]), {}), { 7: { status: 'SHIPPED', version: 3 } }); } },
          { name: 'Orders do not affect each other', run: () => assertDeepEq(fn({ 1: { status: 'PAID', version: 9 } }, { id: 2, status: 'CREATED', version: 1 }), { 1: { status: 'PAID', version: 9 }, 2: { status: 'CREATED', version: 1 } }) },
          { name: 'Does not change the input', run: () => { const s = { 1: { status: 'A', version: 1 } }; fn(s, { id: 1, status: 'B', version: 2 }); assertEq(s[1].status, 'A'); } }
        ])'''),
  lab('LAB 43.3 · DEADLINES','Stop When Nobody Is Waiting','Implement async <code>runSteps(steps, deadlineMs, now)</code>.','Each step is <code>{ name, needsMs, run }</code>. Before each one, compare the time that is left with <code>needsMs</code>. If it does not fit, stop and return <code>{ ok: false, skipped: name }</code>. Call <code>run(remainingMs)</code>, so that the next service gets the smaller limit. Return <code>{ ok: true }</code> at the end. <code>deadlineMs</code> is a point in time, not a duration.','lab_43_3_deadline.js','runSteps',
   'async function runSteps(steps, deadlineMs, now) {\n  for (const step of steps) {\n    await step.run(2000); // BUG: every step gets a full 2 seconds\n  }\n  return { ok: true };\n}',
   ['Work out the time that is left again before every step: deadlineMs - now().','If remaining < step.needsMs, return the skipped result.','Otherwise await step.run(remaining).'],
   'async function runSteps(steps, deadlineMs, now) {\n  for (const step of steps) {\n    const remaining = deadlineMs - now();\n    if (remaining < step.needsMs) return { ok: false, skipped: step.name };\n    await step.run(remaining);\n  }\n  return { ok: true };\n}',
   'withTimeout(2.seconds) {          // one budget for everything inside\n    val user = users.get(id)\n    val offers = offerApi.get(id) // cancelled if the total runs out\n}\n// Across services, send what is left:\nrequest.header("X-Deadline-Ms", remaining.inWholeMilliseconds.toString())',
   '''async (fn) => {
          const mk = (costs) => { let t = 0; const log = []; return { log, now: () => t, steps: costs.map(([name, needsMs, takes]) => ({ name, needsMs, run: async (left) => { log.push(name + ':' + left); t += takes; } })) }; };
          return runTestCases([
            { name: 'Passes on the time that is left', run: async () => { const m = mk([['a', 100, 300], ['b', 100, 500], ['c', 100, 100]]); assertDeepEq(await fn(m.steps, 2000, m.now), { ok: true }); assertDeepEq(m.log, ['a:2000', 'b:1700', 'c:1200']); } },
            { name: 'Skips a step that cannot finish in time', run: async () => { const m = mk([['a', 100, 1800], ['b', 500, 500]]); assertDeepEq(await fn(m.steps, 2000, m.now), { ok: false, skipped: 'b' }); assertDeepEq(m.log, ['a:2000']); } },
            { name: 'Already too late: does nothing', run: async () => { const m = mk([['a', 1, 1]]); assertDeepEq(await fn(m.steps, 0, m.now), { ok: false, skipped: 'a' }); assertDeepEq(m.log, []); } }
          ]);
        }''')],
 quizzes=[
  q('1. The gateway, the service and the database client each make up to 3 attempts. The database is down. How many calls can one click cause?','',['Three calls, since all the attempts are shared','Nine calls, since each layer adds three more calls','Twenty-seven calls, since the layers multiply them','One call, since the first failure stops the rest'],2,['No layer knows about the others.','Attempts multiply. They do not add.','3 × 3 × 3. Retry in one layer only.','Each layer sees only a failure and tries again.']),
  q('2. p99 latency has doubled, and CPU is at 20%. What do you check first?','',['What the threads wait for: a pool or lock','Which method uses the most CPU time','Whether the servers need faster processors soon','How often the garbage collector moves its data'],0,['Low CPU with high latency means waiting. Look at pool metrics and take a thread dump.','CPU is not the bottleneck here.','The current ones are idle.','That would use CPU. It is worth checking, but later.']),
  q('3. <code>@Scheduled</code> sends one email a day. You go from one server to three. What happens?','',['Spring picks one of the servers as the leader','The database rejects the second and third run','Each server sends a third of all of the emails','Each server sends it, so users get three emails'],3,['Spring does not know about your other servers.','Only if you add a unique constraint.','Nothing divides the work.','Claim the run with a unique row, or use ShedLock.']),
  q('4. A partner API hangs. Why does a bulkhead help the rest of your site?','',['It makes the partner answer faster than before','It limits how many threads can wait for that API','It stores the partner\'s answers for later requests','It sends the requests to a second partner instead'],1,['It does not affect the partner.','The other threads stay free for other pages.','That is a cache.','That is a fallback.']),
  q('5. All events of one order must be processed in order. How do you use Kafka?','',['Use one topic and one partition for everything','Use a timestamp, and sort in the consumer\'s memory','Use the order ID as the key for each message','Use a consumer group larger than the partition count'],2,['It works, but one consumer must then handle all of the traffic.','You never know whether an earlier one is still coming.','The same key goes to the same partition, and a partition keeps its order.','Extra consumers have nothing to do.'])])
