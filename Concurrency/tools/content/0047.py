from lesson import *
C=dict(
 slug='on-the-job-incidents-design-docs', key='cm2027_lesson_47', tags='systems springboot android', badge='ON THE JOB',
 title='Lesson 47 — On the Job: Incidents and Design Docs', short='Lesson 47 · On the Job: Incidents &amp; Design',
 eyebrow='On the Job · Lesson 47', h1='On the Job: Lead an Incident, Write the Design',
 sub='These two skills separate a senior from a mid-level developer more than any lock does. By the end you can run the first 15 minutes of an outage, follow a request across services, and write a design that others can challenge.',
 summary='The first 15 minutes of an outage, tracing a request across services, postmortems and design docs.',
 practice='take one of your projects and write its one-page design doc with the template below. Then break the project on purpose (kill a worker, or slow down the database) and write the postmortem.',
 ask='<em>"Play the reviewer. Attack my design doc."</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://sre.google/sre-book/postmortem-culture/','Postmortem Culture: Learning from Failure (Google SRE)')+'.</p><p>Then keep these as references: '+link('https://sre.google/sre-book/managing-incidents/','Managing Incidents')+', '+link('https://opentelemetry.io/docs/concepts/signals/traces/','Traces (OpenTelemetry)')+', '+link('https://www.w3.org/TR/trace-context/','W3C Trace Context')+' and '+link('https://www.industrialempathy.com/posts/design-docs-at-google/','Design Docs at Google')+'.</p>',
 model='''      <h2>The First 15 Minutes</h2>
      <p class="section-lead">Your goal is to <strong>stop the damage</strong>, not to find the cause. That comes later, when users are fine.</p>'''
 +table(['Minutes','Do','Say'],[
  ['0–2','Confirm it. Who is affected, and since when?','"Checkout fails for about 30% of users since 10:42. I am leading."'],
  ['2–5','What changed? Deploys, flags, traffic, a partner','"There was a deploy at 10:40. I am rolling it back now."'],
  ['5–10','Reduce the damage: roll back, switch off the feature, shed load, or add servers if the limit is CPU','"Rolled back. The error rate is falling."'],
  ['10–15','<strong>Before you restart, save evidence</strong>: thread dumps, a recording, logs','"Stable. Saving dumps from two servers."']])
 +'''<div class="callout warn"><strong>Adding servers can make it worse.</strong> If the database is the limit, each new server brings ten more connections. Look at where requests are waiting before you scale.</div>
      <h3>Follow one request with a trace</h3>
      <p>A <strong>trace</strong> is one request. It is made of <strong>spans</strong>, one per step, each with a start, an end and a parent. The ID travels between services in the <code>traceparent</code> header. Inside a service it must survive every change of thread:</p>'''
 +table(['Jump','What carries the ID'],[
  ['Executor or <code>@Async</code>','A <code>TaskDecorator</code> (Lesson 22)'],
  ['Coroutine','A context element, such as <code>MDCContext()</code> (Lesson 9)'],
  ['HTTP','The <code>traceparent</code> header, added by OpenTelemetry or Micrometer'],
  ['Kafka or an outbox','A message header. Save it <strong>in the outbox row</strong>, or the trace ends there.']])
 +'''<h3>The postmortem: no names, only systems</h3>
      <ol class="cite-list">
        <li><strong>Impact:</strong> 1,900 failed checkouts in 23 minutes.</li>
        <li><strong>Timeline</strong>, with times, from your notes.</li>
        <li><strong>Why it happened:</strong> ask "why" until you reach something you can change. "A person made a mistake" is never the end: why was the mistake possible?</li>
        <li><strong>What went well, and where you were lucky.</strong></li>
        <li><strong>Actions:</strong> each with an owner and a date. "Be more careful" is not an action. "A test fails when an HTTP call runs inside a transaction" is.</li>
      </ol>''',
 sim_h='10:42, Checkout Is Failing', sim_lead='You are on call. Predict which first action helps.',
 sim={
  'scale':dict(label='Add servers',lanes=['You','Database','Users'],verdict='The database was the limit. More servers meant more connections and more waiting.',steps=S(
   ('','30% of checkouts fail. CPU on the servers is 15%.','ta:alert','sw:100 conn.','sw:30% fail'),
   ('warn','You double the number of servers.','ta:scale ×2','sw:200 conn.','sw:30% fail'),
   ('bad','The database gets slower with every connection.','bad:hm','bad:overload','bad:80% fail'))),
  'hunt':dict(label='Find the cause first',lanes=['You','Database','Users'],verdict='You were right after 40 minutes. Users waited for all of them.',steps=S(
   ('','You open the logs and start to read.','ta:logs','sw:slow','sw:30% fail'),
   ('warn','10 minutes later you suspect the new release.','ta:reading','sw:slow','sw:30% fail'),
   ('bad','After 40 minutes you have proof. Nobody had been told anything.','ta:proof','sw:slow','bad:40 min'))),
  'roll':dict(label='Roll back, then look',lanes=['You','Database','Users'],verdict='6 minutes of damage. The dump you saved explains the cause later, without pressure.',steps=S(
   ('','You ask what changed: a deploy, 2 minutes before the first error.','ta:what changed?','sw:slow','sw:30% fail'),
   ('good','You save a thread dump from one server, then roll back.','ta:dump, rollback','sw:slow','sw:30% fail'),
   ('good','The errors stop.','ta:confirm','ta:normal','ta:OK'),
   ('good','The dump shows 40 threads in paymentApi.charge, inside a transaction.','ta:find cause','idle:','ta:OK')))},
 compare=[
  ('Update','TRAP: vague','''"We are looking into some issues with
the site. Will keep you posted."''','PATTERN: facts, action, next time','''"Checkout fails for about 30% of users since
10:42. Browsing works. We are rolling back the
10:40 release. Next update at 11:05."'''),
  ('Postmortem action','TRAP: a wish','''- Developers should be more careful with
  transactions.
- Improve monitoring.''','PATTERN: a change to the system','''- Fail the build when an HTTP client is called
  inside @Transactional. Owner: Kim. 15 March.
- Alert when hikaricp.connections.pending is
  above 5 for 1 minute. Owner: Sam. 10 March.'''),
  ('Trace across an outbox','TRAP: the trace ends at the table','''outbox.save(OutboxRow(topic, payload))
// the relay publishes it later, on another
// thread, with no link to the request''','PATTERN: save the context with the row','''outbox.save(OutboxRow(
    topic, payload,
    traceparent = currentTraceparent(),
))
// The relay sets it as a Kafka header, so one
// trace shows click, commit, publish, consume.''')],
 after_compare='''<div class="card"><h3 style="margin-top:0;">One-page design doc: copy this</h3>
<pre>TITLE        Sell concert tickets without overselling
PROBLEM      50,000 people for 2,000 seats in the first minute. Last time: 103 oversold.
GOALS        Never oversell. p99 under 500ms at 2,000 requests/s.
NOT GOALS    Seat maps. Payments in other currencies.
DESIGN       One UPDATE ... AND seats > 0 per purchase. Idempotency key from the app.
             A token bucket in front. Payment happens after the seat is reserved for 10 minutes.
WHAT IF      - the app retries?            Same key, same answer.
             - a server dies mid-purchase? The reservation expires.
             - the payment API is slow?    Bulkhead of 20. The reservation is kept.
             - 10x more people come?       429 with Retry-After. The database stays healthy.
ALTERNATIVES Redis counter: faster, but can disagree with the orders table after a crash.
             SERIALIZABLE: correct, but many retries on one hot row.
PROOF        Test: 5,000 parallel buyers, 2,000 seats, exactly 2,000 orders. k6 at 2,000/s.
ROLL OUT     Behind a flag, 1% first. Roll back by turning off the flag.</pre>
      <p style="margin-bottom:0;">The two sections that make it senior are <strong>WHAT IF</strong> and <strong>ALTERNATIVES</strong>. They show that you thought about failure, and that you had a choice.</p></div>''',
 labs=[
  lab('LAB 47.1 · TRACING','Which Step Made It Slow?','Implement <code>selfTimes(spans)</code>.','Each span is <code>{ id, parent, name, start, end }</code>. The <strong>self time</strong> is its duration minus the time during which at least one direct child was running. Children may overlap, so do not count that time twice. Return <code>[{ name, ms }]</code>, largest first.','lab_47_1_trace.js','selfTimes',
   'function selfTimes(spans) {\n  // BUG: the outermost span always looks the slowest\n  return spans.map((s) => ({ name: s.name, ms: s.end - s.start })).sort((a, b) => b.ms - a.ms);\n}',
   ['For each span, take its direct children and sort them by start.','Walk through them with a covered-until marker. Add only the part after the marker.','busy += Math.max(0, c.end - Math.max(c.start, until)); until = Math.max(until, c.end)'],
   'function selfTimes(spans) {\n  return spans.map((s) => {\n    const children = spans.filter((c) => c.parent === s.id).sort((a, b) => a.start - b.start);\n    let until = s.start;\n    let busy = 0;\n    for (const c of children) {\n      busy += Math.max(0, c.end - Math.max(c.start, until));\n      until = Math.max(until, c.end);\n    }\n    return { name: s.name, ms: s.end - s.start - busy };\n  }).sort((a, b) => b.ms - a.ms);\n}',
   '// A gap in a trace (time with no child span) is often the interesting part:\n// waiting for a connection, a lock or a thread. Add a span around it:\nval span = tracer.spanBuilder("wait-for-connection").startSpan()\ntry { pool.connection } finally { span.end() }',
   '''async (fn) => runTestCases([
          { name: 'The time is in the child', run: () => assertDeepEq(fn([{ id: 1, parent: null, name: 'checkout', start: 0, end: 1000 }, { id: 2, parent: 1, name: 'charge', start: 50, end: 950 }]), [{ name: 'charge', ms: 900 }, { name: 'checkout', ms: 100 }]) },
          { name: 'Overlapping children count once', run: () => assertEq(fn([{ id: 1, parent: null, name: 'page', start: 0, end: 100 }, { id: 2, parent: 1, name: 'a', start: 0, end: 60 }, { id: 3, parent: 1, name: 'b', start: 40, end: 90 }]).find((s) => s.name === 'page').ms, 10) },
          { name: 'Only direct children count', run: () => assertDeepEq(fn([{ id: 1, parent: null, name: 'a', start: 0, end: 100 }, { id: 2, parent: 1, name: 'b', start: 0, end: 90 }, { id: 3, parent: 2, name: 'c', start: 0, end: 85 }]), [{ name: 'c', ms: 85 }, { name: 'a', ms: 10 }, { name: 'b', ms: 5 }]) }
        ])'''),
  lab('LAB 47.2 · CONTEXT','Keep the Trace ID on a Pool','Implement <code>createTracing()</code> with <code>withTrace(id, fn)</code>, <code>current()</code> and <code>wrap(task)</code>.','<code>withTrace</code> sets the ID while <code>fn</code> runs, and then restores the previous one, also after an error. <code>wrap(task)</code> remembers the ID from the moment of <strong>wrapping</strong>, and returns a function that runs the task with it. Without a trace, <code>current()</code> is <code>null</code>.','lab_47_2_context.js','createTracing',
   'function createTracing() {\n  let id = null;\n  return {\n    withTrace(newId, fn) { id = newId; return fn(); }, // BUG: never restored\n    current: () => id,\n    wrap(task) { return task; }                        // BUG: forgets the id\n  };\n}',
   ['Save the previous id before you set the new one, and restore it in finally.','In wrap, copy the id into a const now, not when the task runs.','wrap(task) { const captured = id; return () => this.withTrace(captured, task); }'],
   'function createTracing() {\n  let id = null;\n  const withTrace = (newId, fn) => {\n    const previous = id;\n    id = newId;\n    try {\n      return fn();\n    } finally {\n      id = previous;\n    }\n  };\n  return {\n    withTrace,\n    current: () => id,\n    wrap(task) {\n      const captured = id;\n      return () => withTrace(captured, task);\n    }\n  };\n}',
   '// Threads: OpenTelemetry can wrap a whole executor.\nval pool = Context.taskWrapping(Executors.newFixedThreadPool(8))\n\n// Coroutines (opentelemetry-extension-kotlin):\nlaunch(Context.current().asContextElement()) { sync() }',
   '''async (fn) => runTestCases([
          { name: 'Nested traces restore the outer one', run: () => { const t = fn(); assertEq(t.current(), null); t.withTrace('A', () => { t.withTrace('B', () => assertEq(t.current(), 'B')); assertEq(t.current(), 'A'); }); assertEq(t.current(), null); } },
          { name: 'A queued task keeps its own ID', run: () => { const t = fn(); const queue = []; const seen = []; for (const id of ['A', 'B']) t.withTrace(id, () => queue.push(t.wrap(() => seen.push(t.current())))); queue.forEach((task) => task()); assertDeepEq(seen, ['A', 'B']); assertEq(t.current(), null, 'The pool thread still has an old ID'); } },
          { name: 'Restores after an error', run: () => { const t = fn(); try { t.withTrace('A', () => { throw new Error('x'); }); } catch (err) { /* expected */ } assertEq(t.current(), null); } }
        ])'''),
  lab('LAB 47.3 · FIRST ACTION','What Would You Do First?','Implement <code>firstAction(s)</code> for the first five minutes of an incident.','<code>s</code> is <code>{ deployedMinutesAgo, cpu, dbPending, partnerErrors }</code>. Check in this order. A deploy in the last 30 minutes: <code>"roll back"</code>. Partner errors above 0.5: <code>"open the breaker"</code>. More than 10 requests waiting for a database connection: <code>"shed load"</code>. CPU above 0.85: <code>"add servers"</code>. Otherwise: <code>"take dumps"</code>. <code>deployedMinutesAgo</code> is <code>null</code> when there was no deploy.','lab_47_3_action.js','firstAction',
   'function firstAction(s) {\n  return "add servers"; // BUG: the usual reflex\n}',
   ['Write one if per rule, in the given order, each with its own return.','null < 30 is true in JavaScript. Check for null first.','if (s.deployedMinutesAgo !== null && s.deployedMinutesAgo <= 30) return "roll back";'],
   'function firstAction(s) {\n  if (s.deployedMinutesAgo !== null && s.deployedMinutesAgo <= 30) return "roll back";\n  if (s.partnerErrors > 0.5) return "open the breaker";\n  if (s.dbPending > 10) return "shed load";\n  if (s.cpu > 0.85) return "add servers";\n  return "take dumps";\n}',
   '// This belongs in your team\'s runbook, in plain words, next to the alert.\n// At 3 a.m. nobody designs. They follow a list.',
   '''async (fn) => { const calm = { deployedMinutesAgo: null, cpu: 0.2, dbPending: 0, partnerErrors: 0 }; return runTestCases([
          { name: 'A recent deploy comes first', run: () => { assertEq(fn({ ...calm, deployedMinutesAgo: 5, cpu: 0.99, dbPending: 80 }), 'roll back'); assertEq(fn({ ...calm, deployedMinutesAgo: 600, cpu: 0.99 }), 'add servers'); } },
          { name: 'No deploy at all is not a recent deploy', run: () => assertEq(fn({ ...calm, cpu: 0.95 }), 'add servers') },
          { name: 'Do not scale when the database is the limit', run: () => assertEq(fn({ ...calm, cpu: 0.9, dbPending: 60 }), 'shed load') },
          { name: 'A sick partner', run: () => assertEq(fn({ ...calm, partnerErrors: 0.9, dbPending: 60 }), 'open the breaker') },
          { name: 'Nothing obvious: collect evidence', run: () => assertEq(fn(calm), 'take dumps') }
        ]); }''')],
 quizzes=[
  q('1. Errors began 2 minutes after a deploy. You do not know why. What do you do first?','',['Read the diff until you have found the bug','Roll back, and look for the cause afterwards','Restart every server, one after the other','Wait ten minutes to see if it gets better'],1,['Users wait while you read.','It is the cheapest action with the best odds. Save a dump first if it takes seconds.','The same code starts again, and you lose the evidence.','The damage goes on for ten minutes.']),
  q('2. Requests are waiting for database connections. Why can adding servers make it worse?','',['New servers need time to warm up their caches','New servers have to join the load balancer first','New servers cost more than the budget allows for','New servers open more connections to a busy database'],3,['True, but that passes after a minute.','That only delays the effect.','That is not a technical reason.','The bottleneck gets more work, not less. Shed load instead.']),
  q('3. A trace shows a 900ms span with no child spans in the first 700ms. What does it suggest?','',['Time spent waiting, such as for a connection or lock','Time spent sending the trace to the tracing server','Time spent in a service that has a different clock','Time spent on the network between two data centres'],0,['Nothing was recorded there because no code was running. Add a span around the wait.','Exporting happens in the background.','That shifts spans. It does not leave a gap.','An HTTP client span would cover that.']),
  q('4. Which postmortem action is the best one?','',['Everyone will review transactions more carefully','The team will improve the monitoring in general','A build check forbids HTTP calls in transactions','The developer will get a training on databases'],2,['It depends on people never being tired.','It has no owner and no definition of done.','It changes the system, so the mistake cannot come back.','It treats a person as the cause.']),
  q('5. What makes the ALTERNATIVES section of a design doc valuable?','',['It shows the reviewers how long the author worked','It lists all of the technologies the team may use','It allows the team to build two versions at once','It shows what was rejected, and for which reason'],3,['Length is not the point.','It is not a catalogue.','That is rarely a good idea.','Reviewers can challenge the reasons, and nobody has to repeat the discussion a year later.'])])
