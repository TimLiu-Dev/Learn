from lesson import *
C=dict(
 slug='debugging-thread-dumps-jfr-coroutine-leaks', key='cm2027_lesson_44', tags='core systems springboot android', badge='SENIOR SKILL',
 title='Lesson 44 — Debugging Hangs, Slowness and Leaks', short='Lesson 44 · Debugging',
 eyebrow='Senior Core · Lesson 44', h1='Debugging Hangs, Slowness and Leaks',
 sub='Seniors are called when nobody knows why it hangs. By the end you have a fixed routine: which tool to use, what to type, and what the output means. All output on this page is from real runs.',
 summary='A routine for "it hangs", "it is slow" and "it leaks": thread dumps, Flight Recorder and coroutine dumps.',
 practice='open <code>practice/</code> and run <code>./gradlew :proof:mystery -Pcase=1</code>, then cases 2 and 3. Each one hangs. Use a second terminal to find out why, <strong>before</strong> you read the source.',
 ask='<em>"Here is a thread dump from work, with names removed. What do you see?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://docs.oracle.com/en/java/javase/25/docs/specs/man/jcmd.html','The <code>jcmd</code> command')+'. Try <code>jcmd &lt;pid&gt; help</code> on your own process.</p><p>Then keep these as references: '+link('https://docs.oracle.com/en/java/javase/25/docs/specs/man/jfr.html','The <code>jfr</code> command')+', '+link('https://github.com/Kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-debug/README.md','kotlinx-coroutines-debug')+', '+link('https://github.com/async-profiler/async-profiler','async-profiler')+' and '+link('https://square.github.io/leakcanary/','LeakCanary')+'.</p>',
 model='''      <h2>First Question: Is It Working or Waiting?</h2>
      <p class="section-lead">Look at the CPU. It splits every case in two, and it takes five seconds.</p>'''
 +table(['Symptom','CPU','Likely cause','First tool'],[
  ['Hangs for ever','Near 0%','Deadlock, or a pool waiting for itself','Thread dump'],
  ['Slow','Low','Waiting for a lock, a connection or another service','Three thread dumps, then Flight Recorder'],
  ['Slow','High','Real computation, garbage collection, or a busy loop','CPU profile (async-profiler)'],
  ['Gets worse over days','Any','A leak: threads, coroutines or memory','Compare counts over time']])
 +'''<h3>Tool 1: thread dumps</h3>
<pre>jcmd                              # list Java processes
jcmd &lt;pid&gt; Thread.print           # all platform threads
jcmd &lt;pid&gt; Thread.dump_to_file -format=json dump.json   # includes virtual threads</pre>
      <p><strong>Take three, ten seconds apart.</strong> One dump is a photo. A thread with the same stack in all three is stuck. A thread in <code>RUNNABLE</code> whose stack keeps changing is working.</p>
      <h3>Tool 2: Flight Recorder (JFR)</h3>
      <p>It is built into the JVM and cheap enough for production. It answers "who waited for whom, and for how long":</p>
<pre>jcmd &lt;pid&gt; JFR.start duration=60s filename=/tmp/rec.jfr
jfr view contention-by-site /tmp/rec.jfr
jfr print --events jdk.JavaMonitorEnter /tmp/rec.jfr</pre>
<pre>jdk.JavaMonitorEnter {
  duration = 1.62 s
  previousOwner = "db-writer" (javaThreadId = 40)
  eventThread = "http-7" (javaThreadId = 41)
  stackTrace = [ Contend.readCache() line: 5 ... ]
}</pre>
      <p>In that program <code>db-writer</code> held the lock for only 200ms at a time, but it took it again at once, eight times. <code>http-7</code> waited 1.62 seconds in total. <code>synchronized</code> is not fair, so a waiting thread can be passed again and again. This is <strong>starvation</strong>.</p>
      <h3>Tool 3: coroutine dumps</h3>
      <p>A suspended coroutine has no thread, so it is <strong>not in a thread dump</strong>. Use <code>DebugProbes</code> from <code>kotlinx-coroutines-debug</code>, or the Coroutines tab in the IntelliJ debugger. This is a <code>Mutex</code> locked twice:</p>
<pre>Coroutine StandaloneCoroutine{Active}@3aa078fd, state: SUSPENDED
	at Sync.refresh(Dump.kt:12)
	at Sync.sync(Dump.kt:4)</pre>
      <p>Read it as: <code>sync()</code> called <code>refresh()</code>, which is suspended. Both take the same mutex. Install the probes in tests and debug builds. They cost too much to leave on everywhere.</p>
      <h3>On Android</h3>
      <p>Use ANR traces and Perfetto (Lesson 36), <strong>LeakCanary</strong> for leaked screens, and the Android Studio debugger for coroutines. LeakCanary often finds a coroutine or a Handler message that still holds an Activity.</p>''',
 sim_h='Three Incidents', sim_lead='For each one, decide which tool you would use before you step.',
 sim={
  'hang':dict(label='Hangs, CPU 0%',lanes=['You','What you see'],verdict='A pool waiting for itself. The JVM reports no deadlock for this.',steps=S(
   ('','CPU is near zero, so threads are waiting. You take a thread dump.','ta:Thread.print','io:dump 1'),
   ('warn','You search for "Found one Java-level deadlock". There is nothing.','ta:search','sw:no result'),
   ('','You group threads by stack. Both workers are in FutureTask.get.','ta:group','sw:2 × get()'),
   ('good','The tasks they wait for are in the queue of the same pool.','ta:read code','ta:found'))),
  'slow':dict(label='Slow, CPU 15%',lanes=['You','What you see'],verdict='Flight Recorder named the owner of the lock, which three dumps might have missed.',steps=S(
   ('','Low CPU and high latency: waiting. The dumps look different every time.','ta:3 dumps','sw:unclear'),
   ('','You record 60 seconds with JFR.','ta:JFR.start','io:rec.jfr'),
   ('good','contention-by-site shows readCache(), waiting up to 1.62s.','ta:jfr view','sw:readCache'),
   ('good','The event names the previous owner: db-writer.','ta:jfr print','ta:db-writer'))),
  'leak':dict(label='Worse every day',lanes=['You','Thread count'],verdict='Counts over time find leaks. One snapshot looks normal.',steps=S(
   ('','The service needs a restart every week.','ta:metrics','io:Mon: 80'),
   ('warn','You compare the number of threads per day.','ta:compare','sw:Wed: 400'),
   ('bad','They all have the same name: "pool-N-thread-1", with a growing N.','ta:names','bad:Fri: 900'),
   ('good','Someone creates an executor for every request and never shuts it down.','ta:grep Executors','ta:found')))},
 compare=[
  ('Habit 1: Name everything','TRAP: default names','''val pool = Executors.newFixedThreadPool(8)
scope.launch { sync() }
// The dump says "pool-7-thread-3" and
// "StandaloneCoroutine". Good luck.''','PATTERN: names that you can search for','''val pool = Executors.newFixedThreadPool(8) { r ->
    Thread(r, "report-${ids.incrementAndGet()}")
}
scope.launch(CoroutineName("inbox-sync")) { sync() }'''),
  ('Habit 2: Every wait has a limit','TRAP: waits for ever','''latch.await()
future.get()
lock.lock()''','PATTERN: fail with a message','''check(latch.await(30, SECONDS)) {
    "Warm-up not finished: ${latch.count} left"
}
future.get(5, SECONDS)
// A hang becomes an error with a stack trace.'''),
  ('Habit 3: Export the numbers that show waiting','TRAP: only CPU and memory','''// Dashboard: CPU 20%, memory 60%.
// "Everything looks fine", and users wait.''','PATTERN: queues, pools, threads','''executor.queue.size, executor.activeCount
hikaricp.connections.pending   // must be near 0
jvm.threads.live               // must stay flat
kafka consumer lag             // must not grow
// Micrometer exports most of these for you.''')],
 after_compare='''<div class="callout tip"><strong>Write down what you find while you search.</strong> "10:42 dump 1: 180 of 200 threads in HikariPool.getConnection." It keeps you honest, and it becomes the postmortem.</div>''',
 labs=[
  lab('LAB 44.1 · GROUP','See the Pattern in 200 Threads','Implement <code>groupStacks(threads)</code>.','Each thread is <code>{ name, state, stack: [top, …] }</code>. Group by <code>state</code> and the <strong>first</strong> stack line. Return <code>[{ key: "WAITING getConnection", count, example }]</code>, largest group first, where <code>example</code> is the name of the first thread in the group.','lab_44_1_group.js','groupStacks',
   'function groupStacks(threads) {\n  // BUG: 200 lines that nobody can read\n  return threads.map((t) => ({ key: t.state + " " + t.stack[0], count: 1, example: t.name }));\n}',
   ['Use a Map from key to group.','If the key is new, set { key, count: 0, example: t.name }. Then add 1.','Return [...map.values()].sort((a, b) => b.count - a.count).'],
   'function groupStacks(threads) {\n  const groups = new Map();\n  for (const t of threads) {\n    const key = t.state + " " + t.stack[0];\n    if (!groups.has(key)) groups.set(key, { key, count: 0, example: t.name });\n    groups.get(key).count++;\n  }\n  return [...groups.values()].sort((a, b) => b.count - a.count);\n}',
   '# The same in the shell, good enough at 3 a.m.:\njcmd <pid> Thread.print | grep -A2 "java.lang.Thread.State" \\\n  | grep "at " | sort | uniq -c | sort -rn | head',
   '''async (fn) => runTestCases([
          { name: 'Counts equal stacks', run: () => { const w = (i) => ({ name: 'http-' + i, state: 'WAITING', stack: ['getConnection', 'x' + i] }); assertDeepEq(fn([w(1), { name: 'gc', state: 'RUNNABLE', stack: ['mark'] }, w(2), w(3)]), [{ key: 'WAITING getConnection', count: 3, example: 'http-1' }, { key: 'RUNNABLE mark', count: 1, example: 'gc' }]); } },
          { name: 'The state is part of the group', run: () => assertEq(fn([{ name: 'a', state: 'BLOCKED', stack: ['f'] }, { name: 'b', state: 'RUNNABLE', stack: ['f'] }]).length, 2) },
          { name: 'Largest first', run: () => { const t = (n, s) => Array.from({ length: n }, (_, i) => ({ name: s + i, state: 'WAITING', stack: [s] })); assertDeepEq(fn([...t(2, 'a'), ...t(5, 'b'), ...t(3, 'c')]).map((g) => g.count), [5, 3, 2]); } }
        ])'''),
  lab('LAB 44.2 · COMPARE','Stuck, or Just Busy?','Implement <code>findStuck(dumps)</code>.','<code>dumps</code> is a list of objects from thread name to <code>{ state, top }</code>. Return the sorted names of threads that are in <strong>every</strong> dump with the same <code>top</code>, and are never <code>RUNNABLE</code>. With fewer than 2 dumps you cannot know, so return <code>[]</code>.','lab_44_2_stuck.js','findStuck',
   'function findStuck(dumps) {\n  // BUG: decides from a single photo\n  return Object.keys(dumps[0] || {}).filter((n) => dumps[0][n].state !== "RUNNABLE").sort();\n}',
   ['Return [] when dumps.length < 2.','Start with the names in the first dump, and keep those that pass a check for every dump.','The check: d[name] && d[name].state !== "RUNNABLE" && d[name].top === first[name].top'],
   'function findStuck(dumps) {\n  if (dumps.length < 2) return [];\n  const first = dumps[0];\n  return Object.keys(first)\n    .filter((name) => dumps.every((d) =>\n      d[name] && d[name].state !== "RUNNABLE" && d[name].top === first[name].top))\n    .sort();\n}',
   'for i in 1 2 3; do jcmd <pid> Thread.print > dump$i.txt; sleep 10; done\n# Idle pool workers also look "stuck" in ThreadPoolExecutor.getTask.\n# That is normal: they are waiting for work.',
   '''async (fn) => { const T = (state, top) => ({ state, top }); return runTestCases([
          { name: 'Same place in every dump', run: () => assertDeepEq(fn([{ a: T('BLOCKED', 'lock'), b: T('WAITING', 'x') }, { a: T('BLOCKED', 'lock'), b: T('WAITING', 'y') }]), ['a']) },
          { name: 'A busy loop is not waiting', run: () => assertDeepEq(fn([{ a: T('RUNNABLE', 'f') }, { a: T('RUNNABLE', 'f') }]), []) },
          { name: 'Threads that ended are not stuck', run: () => assertDeepEq(fn([{ a: T('WAITING', 'f') }, {}, { a: T('WAITING', 'f') }]), []) },
          { name: 'One dump proves nothing', run: () => assertDeepEq(fn([{ a: T('BLOCKED', 'f') }]), []) }
        ]); }'''),
  lab('LAB 44.3 · LEAKS','What Only Ever Grows?','Implement <code>findLeaks(snapshots)</code>.','Each snapshot maps a coroutine or thread name to how many are alive. Return the names whose count is higher in <strong>every</strong> snapshot than in the one before, with the largest total growth first. A name that is missing counts as 0. You need at least 3 snapshots, or return <code>[]</code>.','lab_44_3_leaks.js','findLeaks',
   'function findLeaks(snapshots) {\n  // BUG: a busy moment looks like a leak\n  const last = snapshots[snapshots.length - 1];\n  return Object.keys(last).filter((n) => last[n] > (snapshots[0][n] || 0));\n}',
   ['Take the names from the last snapshot.','For each name, make a list of counts: snapshots.map((s) => s[name] || 0).','Keep it if every count (from index 1) is above the previous one. Sort by last minus first.'],
   'function findLeaks(snapshots) {\n  if (snapshots.length < 3) return [];\n  const last = snapshots[snapshots.length - 1];\n  const counts = (name) => snapshots.map((s) => s[name] || 0);\n  const growth = (name) => last[name] - (snapshots[0][name] || 0);\n  return Object.keys(last)\n    .filter((name) => counts(name).every((c, i, all) => i === 0 || c > all[i - 1]))\n    .sort((a, b) => growth(b) - growth(a));\n}',
   '// Group a coroutine dump by name (debug builds and tests):\nDebugProbes.dumpCoroutinesInfo()\n    .groupingBy { it.context[CoroutineName]?.name ?: "unnamed" }\n    .eachCount()',
   '''async (fn) => runTestCases([
          { name: 'Steady growth is a leak', run: () => assertDeepEq(fn([{ sync: 1, ui: 5 }, { sync: 2, ui: 5 }, { sync: 3, ui: 5 }]), ['sync']) },
          { name: 'A busy hour is not', run: () => assertDeepEq(fn([{ http: 10 }, { http: 90 }, { http: 40 }]), []) },
          { name: 'Worst first, and new names count from 0', run: () => assertDeepEq(fn([{ a: 1 }, { a: 2, b: 10 }, { a: 3, b: 50 }]), ['b', 'a']) },
          { name: 'Two points are not a trend', run: () => assertDeepEq(fn([{ a: 1 }, { a: 2 }]), []) }
        ])''')],
 quizzes=[
  q('1. A service is slow, and CPU is at 12%. What does that tell you?','',['Its threads are waiting for something else','Its code needs a faster algorithm somewhere','Its garbage collector is working too hard','Its servers have too few processor cores'],0,['Find out what: a lock, a pool, or another service. Take dumps or a recording.','Slow algorithms use CPU.','Garbage collection uses CPU too.','The cores it has are idle.']),
  q('2. Why take three thread dumps and not one?','',['Because the first dump is always incomplete','Because each dump shows a third of the threads','Because only a comparison shows what is stuck','Because the JVM needs time to detect deadlocks'],2,['Every dump is complete.','Each dump shows all platform threads.','A thread in the same place three times is stuck. Once could be chance.','It detects them at once.']),
  q('3. A coroutine never resumes, and nothing unusual is in the thread dump. Why?','',['The dump leaves out threads that belong to Kotlin','A suspended coroutine is not using any thread','The coroutine is running on a virtual thread','The dispatcher hides its workers from the JVM'],1,['Dispatcher workers are ordinary threads, and they are shown.','It exists only as an object on the heap. Use DebugProbes or the IDE.','Coroutines do not run on virtual threads unless you ask for it.','They are visible as DefaultDispatcher-worker-N.']),
  q('4. JFR shows that <code>http-7</code> waited 1.62s for a lock which is held for only 200ms at a time. How is that possible?','',['The recording rounds every single duration upwards','The system clock was changed during the recording','The thread was sleeping before it took the lock','The owner took the lock again before http-7 could'],3,['It records precise durations.','It uses a monotonic clock.','Sleeping is a different event.','synchronized is not fair. Hold the lock less often, or use a fair lock if you must.']),
  q('5. The number of threads named <code>pool-N-thread-1</code> grows every hour. What is the likely cause?','',['The pool size is larger than the core count','A new executor is created and never shut down','The operating system restarts the idle threads','The pool is creating extra threads for the queue'],1,['Then N would stay the same.','Every new pool gets a new N. Create it once, and share it.','It does not do that.','Those would be named thread-2, thread-3, and so on.'])])
