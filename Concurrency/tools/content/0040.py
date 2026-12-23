from lesson import *
C=dict(
 slug='project-snapload-image-loader', key='cm2027_lesson_40', tags='android', badge='PROJECT',
 title='Lesson 40 — Project 1: SnapLoad', short='Lesson 40 · Project: SnapLoad',
 eyebrow='Mid-Level Android · Project 1', h1='Project 1: SnapLoad, an Image Loader Built Four Times',
 sub='Every app uses Coil or Glide, and few developers can say how they work. You will build a small one with raw threads, then executors, coroutines and Flow. Afterwards you can explain what each step made easier.',
 summary='Build an image loader with threads, then executors, coroutines and Flow. Four versions, one test suite.',
 practice='open <code>practice/</code>, finish the core of version 3 in <code>src/exercises/kotlin/mobile/ImageLoader.kt</code>, then run <code>./gradlew test --tests \'*ImageLoader*\'</code>. Then start the build guide above.',
 ask='<em>"Review my version 2. Where can it leak or race?"</em>',
 sources='<p style="margin-top:0;"><strong>Read this one:</strong> '+link('https://coil-kt.github.io/coil/image_pipeline/','Coil\'s image pipeline')+'. Compare it with your own after version 3.</p><p>Then keep these as references: '+link('https://bumptech.github.io/glide/doc/caching.html','Caching in Glide')+', '+link('https://developer.android.com/topic/performance/graphics/cache-bitmap','Caching bitmaps')+' and '+link('https://developer.android.com/topic/performance/graphics/load-bitmap','Loading large bitmaps')+'.</p>',
 model='''      <h2>What Makes an Image Loader Hard</h2>
      <p class="section-lead">Downloading one image is easy. A list that scrolls fast through 500 of them is a concurrency problem with six parts.</p>'''
 +table(['Problem','What the user sees','Solution'],[
  ['Row is reused while its image loads','The wrong face next to a name','Cancel the old request, and check before showing'],
  ['Same image in ten rows','Ten downloads','Share one download'],
  ['500 requests at once','Everything is slow','Limit the downloads'],
  ['Decoding on main','Scrolling stutters','<code>Dispatchers.Default</code>, a few at a time'],
  ['Keeping every image','<code>OutOfMemoryError</code>','A cache with a limit in bytes'],
  ['User leaves','Battery and data are wasted','Cancel when nobody wants the result']])
 +'''<h3>Four versions, one lesson each</h3>'''
 +table(['Version','Built with','What you will feel'],[
  ['1','<code>Thread</code> + <code>Handler</code>','No limit, no cancelling, and manual posting back to main'],
  ['2','<code>ThreadPoolExecutor</code> + <code>Future</code>','Limits are easy. Cancelling and sharing are awkward.'],
  ['3','Coroutines + <code>Semaphore</code>','Cancelling is free. Sharing needs some thought.'],
  ['4','<code>Flow</code> of states','Loading, success and error become one stream for the UI']])
 +'''<div class="callout warn"><strong>The interesting part is sharing plus cancelling.</strong> Rows A and B wait for the same download. A scrolls away. The download must continue for B. When B leaves as well, it must stop. So the download cannot belong to either row.</div>''',
 sim_h='Two Rows Want the Same Photo', sim_lead='Row A scrolls away first. Predict what happens to row B.',
 sim={
  'owned':dict(label='Download belongs to A',lanes=['Row A','Row B','Download'],verdict='B lost its image because someone else scrolled.',steps=S(
   ('','A starts the download, and B waits for the same one.','ta:start','tb:wait','io:20%'),
   ('warn','A scrolls off the screen and is cancelled.','sw:cancelled','tb:wait','io:50%'),
   ('bad','The download was a child of A, so it is cancelled as well.','idle:gone','bad:no image','bad:cancelled'))),
  'shared':dict(label='Counted waiters',lanes=['Row A','Row B','Download'],verdict='The download belongs to the loader. It stops only when nobody is waiting.',steps=S(
   ('','A and B are both waiting. The count is 2.','ta:wait','tb:wait','io:2 waiting'),
   ('good','A leaves. The count is 1, so the download goes on.','sw:cancelled','tb:wait','io:1 waiting'),
   ('good','B gets its image, and it goes into the cache.','idle:gone','ta:show','ta:cached'))),
  'none':dict(label='Everybody leaves',lanes=['Row A','Row B','Download'],verdict='No data wasted on an image that nobody will see.',steps=S(
   ('','A and B are both waiting.','ta:wait','tb:wait','io:2 waiting'),
   ('','A leaves.','sw:cancelled','tb:wait','io:1 waiting'),
   ('good','B leaves too. The count is 0, so the download is cancelled.','idle:gone','sw:cancelled','sw:cancelled')))},
 compare=[
  ('Version 1: Thread + Handler','TRAP: no check before showing','''fun load(url: String, view: ImageView) = thread {
    val bitmap = decode(download(url))
    main.post { view.setImageBitmap(bitmap) }
} // the row may show another user by now''','PATTERN: tag the view, check on main','''fun load(url: String, view: ImageView) {
    view.tag = url
    thread {
        val bitmap = decode(download(url))
        main.post {
            if (view.tag == url) view.setImageBitmap(bitmap)
        }
    }
}'''),
  ('Version 2: Executor','TRAP: queue in arrival order','''// Fast scrolling: 200 rows that are gone
// are loaded before the visible ones.
val pool = Executors.newFixedThreadPool(4)''','PATTERN: cancel what scrolled away','''val old = running.put(view, null)
old?.cancel(true) // interrupts the download

val f = pool.submit { loadAndShow(url, view) }
running[view] = f
// running is used only on the main thread'''),
  ('Version 3: Coroutines','TRAP: the first row owns the download','''suspend fun load(url: String) = coroutineScope {
    inFlight.getOrPut(url) {
        async { download(url) } // child of the caller
    }.await()
}''','PATTERN: the loader owns it','''suspend fun load(url: String): Image {
    val shared = join(url) // scope.async + waiters++
    try {
        return shared.job.await()
    } finally {
        leave(url, shared) // last one out cancels
    }
}''')],
 after_compare='',
 extra=guide('SnapLoad',[
   'New Android Studio project: a <code>:snapload</code> library and a <code>:sample</code> app with a <code>LazyColumn</code> of 500 images.',
   'A fake image server with <code>MockWebServer</code>: normal, slow, 500 errors and broken images.',
   'One interface, <code>ImageLoader</code>, and one test suite that all four versions must pass.'],[
   ('Threads','Version 1, with a view tag check','Fast scrolling never shows a wrong image'),
   ('Executors','Version 2: bounded pool, cancelling, memory cache limited by bytes','200 fast rows start fewer than 20 downloads that finish'),
   ('Coroutines','Version 3: shared downloads, <code>Semaphore</code>, decoding on <code>Dispatchers.Default</code>','The practice tests pass, and the code is shorter than version 2'),
   ('Flow and Compose','Version 4: <code>Flow&lt;ImageState&gt;</code> and an <code>AsyncPhoto(url)</code> composable','Leaving the screen cancels its downloads, shown by a test'),
   ('Disk cache','Write to a temporary file, then rename. One writer per file.','Killing the app mid-write never leaves a broken image'),
   ('README','A table that compares the four versions: lines of code, bugs you hit, what was hard','A reader learns why coroutines exist')],[
   'Two rows, one URL: one download. Cancel one row, and the other still gets its image.',
   'Never more than N downloads at once, with 100 requests.',
   'A failed download is not cached, and the next request tries again.',
   'After 1,000 images, the cache is still under its limit.'],[
   'Frame timing while scrolling, with Macrobenchmark, on a named physical device.',
   'Peak memory in the Android Studio profiler: your loader compared with Coil on the same list.',
   'It is fine if Coil wins. Explaining why is worth more than beating it.']),
 labs=[
  lab('LAB 40.1 · REUSED ROWS','Never Show the Wrong Face','Implement <code>bind(view, url, download)</code>.','Set <code>view.image = null</code> at once, so that the old picture disappears. Await <code>download(url)</code>, and show it only if this view has not been bound to something else meanwhile. A failed download leaves the image empty and throws nothing.','lab_40_1_bind.js','bind',
   'async function bind(view, url, download) {\n  view.image = await download(url); // BUG: the row may be reused by now\n}',
   ['Store the wanted url on the view before you wait: view.tag = url.','After the await, compare view.tag with url.','Wrap the await in try/catch. In catch, simply return.'],
   'async function bind(view, url, download) {\n  view.tag = url;\n  view.image = null;\n  try {\n    const image = await download(url);\n    if (view.tag === url) view.image = image;\n  } catch (err) {\n    // Keep the placeholder.\n  }\n}',
   '@Composable\nfun Photo(url: String) {\n    var image by remember(url) { mutableStateOf<ImageBitmap?>(null) }\n    LaunchedEffect(url) { image = loader.load(url) } // new url cancels the old load\n    image?.let { Image(it, contentDescription = null) } ?: Placeholder()\n}',
   '''async (fn) => {
          const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
          return runTestCases([
            { name: 'Shows the image', run: async () => { const v = {}; await fn(v, 'a', async (u) => 'img-' + u); assertEq(v.image, 'img-a'); } },
            { name: 'A reused row keeps the newer image', run: async () => { const v = {}; const dl = async (u) => { await sleep(u === 'old' ? 20 : 2); return 'img-' + u; }; const a = fn(v, 'old', dl); const b = fn(v, 'new', dl); await b; assertEq(v.image, 'img-new'); await a; assertEq(v.image, 'img-new', 'The old image replaced the new one'); } },
            { name: 'Clears the old picture at once', run: async () => { const v = { image: 'img-before' }; const p = fn(v, 'a', async () => { await sleep(5); return 'x'; }); assertEq(v.image, null); await p; } },
            { name: 'A failure is quiet', run: async () => { const v = {}; await fn(v, 'a', async () => { throw new Error('404'); }); assertEq(v.image, null); } }
          ]);
        }'''),
  lab('LAB 40.2 · MEMORY','An LRU Cache With a Byte Limit','Implement <code>createLru(maxBytes)</code> with <code>get(key)</code>, <code>put(key, value, bytes)</code> and <code>size()</code>.','<code>get</code> returns the value or <code>undefined</code>, and marks it as most recently used. After a <code>put</code>, remove the least recently used entries until the total is within the limit. Replacing a key must not count its bytes twice. A <code>Map</code> remembers insertion order.','lab_40_2_lru.js','createLru',
   'function createLru(maxBytes) {\n  const map = new Map();\n  return {\n    get(key) { return map.get(key)?.value; },\n    put(key, value, bytes) { map.set(key, { value, bytes }); }, // BUG: grows for ever\n    size: () => [...map.values()].reduce((n, e) => n + e.bytes, 0)\n  };\n}',
   ['To mark an entry as recent, delete it and set it again. It moves to the end of the Map.','The least recently used key is map.keys().next().value.','In put: delete the key first, set it, then loop while size() > maxBytes and delete the first key.'],
   'function createLru(maxBytes) {\n  const map = new Map();\n  const size = () => [...map.values()].reduce((n, e) => n + e.bytes, 0);\n  return {\n    get(key) {\n      const entry = map.get(key);\n      if (!entry) return undefined;\n      map.delete(key);\n      map.set(key, entry);\n      return entry.value;\n    },\n    put(key, value, bytes) {\n      map.delete(key);\n      map.set(key, { value, bytes });\n      while (size() > maxBytes) map.delete(map.keys().next().value);\n    },\n    size\n  };\n}',
   'val maxKb = (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()\nval cache = object : LruCache<String, Bitmap>(maxKb) {\n    override fun sizeOf(key: String, b: Bitmap) = b.allocationByteCount / 1024\n}\n// android.util.LruCache is thread-safe for single calls.',
   '''async (fn) => runTestCases([
          { name: 'Stays within the limit', run: () => { const c = fn(100); for (let i = 0; i < 20; i++) c.put('k' + i, i, 30); assertEq(c.size(), 90); assertEq(c.get('k19'), 19); assertEq(c.get('k0'), undefined); } },
          { name: 'Reading keeps an entry alive', run: () => { const c = fn(60); c.put('a', 1, 30); c.put('b', 2, 30); c.get('a'); c.put('c', 3, 30); assertEq(c.get('a'), 1); assertEq(c.get('b'), undefined); } },
          { name: 'Replacing does not count twice', run: () => { const c = fn(100); c.put('a', 1, 60); c.put('a', 2, 60); assertEq(c.size(), 60); assertEq(c.get('a'), 2); } },
          { name: 'One big entry pushes out several small ones', run: () => { const c = fn(100); c.put('a', 1, 40); c.put('b', 2, 40); c.put('big', 3, 90); assertEq(c.size(), 90); assertEq(c.get('a'), undefined); } }
        ])'''),
  lab('LAB 40.3 · SHARED DOWNLOADS','The Last One Out Cancels','Implement <code>createShare(start)</code>, which returns <code>{ join(url) }</code>.','<code>start(url)</code> begins a download and returns <code>{ cancel() }</code>. <code>join(url)</code> starts it only for the first waiter, and returns a <code>leave()</code> function. When the last waiter leaves, cancel the download and forget it. Calling <code>leave()</code> twice counts once.','lab_40_3_share.js','createShare',
   'function createShare(start) {\n  return {\n    join(url) {\n      const download = start(url); // BUG: one download per row\n      return () => download.cancel();\n    }\n  };\n}',
   ['Keep a Map from url to { download, waiters }.','join: create the entry if it is missing, then do entry.waiters++.','leave: use a flag so it counts once. At zero waiters, delete the entry and call download.cancel().'],
   'function createShare(start) {\n  const active = new Map();\n  return {\n    join(url) {\n      if (!active.has(url)) active.set(url, { download: start(url), waiters: 0 });\n      const entry = active.get(url);\n      entry.waiters++;\n      let left = false;\n      return () => {\n        if (left) return;\n        left = true;\n        if (--entry.waiters === 0) {\n          active.delete(url);\n          entry.download.cancel();\n        }\n      };\n    }\n  };\n}',
   '// The same idea for a stream comes built in:\nval prices = priceSocket()\n    .shareIn(scope, SharingStarted.WhileSubscribed(), replay = 1)\n// The upstream starts with the first collector and stops after the last.',
   '''async (fn) => {
          const mk = () => { const log = []; return { log, start: (u) => { log.push('start ' + u); return { cancel: () => log.push('cancel ' + u) }; } }; };
          return runTestCases([
            { name: 'Two rows, one download', run: () => { const m = mk(); const s = fn(m.start); s.join('a'); s.join('a'); assertDeepEq(m.log, ['start a']); } },
            { name: 'It continues while someone is waiting', run: () => { const m = mk(); const s = fn(m.start); const one = s.join('a'); const two = s.join('a'); one(); assertDeepEq(m.log, ['start a']); two(); assertDeepEq(m.log, ['start a', 'cancel a']); } },
            { name: 'Leaving twice counts once', run: () => { const m = mk(); const s = fn(m.start); const one = s.join('a'); s.join('a'); one(); one(); assertDeepEq(m.log, ['start a']); } },
            { name: 'A new visit starts again', run: () => { const m = mk(); const s = fn(m.start); s.join('a')(); s.join('a'); assertDeepEq(m.log, ['start a', 'cancel a', 'start a']); } }
          ]);
        }''')],
 quizzes=[
  q('1. A list sometimes shows the wrong photo for a moment. What is the cause?','',['The cache is returning a damaged bitmap object','An older request finished after the row was reused','The images are decoded on too many threads at once','The server sends its responses in the wrong order'],1,['The photo is intact. It is just someone else\'s.','Cancel the old request when the row is reused, and check before you show.','That would make it slow, not wrong.','Order across requests is never guaranteed. The app must handle it.']),
  q('2. Why should the shared download run in the loader\'s scope and not in the first caller\'s?','',['Because a caller\'s scope can run only one coroutine','Because the loader\'s scope runs on faster threads','Because the first caller may leave before the others','Because callers cannot await a Deferred they made'],2,['A scope can run any number.','The dispatcher decides that, not the scope.','Structured concurrency would cancel the download for everyone.','They can. Ownership is the question.']),
  q('3. Which dispatcher suits decoding a JPEG into a bitmap?','',['Default, with a small limit on parallel decodes','IO, because an image is first read from a file','Main, because the bitmap is shown on the screen','Unconfined, because it avoids switching between two threads'],0,['Decoding is computation, so more decodes than cores only add memory use.','The reading is I/O. Decoding afterwards uses the CPU.','Decoding takes many milliseconds, so frames would be missed.','It would run wherever the caller is, often on main.']),
  q('4. How should you limit the memory cache?','',['By number of images, such as the last fifty','By age, such as five minutes for each image','By total bytes, as a share of the app\'s heap','By nothing, since the system will clear it'],2,['Fifty thumbnails and fifty photos differ by a hundred times.','A fast scroll can fill memory in seconds.','Bitmaps vary widely in size, so count bytes.','The system does not clear your maps. You get an OutOfMemoryError.']),
  q('5. In version 3, what cancels the network call when a row leaves the screen?','',['A timer that checks for unused rows every second','The garbage collector, once the row is unreachable','The server, when the connection becomes idle again','The row\'s coroutine, if it was the last one waiting'],3,['No polling is needed.','The collector does not cancel coroutines.','The server does not know about your rows.','Its finally block lowers the count, and zero cancels the shared job.'])])
