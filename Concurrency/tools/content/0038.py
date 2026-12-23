from lesson import *
D='https://datatracker.ietf.org/doc/draft-ietf-httpapi-idempotency-key-header/'
C=dict(
 slug='on-the-job-idempotency', key='cm2027_lesson_38', tags='android springboot systems', badge='ON THE JOB',
 title='Lesson 38 — On the Job: Idempotency End to End', short='Lesson 38 · On the Job: Idempotency',
 eyebrow='On the Job · Lesson 38', h1='On the Job: Make It Safe to Do Twice',
 sub='A ticket says: "Customer charged twice after a bad connection." By the end you can stop duplicates at every step: the phone, the API, the message queue and the webhook.',
 summary='"Customer charged twice." Stop duplicates on the phone, in the API, in Kafka and in webhooks.',
 practice='open <code>practice/</code>, fix <code>src/exercises/kotlin/backend/Payments.kt</code>, then run <code>./gradlew test --tests \'*Payments*\'</code>.',
 ask='<em>"Is a DELETE request idempotent if the second call returns 404?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://docs.stripe.com/api/idempotent_requests','Idempotent requests (Stripe API)')+'. It is short, and it is the design most companies copy.</p><p>Then keep these as references: '+link(D,'The Idempotency-Key HTTP header (IETF draft)')+', '+link('https://www.postgresql.org/docs/current/sql-insert.html','<code>INSERT … ON CONFLICT</code> (PostgreSQL)')+' and '+link('https://docs.stripe.com/webhooks','Webhooks (Stripe)')+'.</p>',
 model='''      <h2>You Cannot Tell "Failed" from "No Answer"</h2>
      <p class="section-lead">The phone sends a payment. The connection drops. Did the server get it? The phone cannot know, so it <strong>must</strong> retry, and the server <strong>must</strong> survive the retry.</p>
      <p>An operation is <strong>idempotent</strong> when doing it twice has the same effect as doing it once.</p>'''
 +table(['Already idempotent','Not idempotent'],[
  ['<code>SET status = \'paid\'</code>','<code>SET balance = balance - 10</code>'],
  ['<code>PUT /users/7</code> with the full object','<code>POST /payments</code>'],
  ['Delete by ID','Send an email']])
 +'''<h3>Where duplicates come from, and what stops them</h3>'''
 +table(['Source','Defence'],[
  ['Double tap','Disable the button. This is only for comfort, never for safety.'],
  ['Retry after a timeout','The same <strong>idempotency key</strong> on every attempt'],
  ['App killed, then WorkManager retries','Save the key in Room <strong>before</strong> the first send'],
  ['Two servers handle the same key at once','A <strong>unique constraint</strong> in the database'],
  ['Kafka delivers a message again','A <code>processed_events</code> table, written in the same transaction as the effect'],
  ['A webhook is sent again','Store the event ID. Answer 200 for ones you have already seen.']])
 +'''<h3>What the server does with a key</h3>'''
 +table(['The key is…','Answer'],[
  ['New','Do the work, save the response, return it'],
  ['Known, same request, finished','Return the <strong>saved</strong> response. Do nothing else.'],
  ['Known, still being worked on','<code>409</code>, so the client tries again shortly'],
  ['Known, but the request is <strong>different</strong>','<code>422</code>. This is a bug in the client.'],
  ['Missing','<code>400</code>, if the endpoint requires one']])
 +'''<p>These status codes come from the '''+link(D,'IETF draft')+'''. It is not a finished standard yet, so follow your API\'s own documentation where it differs.</p>
      <div class="callout warn"><strong>One key per intention, not per attempt.</strong> A new key for each retry gives no protection. The same key for two different orders loses the second one.</div>
      <div class="callout tip"><strong>What about "exactly once"?</strong> Networks deliver at most once or at least once. What people call exactly once is <strong>at least once, plus ignoring duplicates</strong>. Kafka\'s transactions give it within Kafka, not for your email or your payment provider.</div>''',
 sim_h='The Response Got Lost', sim_lead='The customer owes $10. Predict how much they pay.',
 sim={
  'none':dict(label='No key',lanes=['Phone','Server','Charged'],verdict='$20. The retry looked like a new payment.',steps=S(
   ('','The phone sends the payment.','ta:POST $10','tb:charge','ta:$10'),
   ('warn','The server succeeded, but the response is lost.','sw:timeout','tb:200 →✗','ta:$10'),
   ('bad','The phone retries, as it should. The server charges again.','ta:POST $10','bad:charge','bad:$20'))),
  'key':dict(label='Same key',lanes=['Phone','Server','Charged'],verdict='$10. The second request returned the first receipt.',steps=S(
   ('','The phone creates key K, saves it, and sends.','ta:POST K','tb:save K, charge','ta:$10'),
   ('warn','The response is lost.','sw:timeout','tb:200 →✗','ta:$10'),
   ('good','The retry uses K again. The server finds it and returns the saved receipt.','ta:POST K','ta:replay','ta:$10'))),
  'race':dict(label='Check, then insert',lanes=['Server 1','Server 2','Charged'],verdict='$20. A SELECT before the INSERT is check-then-act. Let the unique constraint decide.',steps=S(
   ('','Both servers get key K at the same moment.','ta:SELECT K','tb:SELECT K','idle:$0'),
   ('warn','Both see that it does not exist.','sw:not found','sw:not found','idle:$0'),
   ('bad','Both charge.','bad:charge','bad:charge','bad:$20')))},
 compare=[
  ('Step 1: The phone','TRAP: a new key for each attempt','''suspend fun pay(order: Order) = retry(3) {
    api.pay(order, key = UUID.randomUUID())
}''','PATTERN: create once, save, then send','''suspend fun pay(order: Order) {
    // One row per order. IGNORE keeps the first key.
    dao.insertIgnore(PendingPayment(order.id, newKey()))
    val pending = dao.byOrder(order.id)
    retry(3) { api.pay(order, key = pending.key) }
    dao.markDone(order.id)
}'''),
  ('Step 2: The API','TRAP: look first, insert later','''if (repo.findByKey(key) != null) return saved
val receipt = provider.charge(amount)
repo.save(key, receipt)''','PATTERN: claim the key first','''INSERT INTO idempotency (key, body_hash, state)
VALUES (:key, :hash, 'IN_PROGRESS')
ON CONFLICT (key) DO NOTHING;
-- 1 row:  it is yours. Do the work, then save
--         the response and set state = 'DONE'.
-- 0 rows: someone else has it. Read the row and
--         replay it, or answer 409 or 422.'''),
  ('Step 3: The message consumer','TRAP: two separate commits','''handle(event)             // commits
processed.save(event.id)  // crash before this?
                          // handled again''','PATTERN: one transaction','''@Transactional
fun on(event: PaymentMade) {
    if (processed.insertIgnore(event.id) == 0) return
    accounts.credit(event.accountId, event.amount)
} // both commit, or neither does''')],
 after_compare='''<div class="callout warn"><strong>The part you do not control:</strong> your transaction cannot roll back an email or a card charge. Send <em>your</em> key to the payment provider as <em>their</em> idempotency key. If you crash after they charged, your retry gets the same charge back.</div>
      <div class="card"><h3 style="margin-top:0;">Checklist for a pull request</h3><ul class="cite-list">
        <li>What happens if this request arrives twice? At the same moment? A day later?</li>
        <li>Who creates the key, and is it saved before the first attempt?</li>
        <li>Is there a unique constraint, or only an <code>if</code>?</li>
        <li>What happens to a key that was claimed by a server that then crashed? It needs a time limit.</li>
        <li>How long are keys kept? Longer than the longest retry.</li>
      </ul></div>''',
 labs=[
  lab('LAB 38.1 · THE API','Answer a Key Correctly','Implement <code>createApi(charge)</code>, which returns async <code>handle({ key, amount })</code>.','Return <code>{ status, receipt }</code>. No key: 400. New: charge, save, 201. Finished with the same amount: 201 and the <strong>saved</strong> receipt. In progress with the same amount: 409. Different amount: 422. If <code>charge</code> throws, forget the key and rethrow.','lab_38_1_api.js','createApi',
   'function createApi(charge) {\n  const saved = new Map();\n  return async ({ key, amount }) => {\n    if (saved.has(key)) return { status: 201, receipt: saved.get(key).receipt };\n    const receipt = await charge(amount); // BUG: a second request gets here too\n    saved.set(key, { amount, receipt });\n    return { status: 201, receipt };\n  };\n}',
   ['Claim the key before the await: saved.set(key, { amount, receipt: null }).','For a known key, check in this order: different amount (422), no receipt yet (409), replay (201).','Wrap charge in try/catch. In catch, call saved.delete(key) and throw the error again.'],
   'function createApi(charge) {\n  const saved = new Map();\n  return async ({ key, amount }) => {\n    if (!key) return { status: 400 };\n    const row = saved.get(key);\n    if (row) {\n      if (row.amount !== amount) return { status: 422 };\n      if (!row.receipt) return { status: 409 };\n      return { status: 201, receipt: row.receipt };\n    }\n    const mine = { amount, receipt: null };\n    saved.set(key, mine);\n    try {\n      mine.receipt = await charge(amount);\n      return { status: 201, receipt: mine.receipt };\n    } catch (err) {\n      saved.delete(key);\n      throw err;\n    }\n  };\n}',
   '// Only forget the key when you KNOW nothing was charged.\n// After a timeout from the provider, keep it and ask the provider\n// again with the same key.',
   '''async (fn) => {
          const setup = () => { let n = 0; let gate; const wait = new Promise((r) => { gate = r; }); return { api: null, count: () => n, open: () => gate(), charge: async (a) => { const id = ++n; await wait; return `r${id}:${a}`; } }; };
          return runTestCases([
            { name: 'A replay returns the same receipt', run: async () => { const s = setup(); s.open(); const h = fn(s.charge); const a = await h({ key: 'k', amount: 10 }); assertDeepEq(a, { status: 201, receipt: 'r1:10' }); assertDeepEq(await h({ key: 'k', amount: 10 }), a); assertEq(s.count(), 1); } },
            { name: 'A second request at the same moment gets 409', run: async () => { const s = setup(); const h = fn(s.charge); const first = h({ key: 'k', amount: 10 }); const second = h({ key: 'k', amount: 10 }); s.open(); assertEq((await second).status, 409); assertEq((await first).status, 201); assertEq(s.count(), 1, 'Charged twice'); } },
            { name: 'Reused for another amount: 422. Missing: 400', run: async () => { const s = setup(); s.open(); const h = fn(s.charge); await h({ key: 'k', amount: 10 }); assertEq((await h({ key: 'k', amount: 99 })).status, 422); assertEq((await h({ amount: 10 })).status, 400); assertEq(s.count(), 1); } },
            { name: 'A failed charge can be tried again', run: async () => { let n = 0; const h = fn(async () => { if (++n === 1) throw new Error('declined'); return 'ok'; }); let msg = ''; try { await h({ key: 'k', amount: 1 }); } catch (err) { msg = err.message; } assertEq(msg, 'declined'); assertDeepEq(await h({ key: 'k', amount: 1 }), { status: 201, receipt: 'ok' }); } }
          ]);
        }'''),
  lab('LAB 38.2 · THE PHONE','Survive Being Killed','Implement <code>pay(orderId, db, api, newKey)</code>.','<code>db</code> has <code>get(id)</code> and <code>put(id, row)</code>, and it survives a crash. Save <code>{ key, done: false }</code> <strong>before</strong> calling <code>await api(orderId, key)</code>. A second <code>pay</code> for the same order must reuse the saved key. If the row is done, do not call the API at all. After success, save <code>done: true</code>.','lab_38_2_phone.js','pay',
   'async function pay(orderId, db, api, newKey) {\n  const key = newKey(); // BUG: a new key after every crash\n  await api(orderId, key);\n  db.put(orderId, { key, done: true });\n}',
   ['Read the row first: let row = db.get(orderId).','If there is no row, create one and put it before you call the API.','if (row.done) return; then await api(orderId, row.key); then put { key: row.key, done: true }.'],
   'async function pay(orderId, db, api, newKey) {\n  let row = db.get(orderId);\n  if (!row) {\n    row = { key: newKey(), done: false };\n    db.put(orderId, row);\n  }\n  if (row.done) return;\n  await api(orderId, row.key);\n  db.put(orderId, { key: row.key, done: true });\n}',
   'class PayWorker(...) : CoroutineWorker(...) {\n    override suspend fun doWork(): Result {\n        val p = dao.byOrder(orderId) ?: return Result.failure()\n        if (p.done) return Result.success()\n        return try {\n            api.pay(p.orderId, key = p.key)\n            dao.markDone(p.orderId)\n            Result.success()\n        } catch (e: IOException) { Result.retry() }\n    }\n}',
   '''async (fn) => {
          const mk = () => { const m = new Map(); return { get: (k) => m.get(k), put: (k, v) => m.set(k, { ...v }) }; };
          const keys = () => { let n = 0; return () => 'key-' + (++n); };
          return runTestCases([
            { name: 'The key is saved before sending', run: async () => { const db = mk(); let seen; await fn('o1', db, async () => { seen = db.get('o1'); }, keys()); assertDeepEq(seen, { key: 'key-1', done: false }); assertDeepEq(db.get('o1'), { key: 'key-1', done: true }); } },
            { name: 'After a crash, the same key is used', run: async () => { const db = mk(); const nk = keys(); const used = []; try { await fn('o1', db, async (_, k) => { used.push(k); throw new Error('killed'); }, nk); } catch (err) { /* process died */ } await fn('o1', db, async (_, k) => { used.push(k); }, nk); assertDeepEq(used, ['key-1', 'key-1']); } },
            { name: 'A finished order is not sent again', run: async () => { const db = mk(); let n = 0; const nk = keys(); await fn('o1', db, async () => { n++; }, nk); await fn('o1', db, async () => { n++; }, nk); assertEq(n, 1); } },
            { name: 'Two orders have two keys', run: async () => { const db = mk(); const used = []; const nk = keys(); for (const o of ['a', 'b']) await fn(o, db, async (_, k) => { used.push(k); }, nk); assertDeepEq(used, ['key-1', 'key-2']); } }
          ]);
        }'''),
  lab('LAB 38.3 · THE CONSUMER','Handle a Message Once','Implement <code>consume(db, event)</code>.','<code>db.transaction(fn)</code> passes <code>tx</code> and undoes everything if <code>fn</code> throws. <code>tx.insertProcessed(id)</code> returns <code>false</code> if that ID is already there. <code>tx.credit(account, amount)</code> adds money. Credit each event once, even if the first try fails halfway.','lab_38_3_consumer.js','consume',
   'function consume(db, event) {\n  // BUG: marked as done in its own transaction\n  const isNew = db.transaction((tx) => tx.insertProcessed(event.id));\n  if (isNew) db.transaction((tx) => tx.credit(event.account, event.amount));\n}',
   ['If the credit fails now, the event is already marked as done and is lost.','Both writes belong in a single db.transaction call.','Inside it: if (!tx.insertProcessed(event.id)) return; then credit.'],
   'function consume(db, event) {\n  db.transaction((tx) => {\n    if (!tx.insertProcessed(event.id)) return;\n    tx.credit(event.account, event.amount);\n  });\n}',
   '@KafkaListener(topics = ["payments"])\n@Transactional\nfun on(event: PaymentMade) {\n    val isNew = jdbc.update(\n        "INSERT INTO processed_events(id) VALUES (?) ON CONFLICT DO NOTHING", event.id) == 1\n    if (isNew) accounts.credit(event.accountId, event.amount)\n}',
   '''async (fn) => {
          const mk = () => { let s = { done: [], money: {} }; let fail = 0; return { failNextCredit() { fail = 1; }, state: () => s, transaction(f) { const w = JSON.parse(JSON.stringify(s)); const r = f({ insertProcessed: (id) => w.done.includes(id) ? false : (w.done.push(id), true), credit: (a, n) => { if (fail) { fail = 0; throw new Error('db down'); } w.money[a] = (w.money[a] || 0) + n; } }); s = w; return r; } }; };
          return runTestCases([
            { name: 'Delivered twice, credited once', run: () => { const db = mk(); const ev = { id: 'e1', account: 'ada', amount: 10 }; fn(db, ev); fn(db, ev); assertEq(db.state().money.ada, 10); } },
            { name: 'Different events both count', run: () => { const db = mk(); fn(db, { id: 'e1', account: 'ada', amount: 10 }); fn(db, { id: 'e2', account: 'ada', amount: 10 }); assertEq(db.state().money.ada, 20); } },
            { name: 'A failure halfway is repaired by redelivery', run: () => { const db = mk(); const ev = { id: 'e1', account: 'ada', amount: 10 }; db.failNextCredit(); try { fn(db, ev); } catch (err) { /* Kafka will deliver it again */ } fn(db, ev); assertEq(db.state().money.ada, 10, 'The money was lost'); } }
          ]);
        }''')],
 quizzes=[
  q('1. Your request timed out. What do you know about the payment?','',['It failed, so a new payment is safe to make','It succeeded, as the server got the request','Nothing, so retry it with the same key','Nothing, so retry it with a fresh key'],2,['The server may have charged and lost only the response.','The request itself may have been lost.','With the same key, a retry is safe in both cases.','If the first one succeeded, a fresh key charges again.']),
  q('2. Which statement is idempotent?','',['UPDATE posts SET likes = likes + 1 WHERE id = 7','UPDATE orders SET status = \'PAID\' WHERE id = 7','INSERT INTO audit (order_id) VALUES (7)','UPDATE stock SET left = left - 1 WHERE id = 7'],1,['Each run adds one more like.','Running it again leaves the same state.','Each run adds another row, unless order_id is unique.','Each run removes one more item.']),
  q('3. Two servers receive the same new key at the same moment. What makes sure that only one does the work?','',['A SELECT for the key before the INSERT','A volatile set of keys on each server','A short random delay in front of the check','A unique constraint on the key column'],3,['Both can find nothing and carry on.','Each server has its own memory.','It makes the race rarer, not impossible.','The database accepts one insert and refuses the other.']),
  q('4. A client sends a known key with a different amount. What should the API do?','',['Reject it with an error, as the client has a bug','Charge the new amount and replace the old receipt','Return the first receipt, as the key is the same','Create a second payment under a fresh server key'],0,['One key means one intention. Failing loudly lets the client team find the bug.','This allows a retry to change history.','The client would believe the new amount was paid.','Then the key protects nothing.']),
  q('5. A consumer saves the event ID, commits, and then credits the account in a second transaction. It crashes in between. What happens?','',['The event is delivered again and credited then','The event is skipped later and the money is lost','The event is credited twice when Kafka redelivers','The event is rolled back with the first commit'],1,['It is delivered again, but it is already marked as done.','The mark and the effect must be in the same transaction.','That is what happens with the opposite order.','A committed transaction cannot be rolled back.'])])
