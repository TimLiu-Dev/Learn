from lesson import *
C=dict(
 slug='binder-anr-strictmode-perfetto', key='cm2027_lesson_36', tags='android', badge='ANDROID INTERNALS',
 title='Lesson 36 — Binder Threads, ANRs and Perfetto', short='Lesson 36 · Binder, ANRs &amp; Perfetto',
 eyebrow='Mid-Level Android · Lesson 36', h1='Binder Threads, ANRs, StrictMode and Perfetto',
 sub='Play Console says "ANR in com.example: Input dispatching timed out". By the end you can read that report, find what really blocked the main thread, and catch the next one before release.',
 summary='Read an ANR report, find the thread that is really to blame, and record a trace that proves it.',
 practice='open <code>practice/</code>, build a stall detector in <code>src/exercises/kotlin/mobile/Watchdog.kt</code>, then run <code>./gradlew test --tests \'*Watchdog*\'</code>. On a device, also record one Perfetto trace of your own app.',
 ask='<em>"My ANR trace shows main in nativePollOnce. What does that mean?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://developer.android.com/topic/performance/anrs/diagnose-and-fix-anrs','Diagnose and fix ANRs')+'.</p><p>Then keep these as references: '+link('https://developer.android.com/topic/performance/anrs/find-unresponsive-thread','Find the unresponsive thread')+', '+link('https://developer.android.com/topic/performance/vitals/anr','ANRs')+', '+link('https://developer.android.com/reference/android/os/StrictMode','<code>StrictMode</code>')+', '+link('https://perfetto.dev/docs/','Perfetto docs')+' and '+link('https://developer.android.com/reference/android/app/ApplicationExitInfo','<code>ApplicationExitInfo</code>')+'.</p>',
 model='''      <h2>The Main Thread Did Not Answer</h2>
      <p class="section-lead">An ANR means the system asked your app for something and got no answer in time. The main thread was busy, or it was waiting for someone else.</p>'''
 +table(['What was asked','Time limit'],[
  ['Handle a tap or key','5 seconds'],
  ['Finish a foreground broadcast','10 seconds on Android 13 and lower, 10 to 20 on Android 14 and higher'],
  ['Finish a background broadcast','60 seconds on Android 13 and lower, 60 to 120 on Android 14 and higher'],
  ['Call <code>startForeground()</code> after <code>startForegroundService()</code>','5 seconds']])
 +'''<h3>Binder: calls that cross processes</h3>
      <p>System services such as <code>PackageManager</code> live in other processes. You reach them through <strong>Binder</strong>. Two facts matter:</p>
      <ul class="cite-list">
        <li><strong>Outgoing calls block you.</strong> A call that looks like a getter waits for another process. On main, a slow system service becomes your ANR.</li>
        <li><strong>Incoming calls do not arrive on main.</strong> Methods of your bound AIDL service or <code>ContentProvider</code> run on a small pool of binder threads, several at once. That code must be thread-safe.</li>
      </ul>
      <p>All Binder calls in a process share a buffer of about 1 MB. Pass an ID, not a bitmap, or you get <code>TransactionTooLargeException</code>.</p>
      <h3>Reading an ANR: look at <code>main</code> first</h3>'''
 +table(['Main thread shows','Meaning','Next step'],[
  ['<code>Blocked</code>, "waiting to lock … held by thread 23"','Lock contention','Read thread 23. The bug is what <em>it</em> is doing.'],
  ['<code>BinderProxy.transact</code>','Waiting for another process','Move the call off main'],
  ['File, database or <code>SharedPreferences</code> frames','Disk on main','Move it off main. Use DataStore.'],
  ['<code>Runnable</code> in your own code','Heavy computation','<code>Dispatchers.Default</code>'],
  ['<code>nativePollOnce</code>','Main was idle when the trace was taken','The trace came too late, or the whole device was overloaded. Check CPU load and other reports.']])
 +'''<h3>Two tools to use before release</h3>
      <div class="two-col">
        <div class="card"><h3 style="margin-top:0; color:var(--accent);">StrictMode</h3><p style="color:var(--text-muted); margin-bottom:0;">In debug builds, it logs each disk or network access on the main thread with a stack trace. Turn it on in <code>Application.onCreate</code>.</p></div>
        <div class="card"><h3 style="margin-top:0; color:var(--purple);">Perfetto</h3><p style="color:var(--text-muted); margin-bottom:0;">Records what every thread did, moment by moment. Learn three states: <strong>Running</strong> (on a CPU), <strong>Runnable</strong> (ready, but no CPU is free) and <strong>Sleeping</strong> (waiting). A long Runnable stretch means too many busy threads, not slow code.</p></div>
      </div>
      <p>Record with <em>System Tracing</em> in Developer Options, open the file at <a href="https://ui.perfetto.dev" target="_blank" rel="noopener">ui.perfetto.dev</a>, and find your app\'s main thread.</p>''',
 sim_h='Who Is Really to Blame?', sim_lead='The report blames the main thread. Predict which thread you must fix.',
 sim={
  'lock':dict(label='Lock held during I/O',lanes=['main','db-writer','User taps'],verdict='main was the victim. The bug is db-writer holding a lock while it writes to disk.',steps=S(
   ('','db-writer takes the cache lock and starts a slow write.','ta:idle','tb:lock + write',None),
   ('warn','onClick reads the cache and needs the same lock.','bad:BLOCKED','tb:writing','sw:tap 1'),
   ('warn','2 seconds later the disk is still busy.','bad:BLOCKED','tb:writing','sw:tap 2'),
   ('bad','5 seconds after the first tap: ANR.','bad:ANR','tb:writing','bad:timeout'))),
  'binder':dict(label='Slow Binder call',lanes=['main','system_server','User taps'],verdict='One line that looked like a getter was a call to a busy process.',steps=S(
   ('','A list row calls packageManager.getPackageInfo() while binding.','ta:transact','tb:queue',None),
   ('warn','The system service is busy with other apps. main sleeps.','bad:waiting','tb:busy','sw:tap'),
   ('good','The answer arrives after 900ms. No ANR, but a frozen frame.','ta:continue','tb:reply','ta:handled'))),
  'cpu':dict(label='No CPU left',lanes=['main','32 workers'],verdict='main was Runnable, not slow. Fewer workers would fix it.',steps=S(
   ('','32 image decoders start on an 8-core phone.','ta:Running','tb:Running'),
   ('warn','main has a frame to draw but has to wait for a CPU.','sw:Runnable','tb:Running'),
   ('bad','In Perfetto you see long Runnable stretches on main.','bad:frame late','tb:Running'),
   ('good','With limitedParallelism(4) a CPU is free in time.','ta:Running','tb:4 running')))},
 compare=[
  ('Ticket 1: ANR in onClick','TRAP: slow work while holding a lock','''synchronized(cacheLock) {
    cache[id] = item
    file.writeText(encode(cache)) // seconds
}
// main: synchronized(cacheLock) { cache[id] }''','PATTERN: copy inside, write outside','''val snapshot = synchronized(cacheLock) {
    cache[id] = item
    cache.toMap()
}
file.writeText(encode(snapshot))'''),
  ('Ticket 2: ANR in a broadcast receiver','TRAP: network call in onReceive','''override fun onReceive(c: Context, i: Intent) {
    api.syncBlocking() // runs on main
}''','PATTERN: hand it over','''override fun onReceive(c: Context, i: Intent) {
    WorkManager.getInstance(c).enqueueUniqueWork(
        "sync", ExistingWorkPolicy.KEEP,
        OneTimeWorkRequestBuilder<SyncWorker>().build(),
    )
}'''),
  ('Ticket 3: Random crash in a bound service','TRAP: assumes one caller','''private val users = HashMap<Int, User>()

// AIDL method: called on binder threads,
// by several clients at once
override fun register(u: User) {
    users[u.id] = u
}''','PATTERN: thread-safe state','''private val users = ConcurrentHashMap<Int, User>()

override fun register(u: User) {
    users[u.id] = u
}''')],
 after_compare='<h3>Turn StrictMode on today</h3><pre>'+e('''if (BuildConfig.DEBUG) {
    StrictMode.setThreadPolicy(
        StrictMode.ThreadPolicy.Builder()
            .detectDiskReads().detectDiskWrites().detectNetwork()
            .penaltyLog()
            .build()
    )
}''')+'''</pre>
      <h3>Learn why users\' processes died (Android 11+)</h3><pre>'''+e('''val am = getSystemService(ActivityManager::class.java)
am.getHistoricalProcessExitReasons(packageName, 0, 5)
    .filter { it.reason == ApplicationExitInfo.REASON_ANR }
    .forEach { report(it.timestamp, it.traceInputStream) } // read it off main''')+'</pre>',
 labs=[
  lab('LAB 36.1 · DETECT','Which Taps Would Cause an ANR?','Implement <code>findAnrs(messages, taps, limitMs)</code>.','<code>messages</code> are <code>{ start, end }</code> blocks of main-thread work, in order and not overlapping. A tap during a block waits until that block ends. Return the tap times that wait <code>limitMs</code> or longer.','lab_36_1_anr.js','findAnrs',
   'function findAnrs(messages, taps, limitMs) {\n  // BUG: blames long messages, even when nobody tapped\n  return messages.filter((m) => m.end - m.start >= limitMs).map((m) => m.start);\n}',
   ['Start from the taps, not from the messages.','For each tap, find the block where start <= tap and tap < end.','Its wait is end - tap. Keep the tap when that is >= limitMs.'],
   'function findAnrs(messages, taps, limitMs) {\n  return taps.filter((tap) => {\n    const busy = messages.find((m) => m.start <= tap && tap < m.end);\n    return !!busy && busy.end - tap >= limitMs;\n  });\n}',
   '// A 10-second freeze that nobody touches is not reported as an input ANR.\n// It is still a bug. A watchdog in debug builds will catch it.',
   '''async (fn) => runTestCases([
          { name: 'A tap at the start of a long block', run: () => assertDeepEq(fn([{ start: 0, end: 6000 }], [100], 5000), [100]) },
          { name: 'A late tap waits less', run: () => assertDeepEq(fn([{ start: 0, end: 6000 }], [100, 2000], 5000), [100]) },
          { name: 'No tap, no input ANR', run: () => assertDeepEq(fn([{ start: 0, end: 60000 }], [], 5000), []) },
          { name: 'Taps while idle are fine', run: () => assertDeepEq(fn([{ start: 0, end: 9000 }, { start: 9500, end: 9600 }], [9200, 9550], 5000), []) }
        ])'''),
  lab('LAB 36.2 · DIAGNOSE','Follow the Lock to the Culprit','Implement <code>findCulprit(threads)</code>.','Each thread is <code>{ name, waitingFor, holds, top }</code>, where <code>holds</code> is a list of locks. Start at <code>"main"</code>. While the thread waits for a lock, move to the thread that holds it. Return <code>"name: top"</code> of the last one. If the chain comes back to a thread you have seen, return <code>"deadlock"</code>.','lab_36_2_culprit.js','findCulprit',
   'function findCulprit(threads) {\n  const main = threads.find((t) => t.name === "main");\n  return main.name + ": " + main.top; // BUG: blames the victim\n}',
   ['Loop: while (current.waitingFor) find the thread whose holds includes it.','Keep a Set of the names you have visited.','If the next name is already in the Set, return "deadlock".'],
   'function findCulprit(threads) {\n  let current = threads.find((t) => t.name === "main");\n  const seen = new Set();\n  while (current.waitingFor) {\n    if (seen.has(current.name)) return "deadlock";\n    seen.add(current.name);\n    current = threads.find((t) => t.holds.includes(current.waitingFor));\n  }\n  return current.name + ": " + current.top;\n}',
   '"main" prio=5 tid=1 Blocked\n  at com.example.Cache.get(Cache.kt:21)\n  - waiting to lock <0x0b1f4c12> held by thread 23\n\n"db-writer" prio=5 tid=23 Native\n  at java.io.FileOutputStream.write(...)   <- the culprit\n  - locked <0x0b1f4c12>',
   '''async (fn) => runTestCases([
          { name: 'main itself is slow', run: () => assertEq(fn([{ name: 'main', waitingFor: null, holds: [], top: 'parseJson' }]), 'main: parseJson') },
          { name: 'Follows two locks', run: () => assertEq(fn([{ name: 'main', waitingFor: 'A', holds: [], top: 'Cache.get' }, { name: 'sync', waitingFor: 'B', holds: ['A'], top: 'Db.lock' }, { name: 'db', waitingFor: null, holds: ['B'], top: 'write' }]), 'db: write') },
          { name: 'Recognises a deadlock', run: () => assertEq(fn([{ name: 'main', waitingFor: 'A', holds: ['B'], top: 'x' }, { name: 'bg', waitingFor: 'B', holds: ['A'], top: 'y' }]), 'deadlock') }
        ])'''),
  lab('LAB 36.3 · TRACE','Slow Code or No CPU?','Implement <code>explain(slices)</code> for one late frame on the main thread.','Each slice is <code>{ state, ms }</code> with state <code>"Running"</code>, <code>"Runnable"</code> or <code>"Sleeping"</code>. Add up the time per state. Return <code>"slow code"</code>, <code>"CPU overloaded"</code> or <code>"waiting on something"</code> for the largest one.','lab_36_3_trace.js','explain',
   'function explain(slices) {\n  return "slow code"; // BUG: the usual guess\n}',
   ['Build a totals object, such as { Running: 0, Runnable: 0, Sleeping: 0 }.','Find the state with the largest total.','Map Running → slow code, Runnable → CPU overloaded, Sleeping → waiting on something.'],
   'function explain(slices) {\n  const total = { Running: 0, Runnable: 0, Sleeping: 0 };\n  for (const s of slices) total[s.state] += s.ms;\n  const worst = Object.keys(total).sort((a, b) => total[b] - total[a])[0];\n  return { Running: "slow code", Runnable: "CPU overloaded", Sleeping: "waiting on something" }[worst];\n}',
   '// Name your own work so that it shows up in the trace (androidx.tracing):\ntrace("decodeAvatar") {\n    BitmapFactory.decodeStream(input)\n}',
   '''async (fn) => runTestCases([
          { name: 'Mostly running', run: () => assertEq(fn([{ state: 'Running', ms: 30 }, { state: 'Runnable', ms: 2 }]), 'slow code') },
          { name: 'Many short waits for a CPU add up', run: () => assertEq(fn([{ state: 'Running', ms: 9 }, { state: 'Runnable', ms: 6 }, { state: 'Runnable', ms: 6 }]), 'CPU overloaded') },
          { name: 'Asleep: lock, disk or Binder', run: () => assertEq(fn([{ state: 'Running', ms: 3 }, { state: 'Sleeping', ms: 40 }]), 'waiting on something') }
        ])''')],
 quizzes=[
  q('1. An ANR trace shows main <code>Blocked</code>, "held by thread 23". What do you read next?','',['The stack of thread 23, to see what it does','The main thread\'s next frame, to see its caller','The list of loaded classes, to see their versions','The garbage collector log, to see its pauses'],0,['main is the victim. The thread that holds the lock is where the fix belongs.','That tells you who needed the lock, not why it was held so long.','It is not related to locks.','A GC pause would not name a lock owner.']),
  q('2. Which thread runs a method of your AIDL service when another app calls it?','',['Your main thread, once it has become idle','A new thread, created for each single call','A thread from your process\'s own binder pool','The calling app\'s thread, inside your process'],2,['That is true for lifecycle methods such as onBind, not for AIDL methods.','Threads are pooled and reused.','Several calls can run at the same time, so shared state must be thread-safe.','Threads never move between processes.']),
  q('3. In Perfetto, main is <strong>Runnable</strong> for 40ms during a late frame. What does that suggest?','',['The main thread is executing slow drawing code','The main thread is waiting for a database lock','The main thread is asleep until a message arrives','The main thread is ready but cannot get a CPU'],3,['That would be Running.','That would be Sleeping.','That would be Sleeping too.','Look at what else is running. Limit parallel background work.']),
  q('4. Which main-thread line can wait for another process?','',['val name = user.name.trim().lowercase() + " (you)"','val info = packageManager.getPackageInfo(id, 0)','val next = state.value.copy(loading = true)','val sum = prices.fold(0) { a, b -> a + b }'],1,['Pure string work in your own process.','It is a Binder call to system_server. Do it off main and cache the result.','Only allocates an object.','Computation in your own process.']),
  q('5. Main shows <code>nativePollOnce</code> in an ANR trace. What does it mean?','',['A native library has crashed the main thread','The main thread is stuck in an endless loop','Main was already idle when the trace was taken','The app was missing a permission it needed'],2,['A crash produces a different report.','Then you would see your own code in the stack.','The slow message had finished, or the device was overloaded. Look for a pattern across many reports.','Missing permissions throw exceptions.'])])
