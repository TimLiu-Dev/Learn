from lesson import *
C=dict(
 slug='sql-isolation-row-locks-deadlocks', key='cm2027_lesson_41', tags='springboot systems', badge='DATABASE',
 title='Lesson 41 — SQL Isolation Levels and Row Locks', short='Lesson 41 · SQL Isolation',
 eyebrow='Mid-Level Backend · Lesson 41', h1='SQL Isolation Levels and Row Locks',
 sub='<code>@Transactional</code> does not stop two requests from selling the same seat. By the end you know exactly what a transaction protects you from, what it does not, and the one-line fix for overselling.',
 summary='What a transaction does <em>not</em> protect. Lost updates, write skew, and selling the last seat once.',
 practice='open <code>practice/</code>, fix <code>src/exercises/kotlin/backend/TicketShop.kt</code>, then run <code>./gradlew test --tests \'*TicketShop*\'</code>. The tests start a real PostgreSQL. Read <code>IsolationDemoTest.kt</code> beside this lesson: it produces every anomaly on this page.',
 ask='<em>"Which isolation level does my query really need?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://www.postgresql.org/docs/current/transaction-iso.html','Transaction Isolation (PostgreSQL docs)')+'.</p><p>Then keep these as references: '+link('https://www.postgresql.org/docs/current/explicit-locking.html','Explicit Locking')+', '+link('https://www.postgresql.org/docs/current/sql-select.html#SQL-FOR-UPDATE-SHARE','<code>FOR UPDATE</code> and <code>SKIP LOCKED</code>')+' and '+link('https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-isolation-levels.html','Isolation levels in MySQL')+' (its default is different).</p>',
 model='''      <h2>A Transaction Is Not a Lock</h2>
      <p class="section-lead">A transaction promises all or nothing. How much it sees of <em>other</em> transactions is a separate setting, called the <strong>isolation level</strong>. Most teams never change the default.</p>'''
 +table(['Level in PostgreSQL','What you see','What can still go wrong'],[
  ['<code>READ COMMITTED</code> (default)','Each statement sees the newest committed data','Two reads can differ. Read, compute, write <strong>loses updates</strong>.'],
  ['<code>REPEATABLE READ</code>','One snapshot for the whole transaction','<strong>Write skew</strong>. A conflicting update fails with <code>40001</code>.'],
  ['<code>SERIALIZABLE</code>','As if transactions ran one at a time','Nothing, but any of them may fail with <code>40001</code>. You must retry.']])
 +'''<div class="callout warn"><strong>Names differ between databases.</strong> MySQL starts at <code>REPEATABLE READ</code>, and its version does not stop this lost update for a plain <code>SELECT</code> followed by an <code>UPDATE</code>. Check your own database.</div>
      <h3>Four ways to change a row safely</h3>'''
 +table(['Tool','SQL','Choose it when'],[
  ['One atomic statement','<code>UPDATE … SET seats = seats - 1 WHERE id = ? AND seats &gt; 0</code>','The rule fits in one statement. <strong>Try this first.</strong>'],
  ['Pessimistic lock','<code>SELECT … FOR UPDATE</code>','You must compute in code, and conflicts are common'],
  ['Optimistic lock','<code>… WHERE id = ? AND version = ?</code>','Conflicts are rare, or a person is editing for minutes'],
  ['<code>SERIALIZABLE</code> + retry','','The rule covers several rows']])
 +'''<p>In JPA these are <code>@Modifying @Query</code>, <code>@Lock(PESSIMISTIC_WRITE)</code> and <code>@Version</code>. Lesson 24 uses them.</p>
      <h3>Write skew: each is right, together they are wrong</h3>
      <p>Rule: at least one doctor must be on call. Ada checks, sees two, and signs off. Bob does the same at the same moment. They changed <em>different</em> rows, so nothing conflicts, and nobody is on call. Only <code>SERIALIZABLE</code> or a lock on something they share prevents it.</p>
      <div class="callout tip"><strong>A table as a job queue:</strong> <code>FOR UPDATE SKIP LOCKED</code> hands each worker different rows, without waiting. Many products run on this for years before they need Kafka.</div>''',
 sim_h='One Seat Left, Two Buyers', sim_lead='Both requests use @Transactional. Predict how many tickets are sold.',
 sim={
  'rmw':dict(label='SELECT, then UPDATE',lanes=['Request A','Request B','seats'],verdict='Two tickets for one seat. Both transactions committed without any error.',steps=S(
   ('','A reads one seat.','ta:SELECT → 1','idle:','idle:1'),
   ('warn','B reads one seat too. Reads do not block each other.','idle:','tb:SELECT → 1','idle:1'),
   ('','A writes 0 and commits.','ta:SET 0','idle:','ta:0'),
   ('bad','B also writes 0 and commits.','idle:','bad:SET 0','bad:0, sold 2'))),
  'atomic':dict(label='UPDATE … AND seats > 0',lanes=['Request A','Request B','seats'],verdict='One sold. The second UPDATE waited, checked again, and changed 0 rows.',steps=S(
   ('','A updates the row and holds its lock.','ta:UPDATE','idle:','sw:locked by A'),
   ('','B wants the same row and waits.','ta:INSERT order','idle:waits','sw:locked by A'),
   ('good','A commits. B checks seats > 0 again on the new row.','ta:COMMIT','tb:0 > 0? no','ta:0'),
   ('good','B changed 0 rows, so it tells the user "sold out".','idle:done','tb:sold out','idle:0'))),
  'skew':dict(label='Write skew',lanes=['Ada','Bob','On call'],verdict='Nobody is on call. REPEATABLE READ allowed it. SERIALIZABLE fails one of them with 40001.',steps=S(
   ('','Ada counts the doctors on call: 2.','ta:count = 2','idle:','idle:Ada, Bob'),
   ('','Bob counts too, in his own snapshot: 2.','idle:','tb:count = 2','idle:Ada, Bob'),
   ('warn','Each updates their own row. The rows differ, so nothing waits.','ta:Ada off','tb:Bob off','sw:…'),
   ('bad','Both commit.','ta:COMMIT','bad:COMMIT','bad:nobody')))},
 compare=[
  ('Ticket: "We sold 103 tickets for 100 seats"','TRAP: the check is in Kotlin','''@Transactional
fun buy(eventId: Long, user: String): Boolean {
    val e = events.findById(eventId).get()
    if (e.seats == 0) return false
    e.seats -= 1 // writes an absolute number
    orders.save(Order(eventId, user))
    return true
}''','PATTERN: the check is in the UPDATE','''@Modifying
@Query("""update Event e set e.seats = e.seats - 1
          where e.id = :id and e.seats > 0""")
fun takeSeat(id: Long): Int

@Transactional
fun buy(eventId: Long, user: String): Boolean {
    if (events.takeSeat(eventId) == 0) return false
    orders.save(Order(eventId, user))
    return true
}'''),
  ('Ticket: "Two workers sent the same email"','TRAP: select, then mark','''SELECT id FROM jobs
WHERE worker IS NULL LIMIT 5;
-- another worker reads the same five here
UPDATE jobs SET worker = 'w1' WHERE id IN (…);''','PATTERN: claim in one statement','''UPDATE jobs SET worker = 'w1'
WHERE id IN (
    SELECT id FROM jobs
    WHERE worker IS NULL
    ORDER BY id LIMIT 5
    FOR UPDATE SKIP LOCKED
)
RETURNING id;'''),
  ('Ticket: "Random 500 errors since we turned on SERIALIZABLE"','TRAP: no retry','''@Transactional(isolation = SERIALIZABLE)
fun signOff(doctor: Long) { … }
// 40001 is an expected answer at this level''','PATTERN: retry the whole transaction','''fun signOff(doctor: Long) = retryOn("40001", "40P01") {
    tx.execute { signOffOnce(doctor) }
}
// The retry is OUTSIDE the transaction, so each
// attempt reads fresh data.''')],
 after_compare='<div class="callout warn"><strong>Keep transactions short.</strong> A row lock is held until commit. An HTTP call inside a transaction holds its row locks and its pooled connection for as long as the other server takes.</div>',
 labs=[
  lab('LAB 41.1 · ATOMIC UPDATE','Sell the Last Seat Once','Implement async <code>buy(db, eventId)</code>.','<code>await db.seats(id)</code> reads a number that may be old by the time you use it. <code>await db.decrementIfPositive(id)</code> runs <code>UPDATE … AND seats &gt; 0</code> and returns the number of changed rows. <code>await db.addOrder(id)</code> records a sale. Return <code>true</code> if a ticket was sold.','lab_41_1_buy.js','buy',
   'async function buy(db, eventId) {\n  const left = await db.seats(eventId);\n  if (left === 0) return false;\n  await db.setSeats(eventId, left - 1); // BUG: someone else read the same number\n  await db.addOrder(eventId);\n  return true;\n}',
   ['You do not need to read the seats at all.','The number of changed rows tells you whether you got a seat.','const rows = await db.decrementIfPositive(eventId); if (rows === 0) return false;'],
   'async function buy(db, eventId) {\n  const rows = await db.decrementIfPositive(eventId);\n  if (rows === 0) return false;\n  await db.addOrder(eventId);\n  return true;\n}',
   'fun buy(event: Int, user: String): Boolean = db.tx { c ->\n    val sold = c.update(\n        "UPDATE events SET seats = seats - 1 WHERE id = ? AND seats > 0", event) == 1\n    if (sold) c.update("INSERT INTO orders(event_id, buyer) VALUES (?, ?)", event, user)\n    sold\n}',
   '''async (fn) => {
          const tick = () => new Promise((r) => setTimeout(r, 1));
          const mk = (n) => { const s = { seats: n, orders: 0 }; return { s, async seats() { const v = s.seats; await tick(); return v; }, async setSeats(_, v) { await tick(); s.seats = v; }, async decrementIfPositive() { await tick(); if (s.seats > 0) { s.seats--; return 1; } return 0; }, async addOrder() { await tick(); s.orders++; } }; };
          return runTestCases([
            { name: 'Two buyers, one seat', run: async () => { const db = mk(1); const r = await Promise.all([fn(db, 1), fn(db, 1)]); assertDeepEq(r.sort(), [false, true]); assertDeepEq(db.s, { seats: 0, orders: 1 }); } },
            { name: '50 buyers, 20 seats', run: async () => { const db = mk(20); const r = await Promise.all(Array.from({ length: 50 }, () => fn(db, 1))); assertEq(r.filter(Boolean).length, 20); assertDeepEq(db.s, { seats: 0, orders: 20 }); } }
          ]);
        }'''),
  lab('LAB 41.2 · OPTIMISTIC LOCK','Update Only What You Read','Implement async <code>edit(db, id, change, maxTries)</code>.','<code>await db.read(id)</code> returns <code>{ value, version }</code>. <code>await db.write(id, value, version)</code> returns 1 if the version still matches, and otherwise 0. On 0, read again and apply <code>change</code> to the <strong>new</strong> value. After <code>maxTries</code> failures, throw <code>new Error("conflict")</code>.','lab_41_2_version.js','edit',
   'async function edit(db, id, change, maxTries) {\n  const row = await db.read(id);\n  await db.write(id, change(row.value), row.version); // BUG: ignores the answer\n}',
   ['Put the read inside the loop. Trying again with old data can never succeed.','for (let i = 0; i < maxTries; i++) { read, change, write; if (rows === 1) return; }','After the loop: throw new Error("conflict").'],
   'async function edit(db, id, change, maxTries) {\n  for (let i = 0; i < maxTries; i++) {\n    const row = await db.read(id);\n    if (await db.write(id, change(row.value), row.version) === 1) return;\n  }\n  throw new Error("conflict");\n}',
   '@Entity\nclass Document(@Id val id: Long, var text: String, @Version var version: Long = 0)\n// Hibernate adds "AND version = ?" and throws an optimistic lock exception on 0 rows.\n// If a PERSON made the edit, do not retry: show both versions and let them choose.',
   '''async (fn) => {
          const mk = (v) => { const s = { value: v, version: 1, reads: 0 }; return { s, async read() { s.reads++; return { value: s.value, version: s.version }; }, async write(_, value, version) { if (version !== s.version) return 0; s.value = value; s.version++; return 1; } }; };
          return runTestCases([
            { name: 'Simple edit', run: async () => { const db = mk(1); await fn(db, 1, (v) => v + 1, 3); assertEq(db.s.value, 2); } },
            { name: 'Three editors at once lose nothing', run: async () => { const db = mk(0); await Promise.all([1, 10, 100].map((n) => fn(db, 1, (v) => v + n, 5))); assertEq(db.s.value, 111); } },
            { name: 'Gives up with "conflict"', run: async () => { let n = 0; const db = { read: async () => { n++; return { value: 0, version: 1 }; }, write: async () => 0 }; let msg = ''; try { await fn(db, 1, (v) => v, 3); } catch (err) { msg = err.message; } assertEq(msg, 'conflict'); assertEq(n, 3); } }
          ]);
        }'''),
  lab('LAB 41.3 · SNAPSHOTS','Build REPEATABLE READ','Implement <code>createDb(initial)</code>, which returns <code>{ begin() }</code>. <code>begin()</code> returns a transaction with <code>read(key)</code>, <code>write(key, value)</code> and <code>commit()</code>.','A transaction reads from the state at the moment of <code>begin()</code>, plus its own writes. Others see its writes only after <code>commit()</code>. If a key you wrote was committed by someone else since your <code>begin()</code>, then <code>commit()</code> throws <code>new Error("40001")</code> and saves nothing.','lab_41_3_snapshot.js','createDb',
   'function createDb(initial) {\n  const data = { ...initial };\n  return {\n    begin() {\n      // BUG: everybody works directly on the shared data\n      return {\n        read: (k) => data[k],\n        write: (k, v) => { data[k] = v; },\n        commit() {}\n      };\n    }\n  };\n}',
   ['In begin(), copy the data: const snapshot = { ...data }. Keep your writes in a separate object.','read returns your own write if there is one, and otherwise the snapshot value.','Keep a version number per key, and copy those in begin() too. In commit, compare the versions of the keys you wrote before you save anything.'],
   'function createDb(initial) {\n  const data = { ...initial };\n  const version = {};\n  return {\n    begin() {\n      const snapshot = { ...data };\n      const seen = { ...version };\n      const writes = {};\n      return {\n        read: (k) => (k in writes ? writes[k] : snapshot[k]),\n        write: (k, v) => { writes[k] = v; },\n        commit() {\n          const keys = Object.keys(writes);\n          if (keys.some((k) => version[k] !== seen[k])) throw new Error("40001");\n          for (const k of keys) {\n            data[k] = writes[k];\n            version[k] = (version[k] || 0) + 1;\n          }\n        }\n      };\n    }\n  };\n}',
   'BEGIN ISOLATION LEVEL REPEATABLE READ;\nSELECT balance FROM accounts WHERE id = 1;   -- 100, for the whole transaction\nUPDATE accounts SET balance = 50 WHERE id = 1;\n-- ERROR: could not serialize access due to concurrent update (SQLSTATE 40001)\n-- PostgreSQL reports it at the UPDATE. This lab reports it at commit.',
   '''async (fn) => runTestCases([
          { name: 'Reads do not change during a transaction', run: () => { const db = fn({ x: 1 }); const a = db.begin(); const b = db.begin(); b.write('x', 2); b.commit(); assertEq(a.read('x'), 1); assertEq(db.begin().read('x'), 2); } },
          { name: 'You see your own writes, others do not', run: () => { const db = fn({ x: 1 }); const a = db.begin(); a.write('x', 5); assertEq(a.read('x'), 5); assertEq(db.begin().read('x'), 1); } },
          { name: 'The lost update is refused', run: () => { const db = fn({ x: 100, y: 0 }); const a = db.begin(); const b = db.begin(); a.write('x', a.read('x') - 50); a.write('y', 1); b.write('x', b.read('x') - 30); b.commit(); let msg = ''; try { a.commit(); } catch (err) { msg = err.message; } assertEq(msg, '40001'); const c = db.begin(); assertDeepEq([c.read('x'), c.read('y')], [70, 0]); } },
          { name: 'Write skew gets through', run: () => { const db = fn({ ada: true, bob: true }); const a = db.begin(); const b = db.begin(); if (a.read('bob')) a.write('ada', false); if (b.read('ada')) b.write('bob', false); a.commit(); b.commit(); const c = db.begin(); assertDeepEq([c.read('ada'), c.read('bob')], [false, false]); } }
        ])''')],
 quizzes=[
  q('1. Two <code>@Transactional</code> requests read <code>seats = 1</code> and both write 0. PostgreSQL uses its default level. What happens?','',['The second one fails with a serialization error','The second one waits, then commits its own zero','Both of them are rolled back by the database','The first one blocks the read of the second one'],1,['REPEATABLE READ would do that. The default does not.','Its UPDATE waits for the row lock and then overwrites. Two orders exist for one seat.','Nothing tells the database that there is a problem.','In PostgreSQL, plain reads never wait for writes.']),
  q('2. What is the simplest safe way to take one item from stock?','',['UPDATE stock SET n = n - 1 WHERE id = 7 AND n > 0','SELECT n FROM stock WHERE id = 7, then UPDATE it','UPDATE stock SET n = :newCount WHERE id = 7','INSERT INTO stock (id, n) VALUES (7, -1)'],0,['The check and the change happen under one row lock. Zero changed rows means sold out.','Another request can change n between the two.','An absolute value overwrites what others did.','That adds a row and does not check anything.']),
  q('3. What does <code>SKIP LOCKED</code> do?','',['It reads the rows without taking any locks','It releases the locks that other workers hold','It ignores rows that someone else has locked','It waits for a short time and then gives up'],2,['It is used with FOR UPDATE, which does lock.','Nobody can release somebody else\'s lock.','Each worker moves on to free rows, which is ideal for a job queue.','That is closer to lock_timeout.']),
  q('4. At <code>REPEATABLE READ</code>, two doctors sign off together and nobody is on call. Why was there no error?','',['The two transactions ran one after the other','The level protects reads only, and never writes','The error was hidden by the connection pool','The two transactions changed different rows'],3,['They overlapped. That is the point.','It does refuse two updates to the same row.','Pools do not hide SQL errors.','This is write skew. Use SERIALIZABLE, or lock a row that both must touch.']),
  q('5. Your service gets SQLSTATE <code>40001</code> twice a minute at <code>SERIALIZABLE</code>. What should you do?','',['Retry the whole transaction, as this is expected','Lower the pool size until the errors disappear','Report a bug, as the database has lost some data','Repeat only the failed statement in the same tx'],0,['The database chose correctness over success. Retry with a short random wait.','That hides it by lowering concurrency.','Nothing was lost. The transaction was rolled back.','The transaction is already aborted.'])])
