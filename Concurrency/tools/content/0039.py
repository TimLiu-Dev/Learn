from lesson import *
C=dict(
 slug='on-the-job-android-tickets', key='cm2027_lesson_39', tags='android', badge='ON THE JOB',
 title='Lesson 39 — On the Job: Android Tickets', short='Lesson 39 · On the Job: Android Tickets',
 eyebrow='On the Job · Lesson 39', h1='On the Job: Eight Android Tickets',
 sub='These are the concurrency bugs that fill an Android backlog. By the end you can recognise each one from its ticket, before you open the code.',
 summary='Stale search results, ten token refreshes, leaked collectors, double taps and flaky tests.',
 practice='open <code>practice/</code>, fix <code>src/exercises/kotlin/mobile/TokenStore.kt</code>, then run <code>./gradlew test --tests \'*TokenStore*\'</code>.',
 ask='<em>"Here is a ticket from my team. Which of these eight does it look like?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://developer.android.com/kotlin/coroutines/coroutines-best-practices','Best practices for coroutines in Android')+'.</p><p>Then keep these as references: '+link('https://github.com/square/okhttp/blob/master/docs/recipes.md','OkHttp: handling authentication')+', '+link('https://github.com/square/okhttp/blob/master/okhttp/src/commonJvmAndroid/kotlin/okhttp3/Dispatcher.kt','OkHttp <code>Dispatcher</code>')+', '+link('https://developer.android.com/topic/libraries/architecture/paging/v3-paged-data','Paging')+' and '+link('https://developer.android.com/kotlin/coroutines/test','Testing coroutines on Android')+'.</p>',
 model='''      <h2>Ticket → Cause → Fix</h2>
      <p class="section-lead">Cover the two right-hand columns and try to name the cause yourself.</p>'''
 +table(['Ticket','Likely cause','Fix'],[
  ['1. "Search shows results for something I typed earlier"','A slow old response arrives last','<code>debounce</code> + <code>mapLatest</code>'],
  ['2. "Rotating the phone reloads everything"','Loading starts in <code>onCreate</code>','Load in the ViewModel, once'],
  ['3. "Users are logged out at random"','Ten requests get 401 and start ten refreshes. The first one makes the others\' refresh token invalid.','One refresh, shared by all'],
  ['4. "Battery drain when the app is in the background"','A collector that ignores the lifecycle','<code>collectAsStateWithLifecycle</code> or <code>repeatOnLifecycle</code>'],
  ['5. "Order was created twice"','Double tap, or a retry without a key','Idempotency key (Lesson 38), and a disabled button'],
  ['6. "The message shows again after rotation"','A one-time event stored as state','Clear it once it is shown (Lesson 12)'],
  ['7. "Saving sometimes does nothing"','<code>viewModelScope</code> was cancelled when the user left','An injected app-lifetime scope, or WorkManager'],
  ['8. "This test fails once in twenty runs"','Real time and real dispatchers in a test','<code>runTest</code>, and inject dispatchers']])
 +'''<h3>Debounce or throttle?</h3>
      <div class="two-col">
        <div class="card"><h3 style="margin-top:0; color:var(--accent);">Debounce</h3><p style="color:var(--text-muted); margin-bottom:0;">Waits for a <strong>pause</strong>, then acts on the last value. Use it for search boxes and autosave.</p></div>
        <div class="card"><h3 style="margin-top:0; color:var(--purple);">Throttle</h3><p style="color:var(--text-muted); margin-bottom:0;">Acts <strong>at once</strong>, then ignores more for a while. Use it for buttons. In Flow, <code>sample(100)</code> is a related tool: it takes the latest value every 100ms.</p></div>
      </div>
      <h3>Libraries that have their own threads</h3>
      <ul class="cite-list">
        <li><strong>OkHttp</strong> runs asynchronous calls on its <code>Dispatcher</code>: by default at most 64 at once, and 5 per host. If your images and your API share a host and a client, 5 slow images delay the API.</li>
        <li><strong>WebSocket</strong> listeners are called on an OkHttp thread. Wrap them with <code>callbackFlow</code> (Lesson 37).</li>
        <li><strong>Paging</strong>: use <code>cachedIn(viewModelScope)</code>, or each new collector loads again from the first page.</li>
      </ul>''',
 sim_h='Three Requests, One Expired Token', sim_lead='The server allows each refresh token to be used once. Predict who gets logged out.',
 sim={
  'naive':dict(label='Everyone refreshes',lanes=['Request A','Request B','Auth server'],verdict='B used a refresh token that A had already spent. The user is logged out.',steps=S(
   ('','Both requests get a 401 for the old token.','sw:401','sw:401','idle:refresh R1'),
   ('warn','Both send refresh token R1.','ta:refresh R1','tb:refresh R1','idle:refresh R1'),
   ('good','A arrives first. R1 is now used up, and R2 is issued.','ta:token T2','tb:waiting','ta:now R2'),
   ('bad','B arrives with R1, which looks stolen. The server ends the session.','bad:logged out','bad:logged out','bad:session ended'))),
  'mutex':dict(label='Mutex only',lanes=['Request A','Request B','Auth server'],verdict='A lock alone is not enough. B still refreshes a token that is already new.',steps=S(
   ('','A takes the mutex and refreshes. B waits.','ta:refresh R1','idle:waiting','ta:now R2'),
   ('warn','A is done. B gets the mutex and refreshes as well.','ta:retry OK','sw:refresh R2','sw:now R3'),
   ('warn','It works, but ten 401s mean ten refreshes in a row.','ta:done','sw:slow','sw:10 calls'))),
  'check':dict(label='Mutex + check again',lanes=['Request A','Request B','Auth server'],verdict='One refresh. B noticed that the token had changed while it waited.',steps=S(
   ('','A takes the mutex. Its token T1 is still the current one, so it refreshes.','ta:refresh R1','idle:waiting','ta:now R2'),
   ('good','B gets the mutex. The current token is T2, but B failed with T1.','ta:retry OK','tb:T1 ≠ T2','idle:R2'),
   ('good','So B skips the refresh and retries with T2.','ta:done','tb:retry OK','idle:1 call')))},
 compare=[
  ('Ticket 3: Random logouts','TRAP: refresh on every 401','''override fun authenticate(r: Route?, res: Response): Request {
    val fresh = api.refreshBlocking()
    store.token = fresh
    return res.request.withToken(fresh)
} // OkHttp calls this from several threads''','PATTERN: lock, then check again','''override fun authenticate(r: Route?, res: Response): Request? {
    if (res.priorResponse != null) return null // give up
    val failed = res.request.token()
    synchronized(this) {
        val current = store.token
        val usable = if (current != failed) current
            else api.refreshBlocking().also { store.token = it }
        return res.request.withToken(usable)
    }
}'''),
  ('Ticket 7: The save is lost','TRAP: work tied to the screen','''fun onSaveAndClose() {
    viewModelScope.launch { repo.save(draft) }
    navigator.back() // clears the ViewModel,
}                    // which cancels the save''','PATTERN: the right lifetime','''class NoteRepo(
    private val appScope: CoroutineScope, // injected
    private val dao: NoteDao,
) {
    suspend fun save(n: Note) =
        appScope.async { dao.upsert(n) }.await()
} // the caller may leave, and the write still ends
// Must it survive process death? Use WorkManager.'''),
  ('Ticket 8: The flaky test','TRAP: hoping that 100ms is enough','''@Test fun loads() {
    val vm = HomeViewModel(repo)
    Thread.sleep(100)
    assertEquals("Ada", vm.state.value.name)
}''','PATTERN: control the clock','''@get:Rule val main = MainDispatcherRule()

@Test fun loads() = runTest {
    val vm = HomeViewModel(repo)
    advanceUntilIdle()
    assertEquals("Ada", vm.state.value.name)
}''')],
 after_compare='<div class="callout tip"><strong>Before you fix any of these, reproduce it.</strong> Add a delay in the right place, use <em>Don\'t keep activities</em> in Developer Options, or throttle the network in the emulator. A bug you can trigger every time is nearly solved.</div>',
 labs=[
  lab('LAB 39.1 · TICKET 3','One Refresh for Everybody','Implement <code>createAuth(refresh)</code> with async <code>tokenAfter401(failedToken)</code>. The first current token is <code>"T1"</code>.','If <code>failedToken</code> is no longer the current token, return the current one without refreshing. If a refresh is running, share it. A failed refresh rejects everyone who is waiting, and the next call may try again.','lab_39_1_auth.js','createAuth',
   'function createAuth(refresh) {\n  let current = "T1";\n  return {\n    async tokenAfter401(failedToken) {\n      current = await refresh(); // BUG: every 401 refreshes\n      return current;\n    }\n  };\n}',
   ['First check: if (failedToken !== current) return current;','Keep the running refresh in a variable called inFlight, and return it to later callers.','Clear inFlight in finally, so that a failure does not block later attempts.'],
   'function createAuth(refresh) {\n  let current = "T1";\n  let inFlight = null;\n  return {\n    async tokenAfter401(failedToken) {\n      if (failedToken !== current) return current;\n      if (!inFlight) {\n        inFlight = (async () => {\n          try {\n            current = await refresh();\n            return current;\n          } finally {\n            inFlight = null;\n          }\n        })();\n      }\n      return inFlight;\n    }\n  };\n}',
   'class TokenStore(private var token: String, private val refresh: suspend () -> String) {\n    private val mutex = Mutex()\n    suspend fun tokenAfter401(failed: String): String = mutex.withLock {\n        if (token == failed) token = refresh()\n        token\n    }\n}',
   '''async (fn) => {
          const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
          return runTestCases([
            { name: 'Ten 401s, one refresh', run: async () => { let n = 0; const a = fn(async () => { n++; await sleep(5); return 'T' + (n + 1); }); const r = await Promise.all(Array.from({ length: 10 }, () => a.tokenAfter401('T1'))); assertEq(n, 1, `Refreshed ${n} times`); assertEq(r.every((t) => t === 'T2'), true); } },
            { name: 'A late 401 for the old token does not refresh', run: async () => { let n = 0; const a = fn(async () => { n++; return 'T2'; }); await a.tokenAfter401('T1'); assertEq(await a.tokenAfter401('T1'), 'T2'); assertEq(n, 1); } },
            { name: 'The new token can expire too', run: async () => { let n = 1; const a = fn(async () => 'T' + (++n)); await a.tokenAfter401('T1'); assertEq(await a.tokenAfter401('T2'), 'T3'); } },
            { name: 'Recovers after a failed refresh', run: async () => { let n = 0; const a = fn(async () => { if (++n === 1) throw new Error('offline'); return 'T2'; }); let msg = ''; try { await a.tokenAfter401('T1'); } catch (err) { msg = err.message; } assertEq(msg, 'offline'); assertEq(await a.tokenAfter401('T1'), 'T2'); } }
          ]);
        }'''),
  lab('LAB 39.2 · TICKET 5','Throttle a Button','Implement <code>throttleFirst(now, windowMs, action)</code>.','<code>now()</code> returns the time. The first click runs <code>action()</code> at once. Clicks less than <code>windowMs</code> after the last <strong>accepted</strong> click are ignored. Return <code>true</code> if the action ran, <code>false</code> otherwise.','lab_39_2_throttle.js','throttleFirst',
   'function throttleFirst(now, windowMs, action) {\n  let last = 0; // BUG: may block the very first click\n  return () => {\n    const ok = now() - last >= windowMs;\n    last = now(); // BUG: fast clicking blocks the button for ever\n    if (ok) action();\n    return ok;\n  };\n}',
   ['Start with last = -Infinity, so the first click always passes.','Update last only when you accept a click.','if (now() - last < windowMs) return false; last = now(); action(); return true;'],
   'function throttleFirst(now, windowMs, action) {\n  let last = -Infinity;\n  return () => {\n    if (now() - last < windowMs) return false;\n    last = now();\n    action();\n    return true;\n  };\n}',
   '// Better than a timer: disable the button while the request is running.\nButton(enabled = !state.isPaying, onClick = vm::pay) { Text("Pay") }\n\nfun pay() {\n    if (_state.value.isPaying) return      // safe: onClick is always on main\n    _state.update { it.copy(isPaying = true) }\n    viewModelScope.launch { /* … */ }\n}',
   '''async (fn) => runTestCases([
          { name: 'The first click works, even at time 0', run: () => { let n = 0; const c = fn(() => 0, 500, () => n++); assertEq(c(), true); assertEq(n, 1); } },
          { name: 'A double tap counts once', run: () => { let t = 1000; let n = 0; const c = fn(() => t, 500, () => n++); c(); t = 1200; assertEq(c(), false); assertEq(n, 1); } },
          { name: 'Constant tapping still gets through', run: () => { let t = 0; let n = 0; const c = fn(() => t, 500, () => n++); for (t = 0; t <= 1000; t += 100) c(); assertEq(n, 3); } }
        ])'''),
  lab('LAB 39.3 · TICKET 8','Build a Test Clock','Implement <code>createClock()</code> with <code>now()</code>, <code>schedule(delayMs, fn)</code> and <code>advanceBy(ms)</code>.','<code>advanceBy</code> runs everything due up to and including the new time, in time order. While a task runs, <code>now()</code> is that task\'s time. Tasks that are scheduled <strong>by a task</strong> also run if they are due in the same window.','lab_39_3_clock.js','createClock',
   'function createClock() {\n  let time = 0;\n  let tasks = [];\n  return {\n    now: () => time,\n    schedule(delayMs, fn) { tasks.push({ at: time + delayMs, fn }); },\n    advanceBy(ms) {\n      time += ms; // BUG: jumps to the end before anything runs\n      const due = tasks.filter((t) => t.at <= time);\n      tasks = tasks.filter((t) => t.at > time);\n      due.forEach((t) => t.fn());\n    }\n  };\n}',
   ['Work out the end time first, then loop: take the earliest task, and stop when it is after the end.','Set time = task.at before you run each task.','Look for the earliest task again on every pass, because tasks can add tasks. Finally set time = end.'],
   'function createClock() {\n  let time = 0;\n  const tasks = [];\n  return {\n    now: () => time,\n    schedule(delayMs, fn) {\n      tasks.push({ at: time + delayMs, fn });\n      tasks.sort((a, b) => a.at - b.at);\n    },\n    advanceBy(ms) {\n      const end = time + ms;\n      while (tasks.length && tasks[0].at <= end) {\n        const task = tasks.shift();\n        time = task.at;\n        task.fn();\n      }\n      time = end;\n    }\n  };\n}',
   '@Test fun `retries after one second`() = runTest {\n    launch { repo.loadWithRetry() }\n    runCurrent()               // first attempt\n    advanceTimeBy(1.seconds)\n    runCurrent()               // second attempt\n    assertEquals(2, api.calls)\n} // takes a few milliseconds of real time',
   '''async (fn) => runTestCases([
          { name: 'Runs in time order', run: () => { const c = fn(); const log = []; c.schedule(20, () => log.push('b')); c.schedule(10, () => log.push('a')); c.advanceBy(20); assertDeepEq(log, ['a', 'b']); } },
          { name: 'now() is the time of the task', run: () => { const c = fn(); const log = []; c.schedule(10, () => log.push(c.now())); c.advanceBy(100); assertDeepEq(log, [10]); assertEq(c.now(), 100); } },
          { name: 'A repeating task runs every time', run: () => { const c = fn(); let n = 0; const tick = () => { n++; c.schedule(10, tick); }; c.schedule(10, tick); c.advanceBy(50); assertEq(n, 5); } },
          { name: 'Nothing runs early', run: () => { const c = fn(); let ran = false; c.schedule(10, () => { ran = true; }); c.advanceBy(9); assertEq(ran, false); c.advanceBy(1); assertEq(ran, true); } }
        ])''')],
 quizzes=[
  q('1. "I typed <em>kotlin</em>, and the list shows results for <em>kot</em>." What is the cause?','',['The slower, older response arrived last and won','The debounce time is too long for a fast typist','The list adapter is being updated off the main thread','The server returns the wrong results for short words'],0,['Cancel or ignore older requests with mapLatest.','A long debounce makes results late, not old.','That gives a crash, not old results.','Possible, but then typing the word again would show it too.']),
  q('2. Ten requests fail with 401 together. With a <code>Mutex</code> around <code>refresh()</code> and nothing else, how many refreshes happen?','',['One, since the mutex merges all the waiting calls','Zero, since all of the requests cancel one another','Ten, one after the other, as nobody checks again','Two, for the first call and for the last one'],2,['A mutex makes callers take turns. It does not merge them.','Nothing here cancels anything.','After getting the lock, compare the failed token with the current one.','Every caller that gets the lock refreshes.']),
  q('3. Your app loads images and API data from one host through one OkHttp client. The API becomes slow while images load. Why?','',['OkHttp decodes all images on the main thread','OkHttp sends only one request at any given time','OkHttp gives images a higher priority than JSON','OkHttp allows five async calls per host by default'],3,['OkHttp does not decode images.','It sends many at once, within its limits.','It has no such priorities.','The images take all five places. Use a separate Dispatcher, or raise maxRequestsPerHost.']),
  q('4. "Tapping Save and going back sometimes loses my note." What is the best fix?','',['Show a loading spinner for at least one second','Run the save in a scope that outlives the screen','Call the save function twice to make it safer','Use runBlocking in onCleared to finish the save'],1,['The user can still leave, and everyone waits longer.','An injected application scope finishes the write. Use WorkManager if it must survive process death.','Both would be cancelled.','That blocks the main thread and can cause an ANR.']),
  q('5. Which event should be <strong>debounced</strong> and not throttled?','',['A tap on the button that sends an order','A pull on the list that refreshes the feed','A tap on the heart that likes a photo','A change in the text of a search box'],3,['The user expects this at once. Throttle or disable the button.','This should also start at once.','Show it at once, then send it.','You want to act once, after typing pauses.'])])
