from lesson import *
C=dict(
 slug='looper-handler-messagequeue-handlerthread', key='cm2027_lesson_35', tags='android core', badge='ANDROID INTERNALS',
 title='Lesson 35 — Looper, Handler and MessageQueue', short='Lesson 35 · Looper &amp; MessageQueue',
 eyebrow='Mid-Level Android · Lesson 35', h1='<code>Looper</code>, <code>Handler</code> and <code>MessageQueue</code>',
 sub='Android\'s UI is one thread running one endless loop. Clicks, drawing, lifecycle calls and <code>Dispatchers.Main</code> all go through it. By the end you can explain why a frame was late and build the loop yourself.',
 summary='The loop that runs every Android app. Delays, sync barriers, <code>HandlerThread</code>, and the lock-free queue in Android 17.',
 practice='open <code>practice/</code>, build your own Looper in <code>src/exercises/kotlin/mobile/MiniLooper.kt</code>, then run <code>./gradlew test --tests \'*MiniLooper*\'</code>.',
 ask='<em>"Why does postDelayed(…, 0) not run immediately?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://android-developers.googleblog.com/2026/02/under-hood-android-17s-lock-free.html','Under the hood: Android 17\'s lock-free MessageQueue')+'. It explains the old design, its problem, and the new one.</p><p>Then keep these as references: '+link('https://developer.android.com/about/versions/17/changes/messagequeue','MessageQueue behaviour change (Android 17)')+', '+link('https://developer.android.com/reference/android/os/Looper','<code>Looper</code>')+', '+link('https://developer.android.com/reference/android/os/Handler','<code>Handler</code>')+' and '+link('https://developer.android.com/reference/android/os/HandlerThread','<code>HandlerThread</code>')+'.</p>',
 model='''      <h2>One Thread, One Loop, One Queue</h2>
      <p class="section-lead">The main thread takes a message, runs it to the end, and takes the next. Nothing else can happen on that thread meanwhile. That is why slow code there freezes everything.</p>'''
 +table(['Part','Job'],[
  ['<code>MessageQueue</code>','Holds messages ordered by <strong>when</strong> they are due. When nothing is due, the thread sleeps in the kernel (<code>epoll</code>) and uses no CPU.'],
  ['<code>Looper</code>','Runs the loop: get the next due message, run it, repeat. At most one per thread. The main thread gets one automatically.'],
  ['<code>Handler</code>','Your way in. It posts to one Looper, from any thread.'],
  ['<code>Message</code>','The work, either a <code>Runnable</code> or a small data object. Messages are recycled.'],
  ['<code>HandlerThread</code>','A background thread that already has a Looper']])
 +'''<div class="callout warn"><strong>A delay is a minimum, not a promise.</strong> <code>postDelayed(r, 100)</code> means "not before 100ms". If an earlier message takes 400ms, yours runs after it. The clock is <code>uptimeMillis()</code>, which stops while the device is in deep sleep, so never use it for alarms.</div>
      <h3>How drawing jumps the queue: the sync barrier</h3>
      <p>When a view needs redrawing, the framework puts a <strong>sync barrier</strong> in the queue. Ordinary messages behind it are held back, while messages marked <em>asynchronous</em> (the next frame) may pass. After the frame is scheduled, the barrier is removed. <code>Dispatchers.Main</code> also posts asynchronous messages, so your coroutines are not held back.</p>
      <h3>What changed in Android 17</h3>
      <p>The old queue used one lock. A low-priority background thread holding it could make the main thread wait, which is called <strong>priority inversion</strong>. For apps that target API 37, the queue is <strong>lock-free</strong>: any thread adds to a stack using compare-and-swap (Lesson 03), and only the Looper thread sorts it. Code that reads the private field <code>mMessages</code> by reflection now always sees <code>null</code>. The guidance asks you to use Robolectric 4.17 or newer.</p>
      <div class="callout tip"><strong>Do you still write Handlers?</strong> Rarely. New code uses coroutines. You need this to read older code, stack traces that end in <code>Looper.loop</code>, ANR reports and frame traces.</div>''',
 sim_h='Five Messages, One Thread', sim_lead='Predict the order in which things run, and when.',
 sim={
  'late':dict(label='A slow message',lanes=['Queue','Main thread','Screen'],verdict='The delayed message ran at 400ms instead of 100ms, and 24 frames were missed at 60 fps.',steps=S(
   ('','A click handler starts at 0ms. A toast is posted for 100ms.','sw:toast @100','ta:click','io:frame'),
   ('warn','The handler parses JSON on main. The toast is due, but nobody is reading the queue.','sw:toast due','bad:parsing','bad:frozen'),
   ('bad','300ms later it is still parsing.','sw:toast late','bad:parsing','bad:frozen'),
   ('good','At 400ms the handler returns and the loop continues.','idle:empty','ta:toast','io:frame'))),
  'barrier':dict(label='Sync barrier',lanes=['Queue','Main thread'],verdict='The frame passed two ordinary messages that were posted earlier.',steps=S(
   ('','Two ordinary messages are waiting.','idle:msg1 msg2','ta:busy'),
   ('warn','A view calls invalidate(). A barrier goes in, plus an async frame message.','sw:barrier','ta:busy'),
   ('good','The loop sees the barrier, skips ordinary messages and takes the frame.','idle:msg1 msg2','tb:draw frame'),
   ('good','The barrier is gone, so the ordinary messages continue in order.','idle:empty','ta:msg1, msg2'))),
  'ht':dict(label='HandlerThread',lanes=['Main','"disk" thread'],verdict='A single background thread with a queue. Tasks never overlap, so they need no lock between them.',steps=S(
   ('','Main posts two writes to a Handler on the disk thread.','ta:post ×2','idle:asleep'),
   ('good','Main is free at once. The writes run one after the other.','ta:scroll','tb:write 1'),
   ('','Order is kept because there is one thread.','ta:scroll','tb:write 2'),
   ('good','quitSafely() lets due messages finish, then ends the thread.','ta:quitSafely','idle:ended')))},
 compare=[
  ('Pattern 1: Name the Looper you mean','TRAP: whatever thread this is','''// Deprecated. Crashes on a thread without a
// Looper, or silently picks the wrong one.
val handler = Handler()''','PATTERN: say it','''val handler = Handler(Looper.getMainLooper())

// Or, in coroutine code:
withContext(Dispatchers.Main) { render(state) }'''),
  ('Pattern 2: Remove what you delayed','TRAP: the message keeps the screen alive','''override fun onStart() {
    super.onStart()
    handler.postDelayed({ banner.hide() }, 60_000)
} // Activity closed after 2s? It leaks for 58s.''','PATTERN: cancel it, or use a scope','''private val hide = Runnable { banner.hide() }

override fun onStart() {
    super.onStart()
    handler.postDelayed(hide, 60_000)
}
override fun onStop() {
    handler.removeCallbacks(hide)
    super.onStop()
}
// Coroutines: launch in a lifecycle scope + delay()'''),
  ('Pattern 3: Quit the threads you start','TRAP: a thread per screen, for ever','''val thread = HandlerThread("disk").apply { start() }
val disk = Handler(thread.looper)
// never quit: one more leaked thread every visit''','PATTERN: end it','''fun close() {
    thread.quitSafely() // due messages still run,
}                       // later ones are dropped''')],
 after_compare='<div class="callout tip"><strong>Idle work:</strong> <code>Looper.myQueue().addIdleHandler { warmCache(); false }</code> runs when the queue has nothing due. Return <code>false</code> to run once. It still runs on the main thread, so keep it short.</div>',
 labs=[
  lab('LAB 35.1 · THE QUEUE','Order by Time, Then by Arrival','Implement <code>createQueue()</code> with <code>enqueue(name, when)</code> and <code>next(now)</code>.','<code>next(now)</code> removes and returns the due message with the smallest <code>when</code>, or <code>null</code> if none is due. Messages with the same <code>when</code> come out in the order they were added.','lab_35_1_queue.js','createQueue',
   'function createQueue() {\n  const messages = [];\n  return {\n    enqueue(name, when) { messages.push({ name, when }); },\n    next(now) {\n      const m = messages.shift(); // BUG: ignores time\n      return m ? m.name : null;\n    }\n  };\n}',
   ['Keep the array sorted by when. The head is then always the next candidate.','sort() is stable in modern JavaScript, so equal times keep their order.','In next(): if the head is missing or head.when > now, return null. Otherwise shift it.'],
   'function createQueue() {\n  const messages = [];\n  return {\n    enqueue(name, when) {\n      messages.push({ name, when });\n      messages.sort((a, b) => a.when - b.when);\n    },\n    next(now) {\n      if (!messages.length || messages[0].when > now) return null;\n      return messages.shift().name;\n    }\n  };\n}',
   'val main = Handler(Looper.getMainLooper())\nmain.postDelayed({ log("B") }, 50)\nmain.post { log("A") }\n// A, then B. Both wait for the current message to finish.',
   '''async (fn) => runTestCases([
          { name: 'Earliest first', run: () => { const q = fn(); q.enqueue('b', 50); q.enqueue('a', 10); assertEq(q.next(100), 'a'); assertEq(q.next(100), 'b'); assertEq(q.next(100), null); } },
          { name: 'Not before it is due', run: () => { const q = fn(); q.enqueue('a', 50); assertEq(q.next(49), null); assertEq(q.next(50), 'a'); } },
          { name: 'Same time keeps arrival order', run: () => { const q = fn(); ['x', 'y', 'z'].forEach((n) => q.enqueue(n, 5)); assertDeepEq([q.next(5), q.next(5), q.next(5)], ['x', 'y', 'z']); } }
        ])'''),
  lab('LAB 35.2 · SYNC BARRIER','Let the Frame Through','Implement <code>next(messages)</code>. Every message is due, and they are already in order.','Each message is <code>{ name, async }</code> or <code>{ barrier: true }</code>. If the head is a barrier, take the first <strong>async</strong> message behind it and leave the barrier in place. Remove and return the message name, or <code>null</code>.','lab_35_2_barrier.js','next',
   'function next(messages) {\n  const m = messages.shift(); // BUG: treats a barrier as a message\n  return m ? m.name : null;\n}',
   ['Look at messages[0] before removing anything.','With a barrier at the head, use findIndex((m) => m.async).','Use splice(i, 1)[0].name to remove one item. Return null when the index is -1.'],
   'function next(messages) {\n  if (!messages.length) return null;\n  const i = messages[0].barrier ? messages.findIndex((m) => m.async) : 0;\n  return i < 0 ? null : messages.splice(i, 1)[0].name;\n}',
   '// Framework code (ViewRootImpl), simplified:\nbarrier = queue.postSyncBarrier()        // hidden API\nchoreographer.postCallback(TRAVERSAL) {  // async message\n    queue.removeSyncBarrier(barrier)\n    performTraversals()                  // measure, layout, draw\n}',
   '''async (fn) => runTestCases([
          { name: 'No barrier: plain order', run: () => { const m = [{ name: 'a' }, { name: 'b', async: true }]; assertEq(fn(m), 'a'); assertEq(fn(m), 'b'); assertEq(fn(m), null); } },
          { name: 'A barrier lets only async through', run: () => { const m = [{ barrier: true }, { name: 'a' }, { name: 'frame', async: true }]; assertEq(fn(m), 'frame'); assertEq(fn(m), null, 'Ordinary messages must wait'); assertEq(m.length, 2); } },
          { name: 'A barrier later in the queue does not matter yet', run: () => { const m = [{ name: 'a' }, { barrier: true }, { name: 'b' }]; assertEq(fn(m), 'a'); assertEq(fn(m), null); } }
        ])'''),
  lab('LAB 35.3 · REMOVECALLBACKS','Debounce With a Handler','Implement <code>createDebouncer(handler, delayMs, action)</code>.','Return a function to call on every keystroke with the text. <code>action(text)</code> runs once, <code>delayMs</code> after the <strong>last</strong> keystroke. <code>handler</code> has <code>postDelayed(fn, ms)</code> and <code>removeCallbacks(fn)</code>, which matches by identity.','lab_35_3_debounce.js','createDebouncer',
   'function createDebouncer(handler, delayMs, action) {\n  return (text) => {\n    handler.postDelayed(() => action(text), delayMs); // BUG: one search per key\n  };\n}',
   ['removeCallbacks needs the same function object that you posted.','Keep the pending function in a variable outside the returned function.','On each call: if (pending) handler.removeCallbacks(pending); then store and post a new one.'],
   'function createDebouncer(handler, delayMs, action) {\n  let pending = null;\n  return (text) => {\n    if (pending) handler.removeCallbacks(pending);\n    pending = () => action(text);\n    handler.postDelayed(pending, delayMs);\n  };\n}',
   'private var pending: Runnable? = null\nfun onKey(text: String) {\n    pending?.let(handler::removeCallbacks)\n    pending = Runnable { search(text) }.also { handler.postDelayed(it, 300) }\n}\n// With Flow this is one word: queries.debounce(300)',
   '''async (fn) => {
          const fake = () => { let now = 0; let q = []; return { postDelayed(f, ms) { q.push({ f, at: now + ms }); }, removeCallbacks(f) { q = q.filter((m) => m.f !== f); }, advance(ms) { now += ms; const due = q.filter((m) => m.at <= now).sort((a, b) => a.at - b.at); q = q.filter((m) => m.at > now); due.forEach((m) => m.f()); }, size: () => q.length }; };
          return runTestCases([
            { name: 'Only the last keystroke searches', run: () => { const h = fake(); const got = []; const key = fn(h, 300, (t) => got.push(t)); key('k'); h.advance(100); key('ko'); h.advance(100); key('kot'); h.advance(299); assertDeepEq(got, []); h.advance(1); assertDeepEq(got, ['kot']); } },
            { name: 'Two pauses give two searches', run: () => { const h = fake(); const got = []; const key = fn(h, 300, (t) => got.push(t)); key('a'); h.advance(300); key('ab'); h.advance(300); assertDeepEq(got, ['a', 'ab']); } },
            { name: 'Never leaves old messages queued', run: () => { const h = fake(); const key = fn(h, 300, () => {}); for (let i = 0; i < 20; i++) key('x' + i); assertEq(h.size(), 1); } }
          ]);
        }''')],
 quizzes=[
  q('1. Main is running a click handler that takes 500ms. A background thread calls <code>handler.post { … }</code> at 100ms. When does the block run?','',['At 100ms, since posting interrupts the handler','At 100ms, but on the background thread itself','After 500ms, once the click handler has returned','After 5 seconds, once the ANR timer has expired'],2,['Messages are never interrupted.','A block runs on its Handler\'s thread, not on the thread that posted it.','The loop takes the next message only when the current one is finished.','There is no such rule, and the handler returns long before that.']),
  q('2. What does the main thread do when its queue is empty?','',['It sleeps in the kernel until a message is due','It spins, checking the queue over and over again','It exits, and is started again for the next event','It runs any waiting coroutines from the other threads'],0,['It blocks in epoll with a timeout, so it costs no CPU.','That would drain the battery.','The main loop ends only when the process does.','Coroutines on Main arrive as messages in this same queue.']),
  q('3. Which code still runs after <code>handlerThread.quitSafely()</code>?','',['Every message posted before it, however long the delay','Only the messages that were already due by then','Only a message that is posted after the quit call','No messages at all, since the loop stops instantly'],1,['Delayed messages that are not due yet are dropped.','Due messages finish, and then the loop ends.','Posting after quitting returns false, and the message is ignored.','That describes quit().']),
  q('4. An SDK reads <code>MessageQueue.mMessages</code> by reflection. Your app now targets API 37. What happens on Android 17?','',['It crashes at install time with a manifest error','It works as before since the field still exists','It throws because private fields were all removed','It always reads null, so the SDK logic can break'],3,['Reflection is not checked at install time.','The field exists, but the new queue does not fill it.','This one was kept for compatibility.','Update or remove the SDK. The new queue does not use that field.']),
  q('5. Why did Google replace the lock in <code>MessageQueue</code>?','',['A background thread holding it could delay main','A single lock used too much memory per message','A lock cannot be used by more than two threads','A lock made messages run in the wrong order'],0,['This is priority inversion: an important thread waits for an unimportant one that is not getting CPU time.','Memory was not the reason.','Any number of threads can share a lock.','The order was always correct.'])])
