from lesson import *
C=dict(
 slug='prove-measure-jcstress-lincheck-jmh-load', key='cm2027_lesson_45', tags='core systems springboot', badge='SENIOR SKILL',
 title='Lesson 45 — Prove It and Measure It', short='Lesson 45 · Prove &amp; Measure',
 eyebrow='Senior Core · Lesson 45', h1='Prove It and Measure It: JCStress, Lincheck, JMH and Load Tests',
 sub='"I ran it a thousand times and it worked" proves little. "It feels faster" proves nothing. By the end you know which tool gives real evidence for correctness and for speed, and how each one can fool you.',
 summary='Real evidence for correctness and speed: JCStress, Lincheck, JMH, load tests, and two laws worth knowing.',
 practice='open <code>practice/</code>. Run <code>./gradlew :proof:jcstress</code>, <code>:proof:jmh1</code> and <code>:proof:jmh8</code>, and compare with the numbers on this page. Then fix <code>src/exercises/kotlin/senior/TreiberStack.kt</code>, and check it with <code>./gradlew test --tests \'*TreiberStack*\'</code>.',
 ask='<em>"Here is my benchmark. What is wrong with it?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://github.com/openjdk/jmh/tree/master/jmh-samples/src/main/java/org/openjdk/jmh/samples','The JMH samples')+'. Each one shows a way in which a benchmark can lie.</p><p>Then keep these as references: '+link('https://github.com/openjdk/jcstress','JCStress')+', '+link('https://kotlinlang.org/docs/lincheck-guide.html','Lincheck guide')+', '+link('https://grafana.com/docs/k6/latest/','k6')+' and '+link('https://sre.google/sre-book/monitoring-distributed-systems/','Monitoring Distributed Systems (Google SRE)')+'.</p>',
 model='''      <h2>Four Questions, Four Tools</h2>'''
 +table(['Question','Tool','How it can fool you'],[
  ['Can the hardware or the compiler reorder this?','<strong>JCStress</strong>','A result that you did not see can still be possible'],
  ['Is my data structure correct in every order?','<strong>Lincheck</strong>','It tries small scenarios. Bugs that need many threads can escape.'],
  ['Which of these two is faster?','<strong>JMH</strong>','It measures a tiny part, which may not matter in your app'],
  ['How much can the whole system take?','<strong>k6</strong> or Gatling','The load generator or your laptop may be the limit']])
 +'''<h3>JCStress: the "impossible" result</h3>
      <p>Thread A runs <code>x = 1; r1 = y</code>. Thread B runs <code>y = 1; r2 = x</code>. If you only shuffle these lines, at least one thread must see a 1. A real run on an Apple Silicon Mac, 925 million tries:</p>
<pre>  RESULT      SAMPLES     FREQ       EXPECT  DESCRIPTION
    0, 0  483,365,189   52.22%  Interesting  Both reads missed the other write
    0, 1  221,607,936   23.94%   Acceptable  Normal interleaving
    1, 0  220,685,105   23.84%   Acceptable  Normal interleaving
    1, 1        9,364   <0.01%   Acceptable  Normal interleaving</pre>
      <p>The "impossible" 0, 0 was the <strong>most common</strong> result. With <code>volatile</code> on both fields it appeared 0 times in 486 million. This is Lesson 02, made visible.</p>
      <h3>Lincheck: shows you the exact schedule</h3>
<pre>| Thread 1 |  Thread 2   |
|          | inc(): 1    |
|          |   n ➜ 0     |   reads 0
|          |   switch    |
| inc(): 1 |             |   the other thread finishes
|          |   n = 1     |   writes over it
|          |   result: 1 |   two increments, both returned 1</pre>
      <h3>JMH: measure with the number of threads you really have</h3>
      <p>Million operations per second on the same Mac, in a short run:</p>'''
 +table(['Counter','1 thread','8 threads'],[
  ['<code>AtomicLong</code>','<strong>652</strong>','154'],
  ['<code>LongAdder</code>','242','<strong>1,796</strong>'],
  ['<code>synchronized</code>','213','5 to 41']])
 +'''<p>With one thread, <code>AtomicLong</code> wins. With eight, <code>LongAdder</code> is about 12 times faster. A benchmark with one thread would have given you the wrong advice. <code>synchronized</code> changed a lot between two runs. A result that jumps like that is a range, not a number: run it longer before you quote it.</p>
      <h3>Two laws that save you from guessing</h3>
      <div class="two-col">
        <div class="card"><h3 style="margin-top:0; color:var(--accent);">Little's law</h3><p style="color:var(--text-muted); margin-bottom:0;"><strong>in progress = arrival rate × time each one takes.</strong><br/>200 requests a second that each hold a connection for 50ms need 200 × 0.05 = 10 connections on average. If queries slow down to 200ms, you need 40.</p></div>
        <div class="card"><h3 style="margin-top:0; color:var(--purple);">Amdahl's law</h3><p style="color:var(--text-muted); margin-bottom:0;"><strong>speedup = 1 ÷ (s + (1 − s) ÷ n)</strong>, where <em>s</em> is the part that cannot run in parallel.<br/>If 10% sits inside a lock, 8 cores give 4.7 times the speed, and no number of cores will ever give more than 10.</p></div>
      </div>''',
 sim_h='The Load Test That Lied', sim_lead='The server freezes for 1 second. Predict what p99 each test reports.',
 sim={
  'closed':dict(label='Waits for each answer',lanes=['Test client','Server','Recorded'],verdict='One slow request out of about 100. Real users would have sent 100 requests during the freeze.',steps=S(
   ('','The client sends one request, waits for the answer, then sends the next.','ta:send','tb:10ms','ta:10ms'),
   ('warn','The server freezes. The client waits, and sends NOTHING else.','idle:waiting','bad:frozen 1s','idle:'),
   ('','One request is recorded as slow.','ta:send','tb:10ms','sw:1 × 1000ms'),
   ('bad','p99 looks fine, because the bad second counts as one sample.','ta:send','tb:10ms','bad:"p99 = 10ms"'))),
  'open':dict(label='Fixed arrival rate',lanes=['Test client','Server','Recorded'],verdict='This is what users felt. Use an arrival rate, not a number of looping users.',steps=S(
   ('','The client sends one request every 10ms, whatever happens.','ta:100/s','tb:10ms','ta:10ms'),
   ('warn','The server freezes, and requests keep arriving.','ta:100/s','bad:frozen 1s','idle:'),
   ('good','100 requests waited between 0 and 1000ms, and all are recorded.','ta:100/s','tb:catching up','sw:100 slow'),
   ('good','p99 now shows close to a second.','ta:100/s','tb:10ms','ta:honest p99')))},
 compare=[
  ('Benchmark','TRAP: a stopwatch around a loop','''val start = System.nanoTime()
repeat(1_000_000) { compute(it) } // result unused:
println(System.nanoTime() - start) // may be removed
// No warm-up: this measures the interpreter.''','PATTERN: JMH','''@State(Scope.Benchmark)
@Warmup(iterations = 5)
@Fork(3)
open class MyBenchmark {
    @Benchmark fun compute(): Int = compute(42)
} // returning the value keeps it alive'''),
  ('Concurrency test','TRAP: run it often and hope','''repeat(1000) {
    val a = thread { counter.inc() }
    val b = thread { counter.inc() }
    a.join(); b.join()
} // the threads hardly ever overlap''','PATTERN: control the schedule','''class CounterTest {
    private val c = Counter()
    @Operation fun inc() = c.inc()
    @Operation fun get() = c.get()

    @Test fun check() =
        Lincheck.runConcurrentTest(this::class)
}'''),
  ('Load test','TRAP: a fixed number of users','''// k6: each user waits for its answer,
// so a slow server gets LESS traffic
export const options = { vus: 50, duration: "1m" }''','PATTERN: a fixed arrival rate','''export const options = { scenarios: { api: {
  executor: "constant-arrival-rate",
  rate: 200, timeUnit: "1s", duration: "5m",
  preAllocatedVUs: 100, maxVUs: 1000,
}}}
// Report throughput, p50, p99 AND errors.
// Run the client on another machine.''')],
 after_compare='''<div class="card"><h3 style="margin-top:0;">A number is only useful with its story</h3><p style="margin-bottom:0;">Write down the hardware, versions, data size, number of threads, duration and commit. Change <strong>one</strong> thing at a time. "p99 fell from 410ms to 95ms at 200 requests/s after moving the HTTP call out of the transaction" is a sentence that gets people hired. "Optimised performance" is not.</p></div>''',
 labs=[
  lab('LAB 45.1 · TWO LAWS','Predict Before You Measure','Implement <code>plan({ perSecond, holdMs, serialPart, cores })</code>.','Return <code>{ inUse, speedup }</code>. <code>inUse</code> is the average number in progress (Little\'s law), rounded <strong>up</strong> to a whole number. <code>speedup</code> follows Amdahl\'s law, rounded to one decimal.','lab_45_1_laws.js','plan',
   'function plan({ perSecond, holdMs, serialPart, cores }) {\n  // BUG: wishful thinking\n  return { inUse: perSecond, speedup: cores };\n}',
   ['Convert milliseconds to seconds before you multiply.','To avoid rounding errors, compute Math.ceil(perSecond * holdMs / 1000).','speedup = 1 / (serialPart + (1 - serialPart) / cores), then Math.round(x * 10) / 10.'],
   'function plan({ perSecond, holdMs, serialPart, cores }) {\n  const speedup = 1 / (serialPart + (1 - serialPart) / cores);\n  return {\n    inUse: Math.ceil(perSecond * holdMs / 1000),\n    speedup: Math.round(speedup * 10) / 10\n  };\n}',
   '// Little\'s law gives an AVERAGE. Traffic comes in bursts, so leave room,\n// then check it with a load test. If "pending connections" stays near 0, it fits.',
   '''async (fn) => runTestCases([
          { name: '200/s at 50ms needs 10', run: () => assertEq(fn({ perSecond: 200, holdMs: 50, serialPart: 0, cores: 1 }).inUse, 10) },
          { name: 'Slower queries need more', run: () => { assertEq(fn({ perSecond: 200, holdMs: 200, serialPart: 0, cores: 1 }).inUse, 40); assertEq(fn({ perSecond: 30, holdMs: 50, serialPart: 0, cores: 1 }).inUse, 2); } },
          { name: '10% in a lock: 8 cores give 4.7x', run: () => assertEq(fn({ perSecond: 1, holdMs: 1, serialPart: 0.1, cores: 8 }).speedup, 4.7) },
          { name: '1,000 cores still give less than 10x', run: () => assertEq(fn({ perSecond: 1, holdMs: 1, serialPart: 0.1, cores: 1000 }).speedup, 9.9) }
        ])'''),
  lab('LAB 45.2 · HONEST LATENCY','Count the Waiting Too','Implement <code>latencies(serviceMs, everyMs)</code>.','One server handles requests one at a time. Request <code>i</code> <strong>arrives</strong> at <code>i × everyMs</code> and needs <code>serviceMs[i]</code>. It starts when it has arrived and the server is free. Return the time from arrival to finish for each request.','lab_45_2_latency.js','latencies',
   'function latencies(serviceMs, everyMs) {\n  return serviceMs; // BUG: ignores the time spent waiting in line\n}',
   ['Keep a variable freeAt: the time at which the server becomes free.','start = Math.max(arrival, freeAt), and finish = start + service.','Push finish - arrival, then set freeAt = finish.'],
   'function latencies(serviceMs, everyMs) {\n  let freeAt = 0;\n  return serviceMs.map((service, i) => {\n    const arrival = i * everyMs;\n    const start = Math.max(arrival, freeAt);\n    freeAt = start + service;\n    return freeAt - arrival;\n  });\n}',
   '// Leaving out this waiting time is called "coordinated omission".\n// k6: use an arrival-rate executor. JMH measures service time only,\n// so never use it to predict what users will feel.',
   '''async (fn) => runTestCases([
          { name: 'Enough capacity: no waiting', run: () => assertDeepEq(fn([5, 5, 5], 10), [5, 5, 5]) },
          { name: 'One slow request delays the ones behind it', run: () => assertDeepEq(fn([100, 5, 5, 5], 10), [100, 95, 90, 85]) },
          { name: 'Too much traffic: the delay keeps growing', run: () => assertDeepEq(fn([20, 20, 20, 20], 10), [20, 30, 40, 50]) }
        ])'''),
  lab('LAB 45.3 · MODEL CHECKING','Build a Tiny Lincheck','Implement <code>explore(threads, initial)</code>.','Each thread is a list of steps. A step is a function <code>(shared, local) =&gt; void</code> that changes the objects it is given. Run the threads in <strong>every possible order</strong>, always keeping each thread\'s own order. Return the sorted list of distinct final <code>shared</code> values, as JSON strings.','lab_45_3_explore.js','explore',
   'function explore(threads, initial) {\n  // BUG: tries only one order\n  const shared = { ...initial };\n  for (const steps of threads) {\n    const local = {};\n    for (const step of steps) step(shared, local);\n  }\n  return [JSON.stringify(shared)];\n}',
   ['Write a recursive go(shared, locals, positions). When every thread is finished, record the result.','For each thread that still has steps, copy shared and that thread\'s local, run one step, and recurse.','Copy with { ...shared } and locals.map((l) => ({ ...l })), so that the branches do not affect each other.'],
   'function explore(threads, initial) {\n  const results = new Set();\n  const go = (shared, locals, pos) => {\n    let finished = true;\n    threads.forEach((steps, t) => {\n      if (pos[t] === steps.length) return;\n      finished = false;\n      const s = { ...shared };\n      const l = locals.map((x) => ({ ...x }));\n      steps[pos[t]](s, l[t]);\n      go(s, l, pos.map((p, i) => (i === t ? p + 1 : p)));\n    });\n    if (finished) results.add(JSON.stringify(shared));\n  };\n  go({ ...initial }, threads.map(() => ({})), threads.map(() => 0));\n  return [...results].sort();\n}',
   'class CounterTest {\n    private var n = 0\n    @Operation fun inc(): Int = ++n\n    @Test fun check() = Lincheck.runConcurrentTest(this::class)\n}\n// Lincheck does the same on real bytecode, and prints the schedule that fails.',
   '''async (fn) => { const inc = [(s, l) => { l.r = s.n; }, (s, l) => { s.n = l.r + 1; }]; return runTestCases([
          { name: 'Finds the lost update', run: () => assertDeepEq(fn([inc, inc], { n: 0 }), ['{"n":1}', '{"n":2}']) },
          { name: 'An atomic step has one outcome', run: () => { const a = [(s) => { s.n++; }]; assertDeepEq(fn([a, a, a], { n: 0 }), ['{"n":3}']); } },
          { name: 'Three threads can lose two updates', run: () => assertDeepEq(fn([inc, inc, inc], { n: 0 }), ['{"n":1}', '{"n":2}', '{"n":3}']) }
        ]); }''')],
 quizzes=[
  q('1. JCStress never showed the bad result on your laptop. What have you proved?','',['That the code is correct on every machine','That the compiler has removed the reordering','That the bad result needs more than two threads','That it did not happen there, and nothing more'],3,['Other CPUs and JVMs may behave differently.','You cannot know that from the absence of a result.','Nothing here suggests that.','Correctness comes from happens-before rules (Lesson 02). The tool can only show that something IS possible.']),
  q('2. Why does JMH ask you to return the result of the benchmark method?','',['So the JIT compiler cannot remove the unused work','So JMH can check that the result is right','So the garbage collector always has something to clean','So that the results can be printed in the report'],0,['Unused results are dead code, and an empty loop is very fast.','JMH does not check correctness.','That is unrelated.','The report shows times, not results.']),
  q('3. 500 requests a second each hold a database connection for 40ms. How many connections are in use on average?','',['About 5 connections','About 12 connections','About 20 connections','About 500 connections'],2,['That would be 10ms each.','That would be 24ms each.','500 × 0.040 = 20. Leave some room for bursts.','That would be a full second each.']),
  q('4. 20% of a job runs inside one global lock. What is the best possible speedup with unlimited cores?','',['Twenty times','Five times','Eighty times','No limit'],1,['That would need a 5% serial part.','1 ÷ 0.2 = 5. Make the locked part smaller before you add cores.','The parallel part is 80%, but that is not the speedup.','The serial part always limits you.']),
  q('5. In your load test, 50 looping users report p99 = 12ms. In production, p99 is 900ms during short freezes. Why did the test miss it?','',['The users stopped sending while the server froze','The users were sending far too many requests','The test ran on a server that had fewer cores','The test measured p99 where it needed the average'],0,['A looping user waits, so the freeze counts as one sample for each. Use a constant arrival rate.','They sent too few during the freeze.','That would make the test slower, not faster.','An average would hide it even more.'])])
