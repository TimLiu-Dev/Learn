from lesson import *
C=dict(
 slug='migrating-asynctask-callbacks-rxjava', key='cm2027_lesson_37', tags='android', badge='REAL CODEBASES',
 title='Lesson 37 — Moving Old Code to Coroutines', short='Lesson 37 · Old Code → Coroutines',
 eyebrow='Mid-Level Android · Lesson 37', h1='<code>AsyncTask</code>, Callbacks and RxJava → Coroutines',
 sub='Most jobs start with code written before coroutines. By the end you can wrap a callback safely, translate RxJava, and migrate one layer at a time without a rewrite.',
 summary='Wrap callbacks without leaks, read RxJava, and migrate one layer at a time.',
 practice='open <code>practice/</code>, finish <code>src/exercises/kotlin/mobile/Adapters.kt</code>, then run <code>./gradlew test --tests \'*Adapters*\'</code>.',
 ask='<em>"Here is an RxJava chain from work. How would you write it with Flow?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/suspend-cancellable-coroutine.html','<code>suspendCancellableCoroutine</code>')+', including its section on cancellation.</p><p>Then keep these as references: '+link('https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/callback-flow.html','<code>callbackFlow</code>')+', '+link('https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-rx3/','kotlinx-coroutines-rx3')+' and '+link('https://developer.android.com/reference/android/os/AsyncTask','<code>AsyncTask</code>')+' (deprecated in API 30).</p>',
 model='''      <h2>Three Shapes, Three Replacements</h2>
      <p class="section-lead">Ask how many values the old code delivers. That decides the replacement.</p>'''
 +table(['Old code gives you','Replace it with'],[
  ['<strong>One</strong> result, by callback','<code>suspendCancellableCoroutine</code>'],
  ['<strong>Many</strong> values, by listener','<code>callbackFlow { … awaitClose { } }</code>'],
  ['A background task tied to a screen (<code>AsyncTask</code>)','<code>viewModelScope.launch</code> + <code>withContext</code>']])
 +'''<div class="callout warn"><strong>Every wrapper needs a way to stop.</strong> If the coroutine is cancelled, the old work must be cancelled too: <code>invokeOnCancellation { call.cancel() }</code> or <code>awaitClose { unregister() }</code>. Forgetting this is the most common bug in these wrappers.</div>
      <h3>RxJava phrasebook</h3>'''
 +table(['RxJava','Coroutines','Watch out'],[
  ['<code>Single&lt;T&gt;</code>','<code>suspend fun(): T</code>',''],
  ['<code>Completable</code>','<code>suspend fun()</code>',''],
  ['<code>Observable</code>, <code>Flowable</code>','<code>Flow&lt;T&gt;</code>','Flow has backpressure built in: a slow collector suspends the producer'],
  ['<code>BehaviorSubject</code>','<code>MutableStateFlow</code>','Needs a first value, and skips values equal to the last'],
  ['<code>PublishSubject</code>','<code>MutableSharedFlow</code>','<code>emit</code> suspends, or drops with <code>tryEmit</code>'],
  ['<code>subscribeOn(io)</code>','<code>flowOn(Dispatchers.IO)</code>','Both affect what is above them'],
  ['<code>observeOn(main)</code>','Nothing','Code runs in the collector\'s context'],
  ['<code>CompositeDisposable</code>','A scope','Cancelled once, all at the same time'],
  ['<code>switchMap</code> / <code>flatMap</code> / <code>concatMap</code>','<code>flatMapLatest</code> / <code>flatMapMerge</code> / <code>flatMapConcat</code>',''],
  ['<code>onErrorReturn</code>','<code>catch { emit(x) }</code>','<code>catch</code> sees only errors from above it']])
 +'''<h3>How to migrate without a rewrite</h3>
      <ol class="cite-list">
        <li><strong>Add tests</strong> around the behaviour you are about to touch.</li>
        <li><strong>Start at the bottom</strong>: network and database, which already have <code>suspend</code> versions.</li>
        <li><strong>Bridge at the border.</strong> The <code>kotlinx-coroutines-rx3</code> library gives you <code>single.await()</code>, <code>observable.asFlow()</code> and <code>flow.asObservable()</code>.</li>
        <li><strong>Move up one layer per pull request.</strong> Delete the bridge when both sides are done.</li>
      </ol>''',
 sim_h='The User Leaves While a Callback Is Pending', sim_lead='Predict what keeps running.',
 sim={
  'leak':dict(label='Wrapper without cancellation',lanes=['Coroutine','HTTP call','Memory'],verdict='The coroutine stopped, but the request did not. Its callback keeps the screen in memory.',steps=S(
   ('','suspendCoroutine starts the call and waits.','ta:suspended','io:in flight','idle:screen'),
   ('warn','The user leaves and the scope is cancelled. suspendCoroutine cannot react to that.','sw:cancelling','io:in flight','bad:screen held'),
   ('bad','10 seconds later the response arrives. Data was used for nothing.','idle:ended','bad:wasted','bad:freed late'))),
  'ok':dict(label='suspendCancellableCoroutine',lanes=['Coroutine','HTTP call','Memory'],verdict='Cancelling the coroutine cancelled the call. Nothing is left behind.',steps=S(
   ('','The wrapper registers invokeOnCancellation { call.cancel() }.','ta:suspended','io:in flight','idle:screen'),
   ('good','The scope is cancelled, so the call is cancelled too.','sw:cancelled','sw:cancelled','idle:screen'),
   ('good','The callback is released and the screen can be collected.','idle:ended','idle:closed','idle:free'))),
  'flow':dict(label='callbackFlow',lanes=['Collector','Listener','GPS'],verdict='The listener lives exactly as long as the collector.',steps=S(
   ('','collect() starts the block, which registers the listener.','ta:collect','tb:registered','io:on'),
   ('','Each callback calls trySend(value).','ta:value','tb:trySend','io:on'),
   ('good','The screen stops. awaitClose { } unregisters.','sw:cancelled','idle:removed','idle:off')))},
 compare=[
  ('Pattern 1: One-shot callback','TRAP: cannot be cancelled','''suspend fun Call.await(): Response =
    suspendCoroutine { cont ->
        enqueue(object : Callback {
            override fun onResponse(c: Call, r: Response) =
                cont.resume(r)
            override fun onFailure(c: Call, e: IOException) =
                cont.resumeWithException(e)
        })
    }''','PATTERN: cancel both ways','''suspend fun Call.await(): Response =
    suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onResponse(c: Call, r: Response) =
                cont.resume(r) { _, _, _ -> r.close() }
            override fun onFailure(c: Call, e: IOException) =
                cont.resumeWithException(e)
        })
    }
// If cancelled at the last moment, the
// response is closed instead of leaked.'''),
  ('Pattern 2: AsyncTask','TRAP: leaks, and cannot be tested','''class LoadTask(val activity: MainActivity) :
    AsyncTask<Int, Void, User>() {
    override fun doInBackground(vararg id: Int?) =
        db.loadUser(id[0]!!)
    override fun onPostExecute(u: User) {
        activity.show(u) // may be destroyed
    }
}''','PATTERN: ViewModel + StateFlow','''class UserViewModel(private val repo: UserRepo) : ViewModel() {
    private val _user = MutableStateFlow<User?>(null)
    val user = _user.asStateFlow()

    fun load(id: Int) {
        viewModelScope.launch { _user.value = repo.user(id) }
    }
}'''),
  ('Pattern 3: A search box in RxJava','BEFORE','''searchSubject
    .debounce(300, MILLISECONDS)
    .distinctUntilChanged()
    .switchMapSingle { api.search(it) }
    .subscribeOn(Schedulers.io())
    .observeOn(AndroidSchedulers.mainThread())
    .subscribe(::show, ::showError)
    .addTo(disposables)''','AFTER','''queries // MutableStateFlow: already distinct
    .debounce(300)
    .mapLatest { api.search(it) } // suspend
    .catch { showError(it) }
    .onEach { show(it) }
    .launchIn(viewModelScope)''')],
 after_compare='<div class="callout warn"><strong>One difference that bites:</strong> after <code>catch</code>, a Flow has <strong>ended</strong>, just as an Rx stream ends after <code>onError</code>. To keep a search box working after one failed request, catch inside <code>mapLatest</code> and return an error state.</div>',
 labs=[
  lab('LAB 37.1 · ONE RESULT','Wrap a Callback','Implement <code>awaitCall(call, signal)</code>.','<code>call.enqueue(onOk, onError)</code> starts it and <code>call.cancel()</code> stops it. Return a promise for the result. If <code>signal</code> fires <code>"abort"</code>, cancel the call and reject with <code>new Error("cancelled")</code>. If <code>signal.aborted</code> is already <code>true</code>, never start the call.','lab_37_1_await.js','awaitCall',
   'function awaitCall(call, signal) {\n  // BUG: ignores cancellation completely\n  return new Promise((resolve, reject) => call.enqueue(resolve, reject));\n}',
   ['Check signal.aborted first, and reject before calling enqueue.','signal.addEventListener("abort", () => { … }) is your invokeOnCancellation.','In the abort listener, call call.cancel() and then reject(new Error("cancelled")).'],
   'function awaitCall(call, signal) {\n  return new Promise((resolve, reject) => {\n    if (signal.aborted) return reject(new Error("cancelled"));\n    signal.addEventListener("abort", () => {\n      call.cancel();\n      reject(new Error("cancelled"));\n    });\n    call.enqueue(resolve, reject);\n  });\n}',
   'suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->\n    cont.invokeOnCancellation { cancel() }\n    enqueue(/* resume or resumeWithException */)\n}',
   '''async (fn) => {
          const make = () => { const c = { started: 0, cancelled: 0, enqueue(ok, err) { c.started++; c.ok = ok; c.err = err; }, cancel() { c.cancelled++; } }; return c; };
          const outcome = (p) => p.then((v) => 'ok ' + v, (err) => 'error ' + err.message);
          return runTestCases([
            { name: 'Success and failure', run: async () => { const s = new AbortController().signal; const a = make(); const p = outcome(fn(a, s)); a.ok(7); assertEq(await p, 'ok 7'); const b = make(); const r = outcome(fn(b, s)); b.err(new Error('offline')); assertEq(await r, 'error offline'); } },
            { name: 'Cancelling stops the real work', run: async () => { const ac = new AbortController(); const c = make(); const p = outcome(fn(c, ac.signal)); ac.abort(); assertEq(await Promise.race([p, new Promise((r) => setTimeout(() => r('still waiting'), 50))]), 'error cancelled'); assertEq(c.cancelled, 1); } },
            { name: 'Already cancelled: never starts', run: async () => { const ac = new AbortController(); ac.abort(); const c = make(); const p = fn(c, ac.signal); assertEq(await Promise.race([outcome(p), new Promise((r) => setTimeout(() => r('still waiting'), 50))]), 'error cancelled'); assertEq(c.started, 0); } }
          ]);
        }'''),
  lab('LAB 37.2 · MANY VALUES','Build callbackFlow','Implement <code>listenerFlow(source)</code>, which returns <code>{ collect(onValue) }</code>.','Nothing is registered until <code>collect</code> is called. <code>collect</code> registers a listener with <code>source.add(fn)</code> and returns a <code>cancel()</code> function that calls <code>source.remove(fn)</code> <strong>once</strong>, even if it is called twice. No values may arrive after cancel.','lab_37_2_flow.js','listenerFlow',
   'function listenerFlow(source) {\n  let onValue = () => {};\n  source.add((v) => onValue(v)); // BUG: registers too early and never stops\n  return {\n    collect(cb) { onValue = cb; return () => {}; }\n  };\n}',
   ['Move source.add inside collect. That is what makes the flow cold.','Each collect needs its own listener function.','In cancel, use an active flag: if (!active) return; active = false; source.remove(listener).'],
   'function listenerFlow(source) {\n  return {\n    collect(onValue) {\n      let active = true;\n      const listener = (v) => { if (active) onValue(v); };\n      source.add(listener);\n      return () => {\n        if (!active) return;\n        active = false;\n        source.remove(listener);\n      };\n    }\n  };\n}',
   'fun LocationClient.locations(): Flow<Location> = callbackFlow {\n    val listener = LocationListener { trySend(it) }\n    register(listener)\n    awaitClose { unregister(listener) }\n}.conflate() // keep only the newest if the collector is slow',
   '''async (fn) => {
          const src = () => { const s = { list: [], removed: 0, add(f) { s.list.push(f); }, remove(f) { s.removed++; s.list = s.list.filter((x) => x !== f); }, fire(v) { [...s.list].forEach((f) => f(v)); } }; return s; };
          return runTestCases([
            { name: 'Cold: registers only on collect', run: () => { const s = src(); const f = fn(s); assertEq(s.list.length, 0); f.collect(() => {}); assertEq(s.list.length, 1); } },
            { name: 'Each collector has its own listener', run: () => { const s = src(); const f = fn(s); const a = []; const b = []; const stopA = f.collect((v) => a.push(v)); f.collect((v) => b.push(v)); s.fire(1); stopA(); s.fire(2); assertDeepEq(a, [1]); assertDeepEq(b, [1, 2]); } },
            { name: 'Unregisters exactly once', run: () => { const s = src(); const stop = fn(s).collect(() => {}); stop(); stop(); assertEq(s.removed, 1); assertEq(s.list.length, 0); } }
          ]);
        }'''),
  lab('LAB 37.3 · SWITCHMAP','Only the Latest Answer Counts','Implement <code>mapLatest(load, onResult)</code>.','Return a function <code>send(query)</code>. A new query makes every older one irrelevant: its result or error is ignored. A failure of the <strong>current</strong> query calls <code>onResult({ error: message })</code>, and later queries still work. Success calls <code>onResult({ value })</code>.','lab_37_3_latest.js','mapLatest',
   'function mapLatest(load, onResult) {\n  return async (query) => {\n    // BUG: slow old answers overwrite new ones, and errors escape\n    onResult({ value: await load(query) });\n  };\n}',
   ['Count the queries. Each call remembers its own number.','After the await, compare your number with the newest one before you call onResult.','Do the same check in the catch block.'],
   'function mapLatest(load, onResult) {\n  let latest = 0;\n  return async (query) => {\n    const mine = ++latest;\n    try {\n      const value = await load(query);\n      if (mine === latest) onResult({ value });\n    } catch (err) {\n      if (mine === latest) onResult({ error: err.message });\n    }\n  };\n}',
   'queries.debounce(300)\n    .mapLatest { q ->\n        try { Result.success(api.search(q)) }\n        catch (e: CancellationException) { throw e } // never swallow this\n        catch (e: IOException) { Result.failure(e) }\n    }\n    .collect(::render)\n// Unlike this lab, mapLatest also CANCELS the older request.',
   '''async (fn) => {
          const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
          return runTestCases([
            { name: 'A slow old answer is ignored', run: async () => { const got = []; const send = fn(async (q) => { await sleep(q === 'k' ? 30 : 5); return q; }, (r) => got.push(r)); const a = send('k'); const b = send('kot'); await a; await b; assertDeepEq(got, [{ value: 'kot' }]); } },
            { name: 'A slow old failure is ignored too', run: async () => { const got = []; const send = fn(async (q) => { await sleep(q === 'k' ? 20 : 1); if (q === 'k') throw new Error('old'); return q; }, (r) => got.push(r)); const a = send('k'); const b = send('x'); await a; await b; assertDeepEq(got, [{ value: 'x' }]); } },
            { name: 'Still works after an error', run: async () => { const got = []; const send = fn(async (q) => { if (q === 'bad') throw new Error('offline'); return q; }, (r) => got.push(r)); await send('bad'); await send('ok'); assertDeepEq(got, [{ error: 'offline' }, { value: 'ok' }]); } }
          ]);
        }''')],
 quizzes=[
  q('1. An SDK calls your listener every time the battery level changes. What should you wrap it with?','',['suspendCancellableCoroutine, with one resume','callbackFlow, with awaitClose to unregister it','withContext, on the background IO dispatcher','runBlocking, inside of the listener callback'],1,['A continuation can be resumed only once.','Many values over time make a Flow, and awaitClose removes the listener.','withContext changes thread. It does not turn callbacks into values.','That would block the thread that delivers the callbacks.']),
  q('2. What happens if a <code>callbackFlow</code> block does not end with <code>awaitClose</code>?','',['It fails with an IllegalStateException right away','It keeps running until the process has ended','It emits only the very first value it receives','It buffers every value and never emits them'],0,['The library checks this on purpose, because the listener would leak.','It does not get that far.','The flow fails, whatever was sent.','The block has already ended, so nothing more is collected.']),
  q('3. What replaces <code>observeOn(AndroidSchedulers.mainThread())</code> when you collect in <code>viewModelScope</code>?','',['flowOn(Dispatchers.Main), placed just before the collect call','withContext(Dispatchers.Main), used inside of every single operator','launchIn with a separate main-thread scope','Nothing, as collect runs in the caller\'s context'],3,['flowOn changes what is above it, so this would move the producer to main.','Changing context around emissions is not allowed.','viewModelScope already uses the main thread.','The scope decides where collect runs, and viewModelScope is on Main.']),
  q('4. One search fails and the search box then stops reacting for good. Why?','queries.mapLatest { api.search(it) }\n    .catch { showError(it) }\n    .collect { show(it) }',['catch has cancelled the whole viewModelScope','mapLatest accepts only one failure per screen','The flow ended when the exception reached catch','The error was thrown again inside of collect'],2,['catch handles the error, so the scope is fine.','There is no such limit.','An exception ends the flow. Catch inside mapLatest and return an error state instead.','Nothing was rethrown here.']),
  q('5. You migrate a large RxJava app. What is the best first step?','',['Rewrite every ViewModel in one large release','Convert the data layer and bridge at the border','Replace each Subject with a StateFlow right away','Remove the RxJava library and fix what breaks'],1,['A change that size is hard to review and to undo.','Small steps from the bottom keep the app working. await() and asFlow() connect both worlds.','StateFlow needs a first value and drops equal ones, so this changes behaviour.','You would have a broken build for weeks.'])])
