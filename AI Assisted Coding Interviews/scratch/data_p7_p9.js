/* Phase 7 (L25-L27 Deep Android), Phase 8 (L28-L29 AI-Free DSA), Phase 9 (L30-L32 System Design & Leveling) */
module.exports = [
  // ===================== L25 =====================
  {
    id: "lesson-25",
    num: "25",
    slug: "0025-compose-internals-stability-and-jank",
    phaseLabel: "Phase 7 · Deep Android Runtime",
    title: "Jetpack Compose Internals, Stability & Jank Audits",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Senior Android interviewers look past basic Compose syntax into the 3 rendering phases, Strong Skipping vs. @Stable, derivedStateOf scroll gating, and LazyColumn key diffing.",
    sourceHtml: `<a href="https://developer.android.com/develop/ui/compose/performance" target="_blank" rel="noopener">Android Developers: Jetpack Compose Performance &amp; Stability</a>`,
    conceptHtml: `
      <p>Every Jetpack Compose frame executes three distinct phases inside your <strong>16.6 ms (60Hz)</strong> or <strong>8.3 ms (120Hz)</strong> budget: <strong>1. Composition</strong> (<em>what</em> UI tree to build in the Slot Table), <strong>2. Layout</strong> (<em>where</em> and how big to measure/place nodes), and <strong>3. Drawing</strong> (<em>how</em> pixels render onto Canvas). Reading rapidly changing state (like scroll offset or animation alpha) inside phase 1 forces expensive recomposition every frame—whereas deferring that read into a lambda modifier (<code>Modifier.offset { IntOffset(0, scroll) }</code> or <code>Modifier.graphicsLayer { alpha = anim }</code>) jumps straight to Layout or Draw!</p>
      <p>Master the four highest-frequency 2027 Senior Compose interview probes:</p>
      <ul>
        <li><strong>Stability &amp; Strong Skipping Mode:</strong> Modern Compose enables Strong Skipping (comparing unstable parameters by instance reference <code>===</code> and stable parameters by structural <code>equals()</code>). Emitting a brand-new <code>ArrayList</code> copy on every unrelated ViewModel tick breaks <code>===</code> unless annotated <code>@Immutable</code> / using kotlinx immutable collections, or kept reference-identical when unchanged.</li>
        <li><strong><code>derivedStateOf</code> vs. <code>remember(key)</code>:</strong> Use <code>remember { derivedStateOf { listState.firstVisibleItemIndex &gt; 0 } }</code> ONLY when input changes far more frequently than output (60 scroll ticks/sec → 1 boolean flip).</li>
        <li><strong><code>LazyColumn(key = { it.id }, contentType = { it.kind })</code>:</strong> Omitting stable <code>key</code> causes positional recomposition of every visible row whenever one item is prepended at index 0, corrupting row animations and remembered state!</li>
        <li><strong>Side-Effect Hygiene:</strong> Never launch coroutines directly inside composition body; use <code>LaunchedEffect(key)</code>, clean up callbacks in <code>DisposableEffect</code>, and wrap latest lambdas inside long-lived effects with <code>rememberUpdatedState</code>.</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">FeedScreen.kt · 3 Frame-Dropping AI Compose Bugs vs. Zero-Jank Fix</span>
          <span class="badge badge-rust">Compose Jank Audit</span>
        </div>
        <pre><code><span class="tok-cmt">// AI draft: recomposes entire screen on every pixel scrolled + positional LazyColumn thrash!</span>
<span class="tok-bad">val showFab = listState.firstVisibleItemScrollOffset &gt; 200 // read directly in Composition!</span>
<span class="tok-bad">LazyColumn(state = listState) { items(posts) { PostCard(it) } } // missing stable key!</span>

<span class="tok-cmt">// Senior Android fix: derivedStateOf gates recomposition + stable key + contentType reuse</span>
<span class="tok-good">val showFab by remember { derivedStateOf { listState.firstVisibleItemIndex &gt; 0 } }</span>
<span class="tok-good">LazyColumn(state = listState) {</span>
<span class="tok-good">    items(items = posts, key = { it.id }, contentType = { it.mediaType }) { PostCard(it) }</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Why this wins L5 Android rounds:</strong> You explain <em>why</em> frame time dropped from 24 ms to 2 ms by citing Slot Table skipping, boolean emission coalescing in <code>derivedStateOf</code>, and key-based node movement.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Deferring state reads to Layout / Draw phases skips Composition completely!
@Composable
fun ParallaxHeader(scrollProvider: () -> Int) { // Pass lambda, NOT raw Int!
    Box(
        modifier = Modifier
            .offset { IntOffset(x = 0, y = scrollProvider() / 2) } // Read in Layout phase only!
            .graphicsLayer { alpha = (1f - scrollProvider() / 600f).coerceIn(0f, 1f) } // Draw phase!
    )
}`,
      java: `// Cross-stack mental model (Java immutable UI/View snapshot diffing):
// Just like DiffUtil.ItemCallback on legacy RecyclerView:
// - areItemsTheSame(old, next)  <-> LazyColumn key = { it.id }
// - areContentsTheSame(old, next) <-> @Immutable data class structural equals()`,
      python: `# Python declarative state-diff mental model (used in UI tree reconcilers & benchmark harnesses):
def diff_keyed_rows(prev_rows: list[dict], next_rows: list[dict]) -> list[str]:
    prev_by_id = {r["id"]: r for r in prev_rows}
    return [r["id"] for r in next_rows if prev_by_id.get(r["id"]) != r]`,
    },
    juniorTrap: `"I read listState.firstVisibleItemScrollOffset directly inside my screen Composable and omitted LazyColumn keys."`,
    midSay: `"I'll wrap the scroll threshold inside remember + derivedStateOf and add key = { it.id } to LazyColumn so prepending posts doesn't recompose unchanged rows."`,
    seniorSay: `"To stay within our 8.3ms 120Hz frame budget, I'll pass scroll state as a lambda provider so reads defer to Layout/Draw, gate boolean thresholds via derivedStateOf, and key LazyColumn rows by stable ID plus contentType."`,
    labs: [
      {
        id: "l25-lab-1-compose-stability",
        title: "Lab 1: Simulate Keyed LazyColumn Diffing & `derivedStateOf` Threshold Gating",
        badge: "Compose Runtime",
        badgeClass: "badge-teal",
        filename: "composeDiff.js",
        promptHtml: `<p>Implement <code>planRecomposition(prevFrame, nextFrame, thresholdPx)</code> modeling how an optimized Compose screen decides what must recompose between two frames. Both frames have <code>{ scrollPx: number, items: Array&lt;{ id: string, rev: number }&gt; }</code>:</p>
          <ul>
            <li><strong>Header FAB recomposition (<code>recomposeFab: boolean</code>):</strong> Model <code>derivedStateOf { scrollPx &gt; thresholdPx }</code>—return <code>true</code> <strong>only when the boolean threshold state flips</strong> between <code>prevFrame</code> and <code>nextFrame</code> (NOT on every pixel change!).</li>
            <li><strong>Keyed row recomposition (<code>recomposedIds: string[]</code>):</strong> Using <code>id</code> as the stable key (ignoring index shifts when an item is prepended!), return the IDs (in <code>nextFrame.items</code> order) of items that are either <strong>newly inserted</strong> or whose <code>rev</code> changed compared to <code>prevFrame.items</code>.</li>
          </ul>`,
        starterCode: `function planRecomposition(prevFrame, nextFrame, thresholdPx) {
  // Buggy positional diff + raw scroll check: recomposes FAB every pixel & every shifted index!
  const recomposeFab = prevFrame.scrollPx !== nextFrame.scrollPx;
  const recomposedIds = nextFrame.items
    .filter((item, idx) => !prevFrame.items[idx] || prevFrame.items[idx].rev !== item.rev)
    .map((item) => item.id);
  return { recomposeFab, recomposedIds };
}`,
        exportNames: ["planRecomposition"],
        hints: [
          `Compute <code>const wasAbove = prevFrame.scrollPx &gt; thresholdPx;</code> and <code>const isAbove = nextFrame.scrollPx &gt; thresholdPx;</code>; <code>recomposeFab</code> is simply <code>wasAbove !== isAbove</code>!`,
          `Index <code>prevFrame.items</code> into a <code>Map</code> mapping <code>item.id -&gt; item.rev</code>.`,
          `Filter <code>nextFrame.items</code> keeping items where <code>!prevMap.has(item.id) || prevMap.get(item.id) !== item.rev</code>.`,
        ],
        solutionNote: `Prepending 1 post at index 0 of a 50-item feed now recomposes <strong>1 row instead of all 50 rows</strong>, and scrolling from <code>300px → 340px</code> triggers <strong>zero</strong> FAB recompositions!`,
        solutionCode: `function planRecomposition(prevFrame, nextFrame, thresholdPx) {
  const wasAbove = prevFrame.scrollPx > thresholdPx;
  const isAbove = nextFrame.scrollPx > thresholdPx;
  const recomposeFab = wasAbove !== isAbove;

  const prevRevById = new Map();
  for (const item of prevFrame.items) {
    prevRevById.set(item.id, item.rev);
  }

  const recomposedIds = [];
  for (const item of nextFrame.items) {
    if (!prevRevById.has(item.id) || prevRevById.get(item.id) !== item.rev) {
      recomposedIds.push(item.id);
    }
  }

  return { recomposeFab, recomposedIds };
}`,
        tests: [
          {
            name: "Prepending a new post at index 0 only recomposes that 1 new key",
            run: ({ planRecomposition }, { assertEq }) => {
              const prev = { scrollPx: 0, items: [{ id: "p2", rev: 1 }, { id: "p1", rev: 1 }] };
              const next = { scrollPx: 0, items: [{ id: "p3", rev: 1 }, { id: "p2", rev: 1 }, { id: "p1", rev: 1 }] };
              assertEq(planRecomposition(prev, next, 100), { recomposeFab: false, recomposedIds: ["p3"] });
            },
          },
          {
            name: "derivedStateOf gates FAB recomposition until scroll crosses thresholdPx",
            run: ({ planRecomposition }, { assertEq }) => {
              const base = [{ id: "p1", rev: 1 }];
              assertEq(planRecomposition({ scrollPx: 150, items: base }, { scrollPx: 220, items: base }, 100).recomposeFab, false);
              assertEq(planRecomposition({ scrollPx: 90, items: base }, { scrollPx: 120, items: base }, 100).recomposeFab, true);
            },
          },
          {
            name: "Detects updated item rev alongside unchanged reordered siblings",
            run: ({ planRecomposition }, { assertEq }) => {
              const prev = { scrollPx: 50, items: [{ id: "a", rev: 1 }, { id: "b", rev: 2 }] };
              const next = { scrollPx: 60, items: [{ id: "b", rev: 3 }, { id: "a", rev: 1 }] };
              assertEq(planRecomposition(prev, next, 100), { recomposeFab: false, recomposedIds: ["b"] });
            },
          },
        ],
      },
    ],
    quizzes: [
      {
        id: "l25-q1",
        tag: "Compose 3 Phases",
        prompt: "Why does `Modifier.offset { IntOffset(0, scrollProvider()) }` outperform `Modifier.offset(y = scrollDp)` during fast scrolling?",
        correctIndex: 1,
        summary: "The lambda overload defers reading scroll state until the Layout phase, skipping Composition.",
        options: [
          { text: "Lambda modifiers move text rendering onto cloud servers", why: "All Compose phases execute locally on device; phase deferral is the optimization." },
          { text: "Deferring state read to Layout skips full Composition", why: "Compose skips rebuilding the UI tree in phase 1 and only re-places the node in phase 2." },
          { text: "Dp offsets crash whenever scroll values turn positive", why: "Non-lambda `offset(y = dp)` is valid API but reads state eagerly during Composition." },
          { text: "IntOffset turns off Android frame pacing checks entirely", why: "Choreographer still drives vsync normally; each frame just finishes much faster." },
        ],
      },
      {
        id: "l25-q2",
        tag: "derivedStateOf",
        prompt: "When is `remember { derivedStateOf { ... } }` the right tool inside a Jetpack Compose screen?",
        correctIndex: 2,
        summary: "Use `derivedStateOf` when high-frequency state inputs map to a low-frequency derived output.",
        options: [
          { text: "Persisting user auth tokens across system process death", why: "`derivedStateOf` is in-memory only; secure token storage belongs in DataStore + Tink." },
          { text: "Concatenating two static strings that change together equally", why: "When inputs and outputs change at the exact same rate, `derivedStateOf` adds unnecessary overhead." },
          { text: "High-frequency scroll ticks producing a rare boolean flip", why: "Coalesces dozens of pixel updates per second into a single recomposition when the boolean changes." },
          { text: "Executing blocking SQLite writes on the main thread", why: "`derivedStateOf` blocks must be fast, pure calculations with zero blocking disk I/O." },
        ],
      },
      {
        id: "l25-q3",
        tag: "Side-Effect Safety",
        prompt: "A `LaunchedEffect(Unit)` observes location updates forever and invokes an `onLocation: (Loc) -> Unit` lambda prop. What prevents calling a stale lambda?",
        correctIndex: 0,
        summary: "`rememberUpdatedState(onLocation)` updates the captured reference without restarting `LaunchedEffect(Unit)`.",
        options: [
          { text: "Wrap callback with rememberUpdatedState inside the composable", why: "Keeps the long-running effect alive while always reading the latest lambda reference." },
          { text: "Launch GlobalScope coroutines directly inside composition body", why: "Spawns leaked uncontrolled coroutines on every single recomposition!" },
          { text: "Block main Compose thread using synchronous runBlocking", why: "Freezes frame rendering and triggers a 5-second Android ANR crash." },
          { text: "Store callback lambdas inside static companion variables", why: "Leaks Activity/Composable references across lifecycles and breaks multi-instance screens." },
        ],
      },
      {
        id: "l25-q4",
        tag: "State Survival",
        prompt: "What distinguishes `rememberSaveable` from plain `remember` in Jetpack Compose?",
        correctIndex: 3,
        summary: "`rememberSaveable` serializes small UI state into the Android `Bundle` to survive rotation and process death.",
        options: [
          { text: "Plain remember encrypts large bitmaps inside Keystore hardware", why: "Neither API encrypts data or stores large bitmaps safely." },
          { text: "rememberSaveable ignores the shared Android Binder buffer limit", why: "`rememberSaveable` writes into `SavedStateRegistry` (`Bundle`), so it MUST respect the 1MB Binder limit!" },
          { text: "Plain remember survives both rotation and process death", why: "Plain `remember` loses state on Activity recreation (rotation) AND process death." },
          { text: "rememberSaveable restores small state across rotation and death", why: "Persists Bundle-compatible primitives/Parcelables across configuration changes and background process kills." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Strong Skipping Nuance", q: `"With Strong Skipping Mode enabled by default in Kotlin 2.x Compose, why can creating a new unstable list instance on every ViewModel tick still cause unnecessary work?"` },
      { title: "Probe 2 · Measuring Jank", q: `"In production or pre-release CI, how do Macrobenchmark + FrameTimingMetric and Baseline Profiles prove you actually eliminated Compose jank?"` },
    ],
  },

  // ===================== L26 =====================
  {
    id: "lesson-26",
    num: "26",
    slug: "0026-kotlin-coroutines-structured-concurrency-flows",
    phaseLabel: "Phase 7 · Deep Android Runtime",
    title: "Kotlin Coroutines, Structured Concurrency & Flow Architecture",
    levelLabel: "Senior L5 Focus",
    lead: "Conquer the concurrency traps that trip up 80% of Android candidates: SupervisorJob blast radius, WhileSubscribed(5_000), flatMapLatest search cancellation, and Mutex single-flight.",
    sourceHtml: `<a href="https://developer.android.com/kotlin/coroutines/coroutines-best-practices" target="_blank" rel="noopener">Android Developers: Kotlin Coroutines Best Practices</a>`,
    conceptHtml: `
      <p>At the Senior L5 Android bar, knowing <code>viewModelScope.launch</code> is table stakes. Interviewers probe four subtle asynchronous failure modes where AI-generated coroutine code regularly leaks work, drops UI events, or DDoSes your own backend:</p>
      <ul>
        <li><strong><code>Job</code> vs. <code>SupervisorJob</code> &amp; <code>async</code> Traps:</strong> In a regular <code>coroutineScope</code>, one failing child cancels all siblings and the parent. <code>viewModelScope</code> uses a <code>SupervisorJob</code> at the root so independent <code>launch</code> failures don't kill future ViewModel launches—<em>warning:</em> passing <code>SupervisorJob()</code> directly into <code>withContext(SupervisorJob())</code> does NOT isolate children properly; use <code>supervisorScope { ... }</code>!</li>
        <li><strong><code>stateIn(..., SharingStarted.WhileSubscribed(5_000), initial)</code> + <code>collectAsStateWithLifecycle()</code>:</strong> Stops expensive upstream GPS/Room/WebSocket flows 5 seconds after the UI goes to background, yet keeps them alive across a ~300 ms screen rotation!</li>
        <li><strong><code>flatMapLatest</code> Search Races:</strong> Typing <code>"ko"</code> then <code>"kotlin"</code> can resolve out of order on cellular networks (slow <code>"ko"</code> response overwriting newer <code>"kotlin"</code> UI!). <code>flatMapLatest</code> cancels the stale in-flight query automatically.</li>
        <li><strong>Single-Flight <code>Mutex</code> Token Refresh:</strong> When 5 parallel Retrofit calls fail with <code>401 Unauthorized</code> simultaneously, guarding token refresh behind a <code>Mutex</code> (double-checking whether the token already rotated after acquiring the lock!) prevents 4 redundant OAuth refresh races.</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">AuthRefresher.kt · 5x Parallel 401 Refresh Stampede vs. Double-Checked Mutex Single-Flight</span>
          <span class="badge badge-plum">Concurrency Audit</span>
        </div>
        <pre><code><span class="tok-cmt">// Buggy AI interceptor: 5 concurrent 401s fire 5 refresh calls; 4 fail with invalid_grant &amp; log user out!</span>
<span class="tok-bad">suspend fun refreshToken(failedToken: String): String = authApi.rotateRefreshToken()</span>

<span class="tok-cmt">// Senior single-flight Mutex: callers 2..5 reuse the fresh token rotated by caller 1!</span>
<span class="tok-good">private val mutex = kotlinx.coroutines.sync.Mutex()</span>
<span class="tok-good">suspend fun refreshIfStale(failedToken: String): String = mutex.withLock {</span>
<span class="tok-good">    val current = tokenStore.readAccessToken()</span>
<span class="tok-good">    if (current != null &amp;&amp; current != failedToken) return@withLock current // already refreshed!</span>
<span class="tok-good">    authApi.rotateRefreshToken().also { tokenStore.writeAccessToken(it) }</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Real-world mobile incident classic:</strong> With rotating OAuth refresh tokens, a parallel unguarded refresh invalidates the refresh token on the second request and forces a false logout across thousands of users!
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Android ViewModel: debounced flatMapLatest search + lifecycle-safe WhileSubscribed(5_000)
class SearchViewModel(private val repo: SearchRepository) : ViewModel() {
    private val query = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    val results: StateFlow<SearchUiState> = query
        .debounce(250)
        .distinctUntilChanged()
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(SearchUiState.Idle)
            else flow { emit(SearchUiState.Loaded(repo.search(q))) }
                .catch { e -> if (e is CancellationException) throw e else emit(SearchUiState.Error) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState.Idle)
}`,
      java: `// Java Backend equivalent: single-flight token/cache loader via ConcurrentHashMap + CompletableFuture
private final ConcurrentHashMap<String, CompletableFuture<String>> inFlight = new ConcurrentHashMap<>();

public CompletableFuture<String> fetchSingleFlight(String key, Supplier<CompletableFuture<String>> loader) {
    return inFlight.computeIfAbsent(key, k ->
        loader.get().whenComplete((res, err) -> inFlight.remove(k))
    );
}`,
      python: `# Python asyncio single-flight lock preventing duplicate concurrent token refreshes
import asyncio

class TokenRefresher:
    def __init__(self, store, api):
        self._lock = asyncio.Lock()
        self._store, self._api = store, api

    async def refresh_if_stale(self, failed_token: str) -> str:
        async with self._lock:
            curr = self._store.current_token
            if curr and curr != failed_token:
                return curr
            fresh = await self._api.rotate()
            self._store.current_token = fresh
            return fresh`,
    },
    juniorTrap: `"I launched a new coroutine on every keystroke without cancelling the previous search, so slow old responses overwrote new results."`,
    midSay: `"I'll use flatMapLatest for search so typing a new character cancels the previous network call, and collect with collectAsStateWithLifecycle."`,
    seniorSay: `"I combine flatMapLatest for latest-wins cancellation, WhileSubscribed(5_000) to survive rotation while releasing background sensors, and a double-checked Mutex for single-flight OAuth token rotation."`,
    labs: [
      {
        id: "l26-lab-1-singleflight-latest",
        title: "Lab 1: Latest-Wins Search Race Controller & Single-Flight Coalescer",
        badge: "Async Races",
        badgeClass: "badge-plum",
        filename: "latestTracker.js",
        promptHtml: `<p>Implement <code>createLatestSearchTracker()</code> modeling <code>flatMapLatest</code> + duplicate-query coalescing across out-of-order network responses:</p>
          <ul>
            <li><code>startQuery(rawQuery)</code>: normalize via <code>rawQuery.trim()</code>. If the normalized query equals the <strong>currently in-flight</strong> normalized query, coalesce and return the <strong>same active <code>requestId</code></strong> instead of issuing a new sequence ID! Otherwise increment sequence ID (starting at <code>1</code>), mark it active, and return <code>requestId</code>.</li>
            <li><code>deliverResponse(requestId, items)</code>: if <code>requestId</code> matches the latest active sequence ID, update stored results to a shallow copy <code>[...items]</code>, clear in-flight query marker so a future refresh can run, and return <code>{ applied: true, results }</code>. If <code>requestId</code> is stale/unknown, ignore it without overwriting newer results and return <code>{ applied: false, results: currentResults }</code>!</li>
            <li><code>getResults()</code>: returns a shallow copy of current applied results (initially <code>[]</code>).</li>
          </ul>`,
        starterCode: `function createLatestSearchTracker() {
  // Buggy naive controller: lets slow out-of-order responses overwrite newer queries!
  let nextId = 0;
  let results = [];
  return {
    startQuery(rawQuery) { return ++nextId; },
    deliverResponse(requestId, items) {
      results = items;
      return { applied: true, results };
    },
    getResults() { return results; }
  };
}`,
        exportNames: ["createLatestSearchTracker"],
        hints: [
          `Track <code>let latestId = 0;</code>, <code>let inFlightQuery = null;</code>, and <code>let results = [];</code>.`,
          `In <code>startQuery(rawQuery)</code>: normalize <code>const q = String(rawQuery || "").trim();</code>. If <code>inFlightQuery === q &amp;&amp; latestId &gt; 0</code>, return <code>latestId</code>. Otherwise set <code>inFlightQuery = q; return ++latestId;</code>.`,
          `In <code>deliverResponse(requestId, items)</code>: only apply when <code>requestId === latestId &amp;&amp; inFlightQuery !== null</code>; when applied, set <code>inFlightQuery = null</code> and copy <code>results = [...items]</code>.`,
        ],
        solutionNote: `Monotonic sequence tokens + in-flight key matching give deterministic testability for both out-of-order response rejection and duplicate-tap single-flight coalescing.`,
        solutionCode: `function createLatestSearchTracker() {
  let latestId = 0;
  let inFlightQuery = null;
  let results = [];

  function startQuery(rawQuery) {
    const norm = String(rawQuery || "").trim();
    if (inFlightQuery !== null && inFlightQuery === norm) {
      return latestId;
    }
    inFlightQuery = norm;
    latestId += 1;
    return latestId;
  }

  function deliverResponse(requestId, items) {
    if (requestId !== latestId || inFlightQuery === null) {
      return { applied: false, results: [...results] };
    }
    inFlightQuery = null;
    results = [...items];
    return { applied: true, results: [...results] };
  }

  function getResults() {
    return [...results];
  }

  return { startQuery, deliverResponse, getResults };
}`,
        tests: [
          {
            name: "Discards stale out-of-order response arriving after newer query",
            run: ({ createLatestSearchTracker }, { assertEq }) => {
              const t = createLatestSearchTracker();
              const id1 = t.startQuery("ko");
              const id2 = t.startQuery("kotlin");
              assertEq(t.deliverResponse(id2, ["Kotlin Coroutines"]).applied, true);
              const stale = t.deliverResponse(id1, ["Koala"]);
              assertEq(stale.applied, false);
              assertEq(t.getResults(), ["Kotlin Coroutines"]);
            },
          },
          {
            name: "Coalesces duplicate in-flight normalized queries into single requestId",
            run: ({ createLatestSearchTracker }, { assertEq }) => {
              const t = createLatestSearchTracker();
              const idA = t.startQuery(" compose ");
              const idB = t.startQuery("compose");
              assertEq(idA, idB);
              assertEq(t.deliverResponse(idA, ["SlotTable"]).applied, true);
              // Second duplicate delivery for already-finished requestId is safely ignored
              assertEq(t.deliverResponse(idA, ["Stale"]).applied, false);
              assertEq(t.getResults(), ["SlotTable"]);
            },
          },
          {
            name: "Allows re-querying same term after previous in-flight request completes",
            run: ({ createLatestSearchTracker }, { assertEq }) => {
              const t = createLatestSearchTracker();
              const id1 = t.startQuery("room");
              t.deliverResponse(id1, ["v1"]);
              const id2 = t.startQuery("room");
              assertEq(id2 > id1, true);
              assertEq(t.deliverResponse(id2, ["v2"]).results, ["v2"]);
            },
          },
        ],
      },
    ],
    quizzes: [
      {
        id: "l26-q1",
        tag: "Lifecycle Flows",
        prompt: "Why does `SharingStarted.WhileSubscribed(5_000)` pass a 5-second stop timeout in Android ViewModels?",
        correctIndex: 2,
        summary: "Survives ~300ms configuration changes without restarting upstream flows while stopping work when truly backgrounded.",
        options: [
          { text: "Android kills every coroutine running past five seconds", why: "Coroutines in `viewModelScope` can run as long as the ViewModel lives." },
          { text: "Room databases lock tables for five seconds initially", why: "Room has no 5-second startup table lock." },
          { text: "Keeps state across rotation while stopping background flows", why: "Activity recreation finishes well inside 5s (keeping upstream warm), whereas pressing Home stops GPS/DB listeners after 5s." },
          { text: "Delays initial UI rendering by five full seconds", why: "`WhileSubscribed` starts upstream collection immediately on the first subscriber!" },
        ],
      },
      {
        id: "l26-q2",
        tag: "SupervisorJob Trap",
        prompt: "Inside a repository suspend function, two parallel child fetches must run where child A failing must NOT cancel child B. Which scope works?",
        correctIndex: 0,
        summary: "`supervisorScope { ... }` isolates child failures; `coroutineScope` cancels all siblings on the first failure.",
        options: [
          { text: "Use supervisorScope and wrap each async await cleanly", why: "`supervisorScope` installs a SupervisorJob for direct children so B finishes even if A fails." },
          { text: "Use standard coroutineScope with default parent Job rules", why: "In `coroutineScope`, any uncaught child exception immediately cancels sibling B and rethrows." },
          { text: "Pass a SupervisorJob instance directly into withContext call", why: "Classic Kotlin trap: `withContext(SupervisorJob())` makes the new job a parent of one block, NOT a supervisor between children!" },
          { text: "Catch every Throwable and ignore coroutine cancellation errors", why: "Swallowing `CancellationException` breaks structured cancellation across callers." },
        ],
      },
      {
        id: "l26-q3",
        tag: "One-Shot UI Events",
        prompt: "Why can emitting a navigation or payment-confirmed event into `MutableSharedFlow(replay = 0)` lose events on Android?",
        correctIndex: 1,
        summary: "With `replay = 0` and lifecycle-stopped UI collection, events emitted while backgrounded have zero subscribers and vanish!",
        options: [
          { text: "SharedFlow crashes when zero UI collectors are attached", why: "`SharedFlow` does not crash with zero subscribers—it silently drops `replay = 0` emissions!" },
          { text: "Events emitted while UI is backgrounded get dropped", why: "When `collectAsStateWithLifecycle` pauses on `ON_STOP`, `replay = 0` drops the emission; prefer state + `onEventConsumed(id)` or buffered Channel." },
          { text: "SharedFlow blocks the main thread permanently on emit", why: "`emit` only suspends on buffer overflow when subscribers exist." },
          { text: "Kotlin blocks collecting any SharedFlow inside Compose code", why: "`SharedFlow` can be collected inside `LaunchedEffect`, though dropped background events remain a hazard." },
        ],
      },
      {
        id: "l26-q4",
        tag: "Mutex vs synchronized",
        prompt: "Why do Kotlin Coroutines prefer `kotlinx.coroutines.sync.Mutex.withLock` over JVM `synchronized` around a `suspend` network call?",
        correctIndex: 3,
        summary: "`Mutex` suspends waiting coroutines without pinning OS carrier threads.",
        options: [
          { text: "Mutex encrypts memory contents inside Android Keystore hardware", why: "`Mutex` is an asynchronous mutual-exclusion lock, not an encryption API." },
          { text: "JVM synchronized deletes local variables after suspension points", why: "Kotlin actually forbids or warns against `suspend` calls inside `synchronized` because carrier threads block!" },
          { text: "Mutex runs network requests twice for extra reliability", why: "`Mutex` serializes critical sections; it never duplicates network calls." },
          { text: "Mutex suspends coroutines cleanly without blocking carrier threads", why: "Frees the underlying thread pool (including `Dispatchers.Main` or `IO`) while waiting on the lock." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · CoroutineExceptionHandler Trap", q: `"Why does installing a CoroutineExceptionHandler on a child ` + "`async { ... }`" + ` block fail to prevent a crash, and where does it actually work?"` },
      { title: "Probe 2 · Testing Virtual Time", q: `"In JUnit with kotlinx-coroutines-test, how does ` + "`runTest`" + ` test a 250ms search debounce in <5ms of real wall-clock time?"` },
    ],
  },

  // ===================== L27 =====================
  {
    id: "lesson-27",
    num: "27",
    slug: "0027-android-process-death-memory-binder-2027",
    phaseLabel: "Phase 7 · Deep Android Runtime",
    title: "Process Death, Memory/ANRs, Binder IPC & 2027 Android Stack",
    levelLabel: "Senior L5 Focus",
    lead: "Bridge the #1 Junior-to-Senior Android knowledge gap: surviving background OS process death within the 1MB Binder limit, downsampling bitmaps, and 2027 On-Device AI / KMP seams.",
    sourceHtml: `<a href="https://developer.android.com/topic/libraries/architecture/saving-states" target="_blank" rel="noopener">Android Developers: Saving UI States &amp; Process Death</a>`,
    stageGateNote: `Stage Gate: You're now ready for <a href="../mocks/m02-android-senior-sync-engine.html">Mock M02 (Senior Android Sync Engine)</a>!`,
    conceptHtml: `
      <p>Junior Android developers often confuse <strong>configuration changes</strong> (screen rotation, where <code>ViewModel</code> stays alive in RAM) with <strong>system-initiated Process Death</strong> (user opens Camera while your app is backgrounded, OS reclaims your entire Linux process, and tapping Recents recreates your Activity + a <em>brand-new empty ViewModel</em>!). Mastering how state, memory, and 2027 device capabilities interact is pure L5 gold:</p>
      <ul>
        <li><strong>Process Death &amp; The 1 MB Binder IPC Limit:</strong> Persist <em>only</em> tiny navigation/filter IDs (<code>selectedOrderId</code>, <code>searchQuery</code>, &lt;50 KB total) in <code>SavedStateHandle</code>, then re-hydrate full records from <strong>Room SSOT</strong>. Stuffing full feed lists into <code>SavedStateHandle</code> or <code>Intent</code> extras overflows the shared 1 MB Binder transaction buffer and crashes with <code>TransactionTooLargeException</code>!</li>
        <li><strong>Bitmap OOMs &amp; ANR Prevention:</strong> A single 4000×3000 <code>ARGB_8888</code> photo occupies <code>4000 × 3000 × 4 ≈ 48 MB</code> of heap! Always decode bounds first (<code>inJustDecodeBounds = true</code>) and downsample by powers of two (<code>inSampleSize</code>). Keep main-thread work under 16ms and never call synchronous <code>.commit()</code> or unbuffered disk reads on <code>Dispatchers.Main</code> (<code>5s</code> stall = ANR).</li>
        <li><strong>2027 Android Modern Stack (DataStore+Tink, KMP &amp; On-Device AI):</strong> Store secrets in <code>DataStore + Tink AeadSerializer</code> (never deprecated <code>EncryptedSharedPreferences</code>); keep domain/sync modules pure Kotlin for **Kotlin Multiplatform (KMP)** reuse; and wrap **On-Device AI** (AICore / Gemini Nano / LiteRT) behind a capability + thermal/battery check with automatic cloud fallback!</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">DetailViewModel.kt · Binder 1MB Crash &amp; Unchecked On-Device AI vs. 2027 Senior Pattern</span>
          <span class="badge badge-rust">Runtime &amp; 2027 Stack</span>
        </div>
        <pre><code><span class="tok-cmt">// Junior trap: stuffs 800KB serialized list into SavedStateHandle -&gt; TransactionTooLargeException!</span>
<span class="tok-bad">savedState["cached_feed_json"] = Json.encodeToString(fullFeedList)</span>

<span class="tok-cmt">// Senior pattern: save tiny ID in SavedStateHandle + stream heavy record from Room SSOT</span>
<span class="tok-good">val selectedId: StateFlow&lt;String?&gt; = savedState.getStateFlow("selected_id", null)</span>
<span class="tok-good">val detail = selectedId.filterNotNull().flatMapLatest { id -&gt; roomDao.observeById(id) }</span></code></pre>
        <div class="code-caption">
          <strong>2027 On-Device AI bonus signal:</strong> If summarizing that record with Gemini Nano / LiteRT, check <code>deviceCapability.isAvailable() &amp;&amp; !powerManager.isThermalThrottled()</code> off the main thread and fall back cleanly to your cloud endpoint on unsupported low-RAM devices!
        </div>
      </div>`,
    langTabs: {
      kotlin: `// 1. Power-of-two Bitmap downsampling (Android standard interview implementation)
fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
    var inSampleSize = 1
    if (srcH > reqH || srcW > reqW) {
        val halfH = srcH / 2
        val halfW = srcW / 2
        while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}

// 2. 2027 On-Device AI + Cloud Fallback Seam (KMP-friendly pure Kotlin interface)
suspend fun summarizeReceipt(text: String, localModel: LocalGenAi, cloudApi: CloudGenAi, thermalHigh: Boolean): String =
    if (!thermalHigh && localModel.isSupported()) localModel.generate(text) else cloudApi.generate(text)`,
      java: `// Java / Android framework boundary: Binder IPC parcels share ~1 MB per process!
// Keep Intent extras and SavedState bundles under ~50 KB of primitive IDs/cursors;
// pass large blobs via Room/SQLite IDs or ContentProvider / FileProvider URIs.`,
      python: `# Python backend partner endpoint supporting low-end Android fallback & payload budgets:
def summarize_fallback_endpoint(payload: dict) -> dict:
    text = payload.get("text", "")[:8000]  # Bound token/memory budget at API boundary
    return {"summary": run_cloud_summary(text), "engine": "cloud_fallback"}`,
    },
    juniorTrap: `"I assumed ViewModel survives everything—until background process death wiped user filter state, and putting the whole list in Bundle threw TransactionTooLargeException."`,
    midSay: `"ViewModel survives rotation, not system process death—so I store filter IDs in SavedStateHandle and reload the list from Room."`,
    seniorSay: `"Because the 1MB Binder buffer is shared across all active IPC transactions in the process, I cap SavedStateHandle to lightweight keys (<50KB), re-hydrate entities from Room SSOT, downsample bitmaps by power-of-2 inSampleSize, and guard on-device LiteRT/Gemini Nano behind thermal/capability fallbacks."`,
    labs: [
      {
        id: "l27-lab-1-binder-and-downsample",
        title: "Lab 1: Bitmap Power-of-2 Downsampler & Binder-Safe SavedState Extractor",
        badge: "Android Memory & IPC",
        badgeClass: "badge-plum",
        filename: "androidMemory.js",
        promptHtml: `<p>Implement two core Android runtime guards tested in Google/Meta/Uber mobile rounds:</p>
          <ul>
            <li><code>computeInSampleSize(srcW, srcH, reqW, reqH)</code>: validate all 4 dimensions are positive integers (else throw <code>"invalid"</code>). Start at <code>inSampleSize = 1</code>; if <code>srcH &gt; reqH || srcW &gt; reqW</code>, double <code>inSampleSize *= 2</code> while <code>Math.floor(srcH / 2 / inSampleSize) &gt;= reqH &amp;&amp; Math.floor(srcW / 2 / inSampleSize) &gt;= reqW</code>.</li>
            <li><code>buildSafeSavedState(uiState, maxBytes = 4096)</code>: extract <strong>only</strong> survival keys <code>{ selectedId: uiState.selectedId ?? null, query: String(uiState.query ?? ""), scrollAnchorId: uiState.scrollAnchorId ?? null }</code> (stripping heavy <code>items</code>/<code>bitmaps</code>!). If <code>JSON.stringify(snapshot).length &gt; maxBytes</code>, throw an <code>Error</code> mentioning <code>"binder_budget_exceeded"</code>; otherwise return <code>snapshot</code>.</li>
          </ul>`,
        starterCode: `function computeInSampleSize(srcW, srcH, reqW, reqH) {
  return 1; // BUG: decodes full 48MB 4000x3000 bitmap for a 200x200 thumbnail!
}

function buildSafeSavedState(uiState, maxBytes = 4096) {
  return uiState; // BUG: dumps entire cached feed list into SavedState Bundle!
}`,
        exportNames: ["computeInSampleSize", "buildSafeSavedState"],
        hints: [
          `In <code>computeInSampleSize</code>, check <code>[srcW, srcH, reqW, reqH].every((n) =&gt; Number.isSafeInteger(n) &amp;&amp; n &gt; 0)</code> first.`,
          `Compute <code>halfH = Math.floor(srcH / 2)</code> and <code>halfW = Math.floor(srcW / 2)</code>, then loop <code>while (Math.floor(halfH / sample) &gt;= reqH &amp;&amp; Math.floor(halfW / sample) &gt;= reqW) sample *= 2;</code>.`,
          `In <code>buildSafeSavedState</code>, construct a fresh 3-key object and check <code>JSON.stringify(snap).length &gt; maxBytes</code>.`,
        ],
        solutionNote: `Downsampling a 4000×3000 photo for a 200×200 thumbnail picks <code>inSampleSize = 16</code>, slashing RAM from <strong>48 MB down to 187 KB</strong> (a 256× memory reduction)!`,
        solutionCode: `function computeInSampleSize(srcW, srcH, reqW, reqH) {
  if (![srcW, srcH, reqW, reqH].every((n) => Number.isSafeInteger(n) && n > 0)) {
    throw new Error("Invalid bitmap dimensions");
  }
  let sample = 1;
  if (srcH > reqH || srcW > reqW) {
    const halfH = Math.floor(srcH / 2);
    const halfW = Math.floor(srcW / 2);
    while (Math.floor(halfH / sample) >= reqH && Math.floor(halfW / sample) >= reqW) {
      sample *= 2;
    }
  }
  return sample;
}

function buildSafeSavedState(uiState, maxBytes = 4096) {
  if (!uiState || typeof uiState !== "object") {
    throw new Error("Invalid uiState");
  }
  const snapshot = {
    selectedId: uiState.selectedId ?? null,
    query: String(uiState.query ?? ""),
    scrollAnchorId: uiState.scrollAnchorId ?? null,
  };
  if (JSON.stringify(snapshot).length > maxBytes) {
    throw new Error("SavedState binder_budget_exceeded");
  }
  return snapshot;
}`,
        tests: [
          {
            name: "Computes largest power-of-2 inSampleSize keeping dimensions >= target",
            run: ({ computeInSampleSize }, { assertEq }) => {
              assertEq(computeInSampleSize(4000, 3000, 200, 200), 8); // 3000/2=1500; 1500/8=187 < 200 -> stops at 8 (375 >= 200)!
              assertEq(computeInSampleSize(4000, 4000, 200, 200), 16);
              assertEq(computeInSampleSize(150, 150, 200, 200), 1);
            },
          },
          {
            name: "Strips heavy items list from SavedState and enforces Binder byte budget",
            run: ({ buildSafeSavedState }, { assertEq, assertThrows }) => {
              const heavy = {
                selectedId: "post_9",
                query: "kotlin",
                scrollAnchorId: "post_2",
                items: Array.from({ length: 500 }, (_, i) => ({ id: "p" + i, body: "x".repeat(400) })),
              };
              assertEq(buildSafeSavedState(heavy, 512), {
                selectedId: "post_9",
                query: "kotlin",
                scrollAnchorId: "post_2",
              });
              assertThrows(
                () => buildSafeSavedState({ selectedId: "1", query: "q".repeat(300) }, 100),
                "binder_budget_exceeded"
              );
            },
          },
          {
            name: "Rejects zero or negative image dimensions",
            run: ({ computeInSampleSize }, { assertThrows }) => {
              assertThrows(() => computeInSampleSize(0, 100, 50, 50), "invalid");
              assertThrows(() => computeInSampleSize(100, 100, -10, 50), "invalid");
            },
          },
        ],
      },
    ],
    quizzes: [
      {
        id: "l27-q1",
        tag: "Process Death",
        prompt: "A user backgrounds your Android app to shoot photos; Android kills your process for RAM. When the user returns from Recents, what survives?",
        correctIndex: 1,
        summary: "`ViewModel` RAM is wiped on process death; `SavedStateHandle` Bundle keys and Room disk tables survive!",
        options: [
          { text: "In-memory ViewModel fields survive without any disk storage", why: "The entire Linux process heap died; a fresh ViewModel instance is created on restore." },
          { text: "SavedStateHandle keys and Room SQLite records survive cleanly", why: "OS restores the SavedState Bundle (<1MB) and your app re-queries Room SSOT using restored IDs." },
          { text: "Active WebSocket connections stay open inside dead processes", why: "All sockets and threads die immediately when the OS reclaims the process." },
          { text: "Plain Compose remember values survive across process kills", why: "Only `rememberSaveable` (backed by SavedState Bundle), not plain `remember`, survives process death." },
        ],
      },
      {
        id: "l27-q2",
        tag: "Binder 1MB Limit",
        prompt: "What triggers `TransactionTooLargeException` during Activity pause or navigation on Android?",
        correctIndex: 0,
        summary: "Serializing oversized lists/bitmaps into `Intent` extras or `SavedStateHandle` overflows the 1MB shared Binder buffer.",
        options: [
          { text: "Stuffing large payloads into Intent or SavedState bundles", why: "All active IPC calls in the process share ~1MB of Binder kernel buffer; pass IDs and load from Room!" },
          { text: "Storing ten thousand rows inside a Room table", why: "Room stores data on flash disk with SQLite cursors, well outside Binder IPC bundles." },
          { text: "Streaming large files over OkHttp on background threads", why: "Socket streams write directly to memory/disk buffers without crossing Android Binder IPC." },
          { text: "Running JUnit tests on a local development laptop", why: "`TransactionTooLargeException` is an Android OS Binder kernel buffer exception." },
        ],
      },
      {
        id: "l27-q3",
        tag: "ANR Root Causes",
        prompt: "Which operation inside an Android `ViewModel` or `Activity` risks triggering a 5-second user-visible ANR dialog?",
        correctIndex: 2,
        summary: "Blocking `Dispatchers.Main` on disk locks, `runBlocking`, or synchronous IPC stalls input event dispatch.",
        options: [
          { text: "Querying local Room tables via suspend IO functions", why: "Room suspend queries switch off the main thread safely without blocking frame/input dispatch." },
          { text: "Reading cached immutable values from a StateFlow property", why: "`StateFlow.value` is a non-blocking `O(1)` volatile memory read." },
          { text: "Calling runBlocking or synchronous disk commits on Main", why: "Stalls the UI Looper so touch/key events cannot dispatch within Android's 5-second ANR threshold." },
          { text: "Queueing deferred sync work via WorkManager network rules", why: "`WorkManager` enqueues asynchronously and runs work off the main thread." },
        ],
      },
      {
        id: "l27-q4",
        tag: "2027 On-Device AI",
        prompt: "When integrating on-device Gemini Nano or LiteRT summarization in a 2027 Android app, what architectural seam demonstrates Senior judgment?",
        correctIndex: 3,
        summary: "Check device AICore/RAM capability and thermal state off-main-thread, with a seamless cloud/graceful fallback.",
        options: [
          { text: "Bundle a huge four-gigabyte model inside base APKs", why: "Bloats Play Store install size past limits and crashes 4GB-RAM budget phones immediately." },
          { text: "Execute token generation synchronously on the UI thread", why: "Multi-second LLM inference on `Main` guarantees immediate frame freezes and ANRs." },
          { text: "Assume every Android phone supports NPU inference identically", why: "Device fragmentation (RAM, NPU/AICore availability, thermal throttling) requires runtime capability checks." },
          { text: "Guard capability and thermals with off-main cloud fallback", why: "Delivers low-latency private edge inference on capable flagships while keeping budget/throttled devices reliable." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Testing Process Death Locally", q: `"How do you reproduce and verify Android background process death on an emulator in 10 seconds without waiting for natural RAM pressure?"` },
      { title: "Probe 2 · Kotlin Multiplatform (KMP) Boundary", q: `"If your company shares LedgerFlow's sync & domain layer with iOS via KMP, which dependencies stay in commonMain vs. androidMain?"` },
    ],
  },

  // ===================== L28 =====================
  {
    id: "lesson-28",
    num: "28",
    slug: "0028-ai-free-dsa-sliding-window-monotonic-bsearch",
    phaseLabel: "Phase 8 · AI-Free Hybrid DSA",
    title: "AI-Free Cold Fluency I: Sliding Window, Monotonic Stack & Binary Search on Answer",
    levelLabel: "Mid L4 + Senior L5",
    timeLabel: "35–45 min",
    lead: "Meta, Google, Uber, Apple, and Anthropic still include strict AI-free coding rounds. Drill the 3 highest-ROI array/search templates cold in Kotlin, Java, and Python.",
    sourceHtml: `<a href="../reference/company-matrix.html">Company Matrix: AI-Free Hybrid Rounds</a>`,
    conceptHtml: `
      <p>When the interviewer turns AI off for 45 minutes, you cannot afford to reinvent loop bounds from scratch—one off-by-one infinite loop costs 15 minutes. Memorize and rehearse **three invariant-driven templates** that solve dozens of FAANG Medium/Hard problems cleanly:</p>
      <ol>
        <li><strong>Variable Sliding Window (<code>O(n)</code>):</strong> Advance <code>right</code> every step adding to window state; use <code>while (windowInvalid)</code> to advance <code>left</code> and subtract; update answer once valid. Each index enters and leaves at most once (<code>2n</code> ops)!</li>
        <li><strong>Monotonic Deque / Stack (<code>O(n)</code>):</strong> Maintain indices in increasing/decreasing value order using Kotlin/Java <code>ArrayDeque</code> or Python <code>collections.deque</code>—essential for sliding-window min/max and next-greater-element problems.</li>
        <li><strong>Binary Search on Monotonic Answer Space (<code>O(n log R)</code>):</strong> Whenever <em>"if capacity <code>C</code> works, <code>C + 1</code> also works"</em> holds, search half-open <code>[lo, hi]</code> converging on <code>lo == hi</code>: <code>mid = lo + (hi - lo) / 2</code>; if <code>canFinish(mid)</code> set <code>hi = mid</code> else <code>lo = mid + 1</code>. Zero overflow and zero infinite loops!</li>
      </ol>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">BinarySearchAnswer.kt · Infinite-Loop Mid Bias vs. Convergence-Safe Template</span>
          <span class="badge badge-ochre">AI-Free Cold Pattern</span>
        </div>
        <pre><code><span class="tok-cmt">// Classic whiteboard bug: (lo + hi) overflows Int, and lo = mid loops forever when hi == lo + 1!</span>
<span class="tok-bad">while (lo &lt; hi) {</span>
<span class="tok-bad">    val mid = (lo + hi) / 2</span>
<span class="tok-bad">    if (feasible(mid)) lo = mid else hi = mid - 1 // INFINITE LOOP when lo=4, hi=5, feasible(4)=true!</span>
<span class="tok-bad">}</span>

<span class="tok-cmt">// Rock-solid minimum-feasible template: always shrinks [lo, hi] every iteration</span>
<span class="tok-good">while (lo &lt; hi) {</span>
<span class="tok-good">    val mid = lo + (hi - lo) / 2</span>
<span class="tok-good">    if (feasible(mid)) hi = mid else lo = mid + 1</span>
<span class="tok-good">} // returns lo == hi (smallest feasible capacity!)</span></code></pre>
        <div class="code-caption">
          <strong>Dry-run sanity check:</strong> Always trace <code>lo = 4, hi = 5</code> mentally before hitting Run! With <code>mid = 4</code>, true branch sets <code>hi = 4</code> (terminates!) and false branch sets <code>lo = 5</code> (terminates!).
        </div>
      </div>`,
    langTabs: {
      kotlin: `// 1. Variable Sliding Window + 2. Monotonic Deque (ArrayDeque) + 3. Binary Search on Answer in Kotlin
fun minSyncBandwidth(payloads: IntArray, maxWindows: Int): Int {
    var lo = payloads.max() // cannot split a single payload!
    var hi = payloads.sum()
    while (lo < hi) {
        val cap = lo + (hi - lo) / 2
        var windows = 1
        var used = 0
        for (p in payloads) {
            if (used + p > cap) { windows++; used = 0 }
            used += p
        }
        if (windows <= maxWindows) hi = cap else lo = cap + 1
    }
    return lo
}`,
      java: `public int longestWithinBudget(int[] frameMs, int budgetMs) {
    int left = 0, sum = 0, best = 0;
    for (int right = 0; right < frameMs.length; right++) {
        sum += frameMs[right];
        while (sum > budgetMs) sum -= frameMs[left++];
        best = Math.max(best, right - left + 1);
    }
    return best;
}`,
      python: `def min_batch_capacity(payloads: list[int], max_windows: int) -> int:
    lo, hi = max(payloads), sum(payloads)
    while lo < hi:
        cap = lo + (hi - lo) // 2
        windows, used = 1, 0
        for size in payloads:
            if used + size > cap:
                windows += 1
                used = 0
            used += size
        if windows <= max_windows:
            hi = cap
        else:
            lo = cap + 1
    return lo`,
    },
    juniorTrap: `"Without AI autocomplete, my binary search hung in an infinite loop on a 2-element boundary and I panicked."`,
    midSay: `"Because capacity feasibility is monotonic, I'll binary search [max(payloads), sum(payloads)] in O(n log(sum)) and dry-run lo=4, hi=5."`,
    seniorSay: `"I'll verify non-negativity so the two-pointer window invariant holds in O(n) time and O(1) space—and note that if negative deltas were allowed, we'd switch to prefix sums + monotonic deque."`,
    labs: [
      {
        id: "l28-lab-1-sliding-budget",
        title: "Lab 1 (Cold AI-Free): Variable Sliding Window — Longest Subarray Within Latency Budget",
        badge: "Pattern 1 · O(n)",
        badgeClass: "badge-ochre",
        filename: "slidingWindow.js",
        promptHtml: `<p>Close all hints and solve cold! Implement <code>longestSubarrayWithinBudget(durationsMs, budgetMs)</code> returning the maximum length of a contiguous subarray whose sum is <code>&lt;= budgetMs</code>:</p>
          <ul>
            <li>Throw an <code>Error</code> mentioning <code>"invalid"</code> if <code>budgetMs &lt; 0</code> or any element in <code>durationsMs</code> is negative or non-finite.</li>
            <li>Target strict <code>O(n)</code> time and <code>O(1)</code> extra space.</li>
          </ul>`,
        starterCode: `function longestSubarrayWithinBudget(durationsMs, budgetMs) {
  return 0;
}`,
        exportNames: ["longestSubarrayWithinBudget"],
        hints: [
          `Validate <code>Number.isFinite(budgetMs) &amp;&amp; budgetMs &gt;= 0</code> and validate each element as you scan.`,
          `Maintain <code>left = 0</code>, <code>sum = 0</code>, <code>best = 0</code>; after <code>sum += durationsMs[right]</code>, shrink <code>while (sum &gt; budgetMs) sum -= durationsMs[left++];</code>.`,
        ],
        solutionNote: `Why non-negativity matters: when all numbers are <code>&gt;= 0</code>, advancing <code>left</code> strictly reduces (or preserves) <code>sum</code>, proving the greedy two-pointer invariant!`,
        solutionCode: `function longestSubarrayWithinBudget(durationsMs, budgetMs) {
  if (!Array.isArray(durationsMs) || !Number.isFinite(budgetMs) || budgetMs < 0) {
    throw new Error("Invalid budget or durations array");
  }
  let left = 0;
  let sum = 0;
  let best = 0;
  for (let right = 0; right < durationsMs.length; right++) {
    const v = durationsMs[right];
    if (!Number.isFinite(v) || v < 0) {
      throw new Error("Invalid negative duration");
    }
    sum += v;
    while (sum > budgetMs) {
      sum -= durationsMs[left++];
    }
    best = Math.max(best, right - left + 1);
  }
  return best;
}`,
        tests: [
          { name: "Finds longest contiguous frame burst within budget", run: ({ longestSubarrayWithinBudget }, { assertEq }) => assertEq(longestSubarrayWithinBudget([4, 2, 1, 1, 8, 1, 2, 8, 1, 0], 8), 4) },
          { name: "Handles empty input, zero budget with zeroes, and single oversized item", run: ({ longestSubarrayWithinBudget }, { assertEq }) => {
            assertEq(longestSubarrayWithinBudget([], 10), 0);
            assertEq(longestSubarrayWithinBudget([0, 0, 5], 0), 2);
            assertEq(longestSubarrayWithinBudget([50], 10), 0);
          }},
          { name: "Rejects negative elements or negative budget", run: ({ longestSubarrayWithinBudget }, { assertThrows }) => {
            assertThrows(() => longestSubarrayWithinBudget([3, -1, 2], 5), "invalid");
            assertThrows(() => longestSubarrayWithinBudget([1, 2], -1), "invalid");
          }},
        ],
      },
      {
        id: "l28-lab-2-bsearch-capacity",
        title: "Lab 2 (Cold AI-Free): Binary Search on Answer — Minimum Sync Batch Capacity",
        badge: "Pattern 2 · O(n log S)",
        badgeClass: "badge-plum",
        filename: "binarySearchAnswer.js",
        promptHtml: `<p>An offline Android sync queue holds ordered <code>payloadSizes</code> (positive integers) that must upload <strong>in FIFO order</strong> across at most <code>maxWindows</code> sync windows. Implement <code>minBatchCapacity(payloadSizes, maxWindows)</code> returning the smallest per-window byte capacity able to drain all payloads within <code>maxWindows</code>:</p>
          <ul>
            <li>Throw an <code>Error</code> mentioning <code>"invalid"</code> if <code>payloadSizes</code> is empty, any size <code>&lt;= 0</code>, or <code>maxWindows &lt; 1</code>.</li>
            <li>Target <code>O(n log(sum))</code> time using binary search over <code>[max(payloadSizes), sum(payloadSizes)]</code>.</li>
          </ul>`,
        starterCode: `function minBatchCapacity(payloadSizes, maxWindows) {
  return 0;
}`,
        exportNames: ["minBatchCapacity"],
        hints: [
          `Compute <code>lo = Math.max(...payloadSizes)</code> (a window must fit the single largest payload!) and <code>hi = sum(payloadSizes)</code>.`,
          `Write <code>canDrain(cap)</code> counting greedy FIFO windows needed; while <code>lo &lt; hi</code>, if <code>canDrain(mid)</code> set <code>hi = mid</code> else <code>lo = mid + 1</code>.`,
        ],
        solutionNote: `Identical structure solves LeetCode 1011 (Ship Packages), 875 (Koko Bananas), and 410 (Split Array Largest Sum)!`,
        solutionCode: `function minBatchCapacity(payloadSizes, maxWindows) {
  if (
    !Array.isArray(payloadSizes) ||
    payloadSizes.length === 0 ||
    !Number.isSafeInteger(maxWindows) ||
    maxWindows < 1
  ) {
    throw new Error("Invalid batch arguments");
  }
  let lo = 0;
  let hi = 0;
  for (const s of payloadSizes) {
    if (!Number.isSafeInteger(s) || s <= 0) throw new Error("Invalid payload size");
    if (s > lo) lo = s;
    hi += s;
  }

  function canDrain(cap) {
    let windows = 1;
    let used = 0;
    for (const s of payloadSizes) {
      if (used + s > cap) {
        windows += 1;
        used = 0;
      }
      used += s;
    }
    return windows <= maxWindows;
  }

  while (lo < hi) {
    const mid = lo + Math.floor((hi - lo) / 2);
    if (canDrain(mid)) hi = mid;
    else lo = mid + 1;
  }
  return lo;
}`,
        tests: [
          { name: "Finds exact minimum FIFO window capacity (classic 1..10 in 5 windows -> 15)", run: ({ minBatchCapacity }, { assertEq }) => assertEq(minBatchCapacity([1, 2, 3, 4, 5, 6, 7, 8, 9, 10], 5), 15) },
          { name: "Respects max single payload lower bound", run: ({ minBatchCapacity }, { assertEq }) => assertEq(minBatchCapacity([3, 2, 2, 4, 1, 4], 3), 6) },
          { name: "Rejects empty list, non-positive sizes, or maxWindows < 1", run: ({ minBatchCapacity }, { assertThrows }) => {
            assertThrows(() => minBatchCapacity([], 2), "invalid");
            assertThrows(() => minBatchCapacity([5, 0], 2), "invalid");
            assertThrows(() => minBatchCapacity([5], 0), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l28-q1",
        tag: "Sliding Window Invariant",
        prompt: "Why does the standard two-pointer variable sliding window (`while (sum > budget) sum -= a[left++]`) fail if array elements can be negative?",
        correctIndex: 2,
        summary: "Advancing `left` past a negative element *increases* `sum`, breaking monotonicity!",
        options: [
          { text: "Arrays forbid storing negative signed integers inside Kotlin", why: "`IntArray` stores negative integers normally; sum monotonicity is what breaks." },
          { text: "Subtracting negative numbers overflows standard CPU registers fast", why: "Small negative numbers do not overflow; greedy shrinking becomes unsound." },
          { text: "Dropping negative numbers increases sum and breaks monotonicity", why: "Including a later negative number could bring an over-budget prefix back under budget!" },
          { text: "Two pointers always allocate quadratic memory on negatives", why: "Pointer space stays `O(1)`, but the returned answer becomes mathematically wrong." },
        ],
      },
      {
        id: "l28-q2",
        tag: "Binary Search Bounds",
        prompt: "In `minBatchCapacity(payloads, maxWindows)` where payloads cannot split across windows, what must the initial lower bound `lo` be?",
        correctIndex: 0,
        summary: "Every individual payload must fit inside one window, so `lo = max(payloads)`.",
        options: [
          { text: "Maximum single payload size inside the input array", why: "Any capacity smaller than `max(payloads)` can never fit the largest item!" },
          { text: "Zero bytes regardless of actual input item sizes", why: "Starting at `0` causes `used + s > cap` to miscount impossible items unless guarded separately." },
          { text: "Minimum single payload divided by total window count", why: "Too small to hold the largest item without splitting it." },
          { text: "Product of all payload sizes multiplied together directly", why: "Overflows immediately and represents a nonsensical upper bound." },
        ],
      },
      {
        id: "l28-q3",
        tag: "Kotlin Deque Choice",
        prompt: "In an AI-free Kotlin round requiring `O(1)` head and tail removals (sliding-window maximum), which stdlib collection should you pick?",
        correctIndex: 1,
        summary: "`kotlin.collections.ArrayDeque` gives amortized `O(1)` `addFirst`/`removeFirst`/`addLast`/`removeLast`.",
        options: [
          { text: "MutableList calling removeAt zero inside every loop step", why: "`ArrayList.removeAt(0)` shifts all remaining elements in `O(n)`, turning your loop `O(n²)`!" },
          { text: "Kotlin ArrayDeque giving constant-time head and tail ops", why: "Ring-buffer `ArrayDeque` handles both stack and queue ends in amortized `O(1)` with zero boxing." },
          { text: "Immutable listOf rebuilt with plus on each element", why: "Copies the entire list on every append in `O(n²)` total time." },
          { text: "TreeSet sorting indices by hash code every iteration", why: "`TreeSet` costs `O(log n)` per op instead of `O(1)` monotonic amortized pops." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Negative Numbers Upgrade", q: `"If Lab 1's input array DID contain negative numbers, what O(n) data structure over prefix sums finds the longest/shortest valid subarray?"` },
      { title: "Probe 2 · Monotonic Deque Amortized Proof", q: `"In Sliding Window Maximum using a monotonic decreasing deque, why is total runtime O(n) despite having a while-loop inside a for-loop?"` },
    ],
  },

  // ===================== L29 =====================
  {
    id: "lesson-29",
    num: "29",
    slug: "0029-ai-free-dsa-graphs-topo-tries-heaps",
    phaseLabel: "Phase 8 · AI-Free Hybrid DSA",
    title: "AI-Free Cold Fluency II: Graphs, Topological Sort, Tries & Heap Intervals",
    levelLabel: "Mid L4 + Senior L5",
    timeLabel: "35–45 min",
    lead: "Complete your AI-free toolkit with Kahn's topological cycle detection, BFS enqueue-marking, prefix Tries, and O(n log n) sweep-line / min-heap concurrency.",
    sourceHtml: `<a href="../reference/company-matrix.html">Company Matrix: Meta / Google / Uber DSA</a>`,
    stageGateNote: `Stage Gate: Close all AI helpers and run <a href="../mocks/m07-hybrid-ai-free-kotlin-dsa-speed.html">Mock M07 (45-Min AI-Free 2-Problem Speed Round)</a>!`,
    conceptHtml: `
      <p>Graph, dependency-order, and resource-concurrency problems make up the other major half of FAANG AI-free coding interviews—especially at Google, Uber, and Meta. Lock these three invariants into muscle memory:</p>
      <ul>
        <li><strong>BFS Enqueue Invariant:</strong> Always add neighbors to <code>visited</code> <strong>at the exact moment you enqueue them</strong>—NEVER wait until popping from the queue! Waiting until pop enqueues the same node dozens of times in dense graphs and causes Time/Memory Limit Exceeded.</li>
        <li><strong>Kahn's Topological Sort + Cycle Detection (<code>O(V + E)</code>):</strong> Track <code>inDegree[node]</code>, seed queue with all <code>inDegree == 0</code> nodes, decrement neighbor in-degrees on pop, and check <code>order.size == totalNodes</code> at the end. If <code>order.size &lt; totalNodes</code>, a **cycle** exists! (Using a min-heap instead of a FIFO queue gives lexicographically smallest valid build order in <code>O((V + E) log V)</code>.)</li>
        <li><strong>Peak Interval Concurrency (<code>O(n log n)</code> Sweep-Line or Min-Heap):</strong> Split <code>[start, end)</code> into <code>(start, +1)</code> and <code>(end, -1)</code> events; sort by timestamp ascending with **<code>-1</code> (end) processed BEFORE <code>+1</code> (start) on ties** so touching half-open jobs <code>[1, 5)</code> and <code>[5, 8)</code> reuse the same thread!</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">GraphAndSweep.kt · Two Classic AI-Free Whiteboard Bugs Fixed</span>
          <span class="badge badge-ochre">Cold DSA Audit</span>
        </div>
        <pre><code><span class="tok-cmt">// Bug A (BFS): marking visited on pop duplicates queue entries exponentially on grid/DAG diamonds!</span>
<span class="tok-bad">val node = queue.removeFirst(); visited.add(node)</span>
<span class="tok-cmt">// Fix A: mark visited BEFORE / UPON addLast!</span>
<span class="tok-good">if (visited.add(next)) queue.addLast(next)</span>

<span class="tok-cmt">// Bug B (Sweep-line): sorting +1 before -1 on tied timestamp falsely counts [1,5) + [5,8) as 2 rooms!</span>
<span class="tok-good">events.sortWith(compareBy&lt;Pair&lt;Long, Int&gt;&gt; { it.first }.thenBy { it.second }) // -1 runs before +1!</span></code></pre>
        <div class="code-caption">
          <strong>Why tie-order matters in sweep-line:</strong> Processing <code>-1</code> (release worker) before <code>+1</code> (acquire worker) at timestamp <code>t = 5</code> models half-open <code>[start, end)</code> reuse cleanly in 8 lines of code.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Kahn's Topological Sort with Cycle Detection (Gradle module build order)
fun resolveBuildOrder(modules: List<String>, edges: List<Pair<String, String>>): List<String> {
    val inDeg = modules.associateWithTo(HashMap()) { 0 }
    val adj = modules.associateWithTo(HashMap()) { ArrayList<String>() }
    for ((pre, dep) in edges) {
        adj.getValue(pre).add(dep)
        inDeg[dep] = inDeg.getValue(dep) + 1
    }
    val pq = java.util.PriorityQueue(inDeg.filterValues { it == 0 }.keys)
    val order = ArrayList<String>(modules.size)
    while (pq.isNotEmpty()) {
        val u = pq.poll()
        order.add(u)
        for (v in adj.getValue(u)) {
            val next = inDeg.getValue(v) - 1
            inDeg[v] = next
            if (next == 0) pq.offer(v)
        }
    }
    require(order.size == inDeg.size) { "Circular dependency cycle detected!" }
    return order
}`,
      java: `// Peak concurrent workers via min-heap of active end times: O(n log n)
public int maxConcurrentWorkers(int[][] jobs) {
    Arrays.sort(jobs, Comparator.comparingInt(a -> a[0]));
    PriorityQueue<Integer> minEndHeap = new PriorityQueue<>();
    int peak = 0;
    for (int[] job : jobs) {
        while (!minEndHeap.isEmpty() && minEndHeap.peek() <= job[0]) {
            minEndHeap.poll(); // half-open: finished at <= start frees worker!
        }
        minEndHeap.offer(job[1]);
        peak = Math.max(peak, minEndHeap.size());
    }
    return peak;
}`,
      python: `# Compact Prefix Trie in Python (20-line cold autocomplete template)
class PrefixTrie:
    def __init__(self):
        self.root = {}

    def insert(self, word: str) -> None:
        node = self.root
        for ch in word:
            node = node.setdefault(ch, {})
        node["$"] = True

    def starts_with(self, prefix: str) -> bool:
        node = self.root
        for ch in prefix:
            if ch not in node:
                return False
            node = node[ch]
        return True`,
    },
    juniorTrap: `"In topological sort I forgot to check ' + "'order.size == totalNodes'" + ', so cyclic Gradle dependencies silently returned an incomplete build list."`,
    midSay: `"I'll run Kahn's in-degree algorithm so any cycle leaves unvisited positive-in-degree nodes and order.length < modules.length."`,
    seniorSay: `"Kahn's iterative in-degree traversal avoids deep DFS recursion stack overflow, detects cycles via processed count < V, and breaks ties deterministically with a min-heap in O((V + E) log V)."`,
    labs: [
      {
        id: "l29-lab-1-topo-build",
        title: "Lab 1 (Cold AI-Free): Deterministic Gradle Module Build Order (Kahn's + Cycle Guard)",
        badge: "Graph · Topo Sort",
        badgeClass: "badge-ochre",
        filename: "topoBuild.js",
        promptHtml: `<p>Given unique module names <code>modules</code> (<code>string[]</code>) and directed dependency pairs <code>edges</code> (<code>Array&lt;[prereq, dependent]&gt;</code> meaning <code>prereq</code> must compile before <code>dependent</code>), implement <code>resolveBuildOrder(modules, edges)</code>:</p>
          <ul>
            <li>When multiple modules have <code>inDegree === 0</code> simultaneously, pick the <strong>lexicographically smallest</strong> module name first so build order is 100% deterministic.</li>
            <li>Deduplicate identical edges if repeated (or count edges consistently with adjacency pops) and throw an <code>Error</code> mentioning <code>"invalid"</code> if an edge references a module not in <code>modules</code>.</li>
            <li>If any circular dependency exists (including self-loop <code>["a", "a"]</code>), throw an <code>Error</code> mentioning <code>"cycle"</code>!</li>
          </ul>`,
        starterCode: `function resolveBuildOrder(modules, edges) {
  return [];
}`,
        exportNames: ["resolveBuildOrder"],
        hints: [
          `Initialize <code>inDeg = new Map()</code> and <code>adj = new Map()</code> for every module in <code>modules</code>.`,
          `Validate both endpoints of every <code>[pre, dep]</code> exist in <code>inDeg</code> (else throw <code>"Invalid unknown module"</code>), push <code>dep</code> to <code>adj.get(pre)</code>, and increment <code>inDeg.set(dep, inDeg.get(dep) + 1)</code>.`,
          `Maintain <code>ready</code> sorted ascending; pop smallest, append to <code>order</code>, decrement neighbors, and at the end check <code>if (order.length !== inDeg.size) throw new Error("Dependency cycle detected")</code>.`,
        ],
        solutionNote: `Checking <code>order.length !== inDeg.size</code> catches both 2-node cycles, multi-hop cycles, and self-loops <code>["core", "core"]</code> uniformly!`,
        solutionCode: `function resolveBuildOrder(modules, edges) {
  const inDeg = new Map();
  const adj = new Map();
  for (const m of modules) {
    inDeg.set(m, 0);
    adj.set(m, []);
  }
  for (const [pre, dep] of edges) {
    if (!inDeg.has(pre) || !inDeg.has(dep)) {
      throw new Error("Invalid unknown module in edge");
    }
    adj.get(pre).push(dep);
    inDeg.set(dep, inDeg.get(dep) + 1);
  }

  const ready = [];
  for (const [m, deg] of inDeg.entries()) {
    if (deg === 0) ready.push(m);
  }
  ready.sort();

  const order = [];
  while (ready.length > 0) {
    const curr = ready.shift();
    order.push(curr);
    for (const next of adj.get(curr)) {
      const d = inDeg.get(next) - 1;
      inDeg.set(next, d);
      if (d === 0) {
        ready.push(next);
        ready.sort();
      }
    }
  }

  if (order.length !== inDeg.size) {
    throw new Error("Circular dependency cycle detected");
  }
  return order;
}`,
        tests: [
          {
            name: "Computes deterministic lexicographical topological build order",
            run: ({ resolveBuildOrder }, { assertEq }) => {
              assertEq(
                resolveBuildOrder(
                  ["app", "feature-feed", "feature-auth", "core-net", "core-db"],
                  [
                    ["core-db", "feature-feed"],
                    ["core-net", "feature-feed"],
                    ["core-net", "feature-auth"],
                    ["feature-feed", "app"],
                    ["feature-auth", "app"],
                  ]
                ),
                ["core-db", "core-net", "feature-auth", "feature-feed", "app"]
              );
            },
          },
          {
            name: "Detects multi-node cycles and self-loops cleanly",
            run: ({ resolveBuildOrder }, { assertThrows }) => {
              assertThrows(() => resolveBuildOrder(["a", "b", "c"], [["a", "b"], ["b", "c"], ["c", "a"]]), "cycle");
              assertThrows(() => resolveBuildOrder(["a"], [["a", "a"]]), "cycle");
            },
          },
          {
            name: "Rejects edges referencing undeclared modules",
            run: ({ resolveBuildOrder }, { assertThrows }) => {
              assertThrows(() => resolveBuildOrder(["a"], [["a", "ghost"]]), "invalid");
            },
          },
        ],
      },
      {
        id: "l29-lab-2-peak-concurrency",
        title: "Lab 2 (Cold AI-Free): Peak Concurrent Worker Threads (Sweep-Line `[start, end)`)",
        badge: "Intervals · O(n log n)",
        badgeClass: "badge-plum",
        filename: "peakWorkers.js",
        promptHtml: `<p>Given an array of half-open background jobs <code>jobs</code> (each <code>{ start, end }</code>), implement <code>maxConcurrentWorkers(jobs)</code> returning the peak number of worker threads active at the same instant:</p>
          <ul>
            <li>Throw an <code>Error</code> mentioning <code>"invalid"</code> if any job is nullish, non-finite, or has <code>end &lt;= start</code>.</li>
            <li>Touching half-open jobs (<code>[0, 10)</code> and <code>[10, 20)</code>) reuse the <strong>same</strong> worker (peak = <code>1</code>, not <code>2</code>!).</li>
          </ul>`,
        starterCode: `function maxConcurrentWorkers(jobs) {
  return 0;
}`,
        exportNames: ["maxConcurrentWorkers"],
        hints: [
          `Push two events per job: <code>[job.start, +1]</code> and <code>[job.end, -1]</code>.`,
          `Sort events with <code>a[0] - b[0] || a[1] - b[1]</code> so <code>-1</code> (end) runs BEFORE <code>+1</code> (start) on identical timestamps!`,
          `Sweep through sorted events maintaining <code>active += delta</code> and <code>peak = Math.max(peak, active)</code>.`,
        ],
        solutionNote: `12 lines, zero heap boilerplate needed in JS/Python, and <code>O(n log n)</code> exact complexity (identical to Meeting Rooms II)!`,
        solutionCode: `function maxConcurrentWorkers(jobs) {
  if (!Array.isArray(jobs)) throw new Error("Invalid jobs list");
  const events = [];
  for (const job of jobs) {
    if (!job || !Number.isFinite(job.start) || !Number.isFinite(job.end) || job.end <= job.start) {
      throw new Error("Invalid job interval");
    }
    events.push([job.start, 1]);
    events.push([job.end, -1]);
  }
  events.sort((a, b) => a[0] - b[0] || a[1] - b[1]);
  let active = 0;
  let peak = 0;
  for (const [, delta] of events) {
    active += delta;
    if (active > peak) peak = active;
  }
  return peak;
}`,
        tests: [
          { name: "Computes peak overlap across nested and staggered jobs", run: ({ maxConcurrentWorkers }, { assertEq }) => assertEq(maxConcurrentWorkers([{ start: 0, end: 30 }, { start: 5, end: 10 }, { start: 15, end: 20 }]), 2) },
          { name: "Touching half-open jobs [0,10) and [10,20) reuse 1 worker", run: ({ maxConcurrentWorkers }, { assertEq }) => assertEq(maxConcurrentWorkers([{ start: 0, end: 10 }, { start: 10, end: 20 }, { start: 20, end: 30 }]), 1) },
          { name: "Handles empty input and rejects inverted/zero-length intervals", run: ({ maxConcurrentWorkers }, { assertEq, assertThrows }) => {
            assertEq(maxConcurrentWorkers([]), 0);
            assertThrows(() => maxConcurrentWorkers([{ start: 5, end: 5 }]), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l29-q1",
        tag: "BFS Queue Explosion",
        prompt: "In unweighted shortest-path BFS, what happens if you mark `visited.add(node)` when POPPING from the queue instead of when ENQUEUING?",
        correctIndex: 1,
        summary: "Multiple parents enqueue the same unpopped frontier node repeatedly, blowing up queue memory and time.",
        options: [
          { text: "BFS returns longer paths than depth-first search", why: "Unweighted BFS level order still visits shortest levels first, but duplicates explode runtime." },
          { text: "Duplicate frontier enqueues cause severe memory blowups", why: "Marking `visited` before `queue.add` ensures each vertex enters the queue at most once (`O(V + E)`)." },
          { text: "Queue removals reverse directed edges into cycles", why: "Queue operations never mutate the underlying graph adjacency list." },
          { text: "Kotlin ArrayDeque throws exceptions on duplicate elements", why: "`ArrayDeque` permits duplicates silently—which is why memory blows up without crashing early!" },
        ],
      },
      {
        id: "l29-q2",
        tag: "Kahn Cycle Detection",
        prompt: "After Kahn's topological BFS finishes on a 10-node dependency graph, `order.size` equals `7`. What does that prove?",
        correctIndex: 3,
        summary: "Nodes participating in (or downstream of) a cycle never reach `inDegree == 0`.",
        options: [
          { text: "Three leaf modules compiled much faster than expected", why: "Valid leaf nodes reach `inDegree == 0` and appear in `order` normally." },
          { text: "The graph contains zero edges between any nodes", why: "An edgeless 10-node graph starts with all 10 nodes at `inDegree == 0` (`order.size == 10`)." },
          { text: "PriorityQueue dropped three module names due to length", why: "Heaps never drop elements based on string length." },
          { text: "At least one dependency cycle blocks three modules", why: "Every node in a cycle retains `inDegree >= 1`, so `order.size < V` is a mathematical cycle proof." },
        ],
      },
      {
        id: "l29-q3",
        tag: "Sweep-Line Tie-Breaking",
        prompt: "For half-open intervals `[start, end)`, why must sweep-line sorting order `(t, -1)` BEFORE `(t, +1)` at tied timestamp `t`?",
        correctIndex: 0,
        summary: "Ending job `[1, 5)` frees its worker at `t = 5` before starting job `[5, 8)` acquires one.",
        options: [
          { text: "Releases ending worker before starting touching job", why: "Prevents a false momentary spike of `2` on back-to-back `[1, 5)` and `[5, 8)` intervals." },
          { text: "Negative deltas sort faster inside TimSort comparators", why: "Comparator speed is identical either way; boundary semantics require `-1` first." },
          { text: "Prevents integer addition from exceeding thirty-two bits", why: "`+1` vs `-1` tie order changes peak by at most overlap count, not 32-bit overflow." },
          { text: "Converts closed intervals into infinite open rays", why: "Event tie ordering models half-open endpoint exclusivity, not infinite rays." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · DFS 3-Color Cycle Print", q: `"Kahn's algorithm proves a cycle exists; if the interviewer asks you to print the EXACT cycle path (e.g. A → B → C → A), how does 3-color DFS (WHITE/GRAY/BLACK) find it?"` },
      { title: "Probe 2 · Stage Gate Ready?", q: `"You've finished Phase 8! Close every AI tab, open Mock M07, and test yourself on 2 cold Mediums in 45 minutes."` },
    ],
  },

  // ===================== L30 =====================
  {
    id: "lesson-30",
    num: "30",
    slug: "0030-mobile-system-design-radio-offline-sync",
    phaseLabel: "Phase 9 · System Design & Leveling",
    title: "Mobile System Design Framework: RADIO & Offline-First Sync Engines",
    levelLabel: "Senior L5 Focus",
    timeLabel: "35–45 min",
    lead: "System Design is the make-or-break round separating Mid L4 from Senior L5. Treat the Android client as a stateful offline-first compute node using the 45-minute RADIO blueprint.",
    sourceHtml: `<a href="https://developer.android.com/topic/architecture/data-layer/offline-first" target="_blank" rel="noopener">Android Developers: Offline-First App Architecture</a>`,
    conceptHtml: `
      <p>The #1 mistake Junior Android developers make in Mobile System Design at Meta, Google, Uber, or DoorDash is drawing <code>Compose Screen → ViewModel → Retrofit → Microservices</code> and spending 30 minutes talking about load balancers and Postgres sharding. Mobile interviewers immediately flag that as a **"dumb-terminal" anti-pattern**!</p>
      <p>Drive every 45-minute Mobile System Design round proactively through **RADIO** (pair with our printable <a href="../reference/system-design-cheat-sheet.html">RADIO Cheat Sheet</a>):</p>
      <ul>
        <li><strong>R — Requirements (Min 0–7):</strong> Pin down offline read vs. offline write support, flaky subway/2G transitions, low-end 2GB RAM Android floor, scale, and explicit non-goals.</li>
        <li><strong>A — Architecture (Min 7–16):</strong> Draw unidirectional **Room Single Source of Truth (SSOT)**: <code>UI ⇐ Flow ⇐ ViewModel ⇐ Repository ⇐ Room DB ⇔ (SyncEngine / RemoteMediator + WorkManager Outbox) ⇔ API</code>. The UI <em>never</em> observes network responses directly!</li>
        <li><strong>D — Data Model (Min 16–25):</strong> Specify two concrete Room tables: <code>entities(id PK, baseVersion, serverUpdatedAtMs, dirty)</code> + <code>mutation_outbox(clientOpId PK, entityId, baseVersion, patchJson, status, retryCount)</code>.</li>
        <li><strong>I — Interface &amp; Sync (Min 25–36):</strong> Delta cursor pull (<code>GET /sync?cursor=...</code>), idempotent push (<code>Idempotency-Key: clientOpId</code>), transport trade-offs (REST + FCM push tickle vs. SSE vs. foreground WebSocket), and <code>409 Conflict</code> resolution (3-way field merge vs. server-version LWW).</li>
        <li><strong>O — Optimizations (Min 36–45):</strong> Battery/Doze coalescing, 2-tier image cache, <code>DataStore + Tink</code>, **old-APK backward compatibility** (unknown JSON enum fallback!), staged feature flags, and sync p95 telemetry.</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">NoteSyncEngine.kt · Dumb-Terminal Overwrite vs. 3-Way Base-Version Field Merge</span>
          <span class="badge badge-plum">Mobile System Design</span>
        </div>
        <pre><code><span class="tok-cmt">// Junior LWW bug: Phone edits <code>title</code> offline while Tablet edits <code>body</code> -&gt; second save wipes first!</span>
<span class="tok-bad">dao.upsert(remoteNote) // blindly overwrites user's pending local title edit!</span>

<span class="tok-cmt">// Senior 3-way merge against common ancestor <code>base</code> (version 4): merges disjoint field edits cleanly!</span>
<span class="tok-good">val localChangedTitle = local.title != base.title</span>
<span class="tok-good">val remoteChangedTitle = remote.title != base.title</span>
<span class="tok-good">// Disjoint edits auto-merge; only true same-field collisions surface a 409 Conflict badge!</span></code></pre>
        <div class="code-caption">
          <strong>Why Google Keep / Notion / DoorDash interviewers love 3-way merge:</strong> Comparing both <code>local</code> and <code>remote</code> against the stored <code>base</code> snapshot auto-resolves 90% of offline multi-device edits with zero data loss!
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Android Room Outbox + Safe Forward-Compatible Enum Deserialization (Old-APK Survival!)
@Serializable
enum class SyncItemType {
    NOTE, CHECKLIST,
    @SerialName("UNKNOWN") UNKNOWN // Crucial: old APKs map new 2028 server types here instead of crashing!
}

@Entity(tableName = "mutation_outbox")
data class OutboxEntity(
    @PrimaryKey val clientOpId: String, // Sent as HTTP Idempotency-Key header
    val entityId: String,
    val baseVersion: Int,
    val deltaJson: String,
    val status: String, // PENDING | IN_FLIGHT | CONFLICT_409 | FAILED_4XX
    val retryCount: Int = 0
)`,
      java: `// Backend Delta-Sync & Conditional Optimistic Version Endpoint (Spring Boot)
@PutMapping("/notes/{id}")
public ResponseEntity<NoteDto> applyPatch(
    @PathVariable String id,
    @RequestHeader("Idempotency-Key") String opId,
    @RequestBody NotePatchReq req // includes baseVersion
) {
    // Returns 200 with newVersion = baseVersion + 1, OR 409 Conflict with current server NoteDto!
    return noteSyncService.applyIdempotent(id, opId, req);
}`,
      python: `# 3-way field merge prototype (compares local & remote against common ancestor base):
def merge_fields(base: dict, local: dict, remote: dict, fields=("title", "body", "pinned")):
    merged, conflicts = dict(remote), []
    for f in fields:
        l_chg, r_chg = (local[f] != base[f]), (remote[f] != base[f])
        if l_chg and not r_chg:
            merged[f] = local[f]
        elif l_chg and r_chg and local[f] != remote[f]:
            conflicts.append(f)
    return merged, conflicts`,
    },
    juniorTrap: `"I drew Activity calling Retrofit directly and proposed keeping a background WebSocket open 24/7 even when the phone screen is off."`,
    midSay: `"I'll make Room the single source of truth, queue offline edits in WorkManager with an idempotency key, and use FCM push to trigger background delta syncs."`,
    seniorSay: `"I'll drive RADIO: Room SSOT + transactional Outbox so local edits reflect instantaneously, delta cursor sync woken by FCM data messages (dropping WebSockets on ON_STOP to respect Doze), 3-way base-version field merge on 409s, and UNKNOWN enum defaults so 6-month-old APKs never crash."`,
    labs: [
      {
        id: "l30-lab-1-three-way-sync",
        title: "Lab 1: Implement Offline 3-Way Field Merge & `409 Conflict` Detector",
        badge: "Offline Sync Engine",
        badgeClass: "badge-plum",
        filename: "threeWaySync.js",
        promptHtml: `<p>Implement <code>resolveNoteSync(base, local, remote)</code> over note snapshots <code>{ title: string, body: string, pinned: boolean, version: number }</code> where <code>base</code> is the common ancestor snapshot before offline divergence:</p>
          <ul>
            <li>Inspect fields in exact order <code>["title", "body", "pinned"]</code> without mutating <code>base</code>, <code>local</code>, or <code>remote</code>.</li>
            <li>For each field: if <strong>only <code>local</code></strong> changed it relative to <code>base</code>, keep <code>local[field]</code>; if <strong>only <code>remote</code></strong> changed it (or neither changed it), take <code>remote[field]</code>.</li>
            <li>If <strong>both</strong> changed the field to the <strong>same</strong> value (convergent edit), keep that value with <strong>no conflict</strong>!</li>
            <li>If <strong>both</strong> changed the field to <strong>different</strong> values, record the field name in <code>conflicts</code> and keep <code>remote[field]</code> as the server baseline in <code>merged</code>.</li>
            <li>Set <code>merged.version = remote.version + (conflicts.length === 0 &amp;&amp; localChangedAny ? 1 : 0)</code>? Keep it even simpler and exact: set <code>merged.version = remote.version</code> (the base version for the merged client upload!) and return <code>{ status: conflicts.length ? "conflict" : "merged", merged, conflicts }</code>.</li>
          </ul>`,
        starterCode: `function resolveNoteSync(base, local, remote) {
  // Naive server-wins overwrite: wipes disjoint offline user edits!
  return { status: "merged", merged: remote, conflicts: [] };
}`,
        exportNames: ["resolveNoteSync"],
        hints: [
          `Loop over <code>const FIELDS = ["title", "body", "pinned"];</code> starting from <code>const merged = { ...remote };</code>.`,
          `Compute <code>const localChanged = local[f] !== base[f];</code> and <code>const remoteChanged = remote[f] !== base[f];</code>.`,
          `If <code>localChanged &amp;&amp; !remoteChanged</code> set <code>merged[f] = local[f]</code>; else if <code>localChanged &amp;&amp; remoteChanged &amp;&amp; local[f] !== remote[f]</code> push <code>f</code> to <code>conflicts</code>.`,
        ],
        solutionNote: `Notice how setting <code>merged.version = remote.version</code> lets the Android Outbox immediately send the cleanly merged payload with <code>baseVersion = remote.version</code>!`,
        solutionCode: `const FIELDS = ["title", "body", "pinned"];

function resolveNoteSync(base, local, remote) {
  const merged = { ...remote, version: remote.version };
  const conflicts = [];

  for (const f of FIELDS) {
    const localChanged = local[f] !== base[f];
    const remoteChanged = remote[f] !== base[f];

    if (localChanged && !remoteChanged) {
      merged[f] = local[f];
    } else if (localChanged && remoteChanged && local[f] !== remote[f]) {
      conflicts.push(f);
    }
  }

  return {
    status: conflicts.length > 0 ? "conflict" : "merged",
    merged,
    conflicts,
  };
}`,
        tests: [
          {
            name: "Auto-merges disjoint offline field edits (Phone edits title, Tablet edits body)",
            run: ({ resolveNoteSync }, { assertEq }) => {
              const base = { title: "Trip", body: "Draft", pinned: false, version: 4 };
              const local = { title: "Tokyo Trip", body: "Draft", pinned: false, version: 4 };
              const remote = { title: "Trip", body: "Flight booked", pinned: true, version: 5 };
              assertEq(resolveNoteSync(base, local, remote), {
                status: "merged",
                merged: { title: "Tokyo Trip", body: "Flight booked", pinned: true, version: 5 },
                conflicts: [],
              });
            },
          },
          {
            name: "Convergent identical edits on both devices do NOT trigger false conflict",
            run: ({ resolveNoteSync }, { assertEq }) => {
              const base = { title: "A", body: "B", pinned: false, version: 1 };
              const local = { title: "A", body: "B", pinned: true, version: 1 };
              const remote = { title: "A", body: "B", pinned: true, version: 2 };
              assertEq(resolveNoteSync(base, local, remote), {
                status: "merged",
                merged: { title: "A", body: "B", pinned: true, version: 2 },
                conflicts: [],
              });
            },
          },
          {
            name: "Flags true same-field collision while still preserving disjoint local edits",
            run: ({ resolveNoteSync }, { assertEq }) => {
              const base = { title: "Old", body: "Text", pinned: false, version: 2 };
              const local = { title: "Phone Title", body: "Text", pinned: true, version: 2 };
              const remote = { title: "Tablet Title", body: "Text", pinned: false, version: 3 };
              assertEq(resolveNoteSync(base, local, remote), {
                status: "conflict",
                merged: { title: "Tablet Title", body: "Text", pinned: true, version: 3 },
                conflicts: ["title"],
              });
            },
          },
        ],
      },
    ],
    quizzes: [
      {
        id: "l30-q1",
        tag: "Offline-First SSOT",
        prompt: "In Mobile System Design, why must Jetpack Compose observe `Room` (`Flow<List<Item>>`) instead of rendering `Retrofit` responses directly?",
        correctIndex: 2,
        summary: "Room as Single Source of Truth gives instant offline launch, survives process death, and unifies optimistic + synced state.",
        options: [
          { text: "Retrofit refuses parsing JSON objects on cellular connections", why: "Retrofit parses JSON over any network; architectural state consistency is the reason." },
          { text: "Compose crashes whenever lists originate outside SQLite tables", why: "Compose renders any immutable list, but bypassing Room breaks offline launch and sync consistency." },
          { text: "Room unifies offline reads, local mutations, and syncs", why: "Every network page and local Outbox mutation writes to Room, giving one consistent reactive stream." },
          { text: "SQLite automatically encrypts outbound HTTP headers for free", why: "Room is local persistence; HTTP headers are configured in OkHttp." },
        ],
      },
      {
        id: "l30-q2",
        tag: "Background Transport",
        prompt: "Why is holding a persistent WebSocket open 24/7 in the background an anti-pattern in Android System Design?",
        correctIndex: 0,
        summary: "It drains radio/CPU battery and Android Doze / Background Execution Limits kill background connections anyway!",
        options: [
          { text: "Drains radio battery and triggers Android Doze kills", why: "Use WebSockets only in foreground (`ON_START..ON_STOP`) and fall back to FCM push + WorkManager in background!" },
          { text: "Android hardware supports only one TCP socket total", why: "Android supports many concurrent sockets; power management and OS background limits are the issue." },
          { text: "WebSockets route frames solely over Bluetooth mesh links", why: "WebSockets run over standard TCP/TLS." },
          { text: "OkHttp blocks closing WebSockets when Android screens stop", why: "`webSocket.close(1000, ...)` on `ON_STOP` is standard lifecycle practice." },
        ],
      },
      {
        id: "l30-q3",
        tag: "Client Clock Skew",
        prompt: "Why must a multi-device offline sync engine NEVER rely on client `System.currentTimeMillis()` alone for Last-Write-Wins?",
        correctIndex: 1,
        summary: "Users or carrier glitches can skew a device's wall clock hours ahead, causing stale edits to win forever!",
        options: [
          { text: "Android clocks reset back to zero every midnight", why: "Epoch clocks don't reset at midnight, but user settings skew them easily." },
          { text: "Skewed device clocks let stale edits overwrite data", why: "A phone set 1 hour fast wins every LWW tie; use monotonic server versions (`baseVersion`) or Lamport clocks!" },
          { text: "Epoch values lose accuracy after twenty-four full hours", why: "64-bit millisecond timestamps maintain exact 1ms precision for millions of years." },
          { text: "Modern JSON parsers drop all integer timestamp fields", why: "JSON transmits timestamps fine (or ISO-8601 strings); clock trustworthiness is the flaw." },
        ],
      },
      {
        id: "l30-q4",
        tag: "Old-APK Compatibility",
        prompt: "Unlike web apps, 15% of Android users run 4-month-old APK versions. How do you prevent new server enum values from crashing old clients?",
        correctIndex: 3,
        summary: "Configure unknown-enum fallback (`UNKNOWN`) and gracefully skip unrecognized UI card types.",
        options: [
          { text: "Force-crash old apps whenever unknown JSON fields arrive", why: "Tanked crash-free user rate (99.9% → 85%) triggers Play Store bad-behavior penalties!" },
          { text: "Never ship any new backend features after launch", why: "Freezes product evolution unnecessarily when tolerant deserialization solves it cleanly." },
          { text: "Delete Play Store signing keys before every release", why: "Losing your upload/signing key prevents updating existing installs altogether!" },
          { text: "Map unknown enums to fallback values without crashing", why: "Forward-compatible parsers (`ignoreUnknownKeys = true` + `UNKNOWN` enum fallback) keep older APKs crash-free." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Outbox Compaction", q: `"If a user toggles Pin → Unpin → Pin on the same note while offline in an airplane, how can your Outbox coalesce redundant pending mutations?"` },
      { title: "Probe 2 · Forced Upgrade Floor", q: `"When a breaking security/protocol migration truly cannot support 2-year-old APKs, how do you design a graceful ` + "`426 Upgrade Required`" + ` remote-config gate?"` },
    ],
  },

  // ===================== L31 =====================
  {
    id: "lesson-31",
    num: "31",
    slug: "0031-faang-mobile-and-api-system-design-archetypes",
    phaseLabel: "Phase 9 · System Design & Leveling",
    title: "FAANG System Design Archetypes: Media Feeds, Live Tracking & Mobile SDKs",
    levelLabel: "Senior L5 Focus",
    timeLabel: "35–45 min",
    lead: "Walk into Meta, Uber, DoorDash, Google, Stripe, or Datadog knowing the exact trade-offs for the 3 most asked 2027 Mobile & Cross-Stack System Design prompts.",
    sourceHtml: `<a href="../reference/system-design-cheat-sheet.html">RADIO System Design Cheat Sheet</a>`,
    conceptHtml: `
      <p>Nearly 85% of FAANG Mobile System Design interviews are variations of **three canonical archetypes**. Know each architecture's core bottleneck and senior differentiators cold:</p>
      <ul>
        <li><strong>Archetype 1 — Infinite Media Feed (Meta / Instagram / TikTok / Pinterest):</strong> Two-tier image cache (**L1 RAM <code>LruCache</code>** sized in bytes ~15–20% heap for decoded bitmaps + **L2 Disk <code>DiskLruCache</code>** bounded ~150MB for compressed WebP/AVIF bytes); CDN width-bucketed URLs so phones never download 4K assets for 360dp cards; viewport prefetching (<code>N+3</code> rows ahead) with cancellation on fast fling; cursor pagination via <code>RemoteMediator</code> → Room SSOT.</li>
        <li><strong>Archetype 2 — Real-Time Location &amp; Order Tracking (Uber / DoorDash / Lyft):</strong> Adaptive GPS sampling (high-accuracy 2s when moving fast, 30s / geofence when stationary, throttled when battery &lt; 15%); foreground service notification rules; foreground WebSocket/gRPC stream with dead-reckoning map marker interpolation + FCM fallback when backgrounded.</li>
        <li><strong>Archetype 3 — Client Telemetry / Payments / Crash SDK (Google / Stripe / Datadog / Block):</strong> Zero main-thread startup cost (lazy init); **PII scrubbing before disk write**; bounded disk ring-buffer (evicting oldest low-priority events when offline disk quota fills); adaptive batch flushing (every <code>N</code> events OR <code>T</code> seconds, holding non-critical batches when battery is low or radio is idle!).</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">AnalyticsSdk.kt · Battery-Killing Naive Poster vs. Bounded Ring-Buffer Batcher</span>
          <span class="badge badge-plum">SDK Design Archetype</span>
        </div>
        <pre><code><span class="tok-cmt">// Naive L3 SDK: wakes cellular radio on EVERY button tap + writes raw PII email + unbounded disk!</span>
<span class="tok-bad">fun track(event: Map&lt;String, String&gt;) = GlobalScope.launch { http.post("/events", event) }</span>

<span class="tok-cmt">// Senior L5 SDK: scrubs PII upfront, appends to bounded ring buffer, batches &amp; respects low battery</span>
<span class="tok-good">fun enqueue(evt: RawEvent) {</span>
<span class="tok-good">    val clean = scrubPii(evt) // redact email/token BEFORE touching disk!</span>
<span class="tok-good">    ringStore.appendBounded(clean, maxEvents = 500) // evicts oldest if offline for days</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Why SDK prompts fail unprepared candidates:</strong> Every single HTTP call wakes the cellular radio tail state for ~5–10 seconds! Coalescing 50 events into 1 compressed batch saves ~95% of radio battery drain.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Android 2-Tier Image Pipeline + Viewport Prefetch Cancellation Concept
class ImageLoaderPipeline(
    private val ramCache: androidx.collection.LruCache<String, ByteArray>,
    private val diskCache: DiskStore,
    private val cdn: ImageApi
) {
    suspend fun loadResized(id: String, widthBucketPx: Int): ByteArray {
        val key = "$id@$widthBucketPx" // request exact CDN width bucket, never raw 4K!
        ramCache.get(key)?.let { return it }
        diskCache.read(key)?.let { bytes -> ramCache.put(key, bytes); return bytes }
        return cdn.fetch(id, widthBucketPx).also { bytes ->
            diskCache.writeBounded(key, bytes)
            ramCache.put(key, bytes)
        }
    }
}`,
      java: `// Backend Partner for Mobile SDKs: gzip batch ingestion + per-event idempotency dedup
@PostMapping("/v1/telemetry/batch")
public BatchAck ingestBatch(@RequestHeader("X-Api-Key") String key, @RequestBody List<SdkEventDto> batch) {
    if (batch.size() > 200) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
    int accepted = telemetryService.dedupeAndEnqueue(key, batch);
    return new BatchAck(accepted);
}`,
      python: `# Bounded Ring-Buffer + PII Redaction Policy
SENSITIVE_KEYS = {"email", "token", "password", "authorization"}

def scrub_payload(props: dict) -> dict:
    return {k: ("[REDACTED]" if k.lower() in SENSITIVE_KEYS else v) for k, v in props.items()}`,
    },
    juniorTrap: `"For an analytics SDK, I fired one Retrofit POST per tap and stored unlimited failed retries in SQLite until the user's storage filled up."`,
    midSay: `"I'll batch SDK events on disk up to 50 items or 30 seconds, cap total stored events so offline devices don't fill disk, and scrub sensitive fields."`,
    seniorSay: `"An SDK is a guest inside the host app: zero main-thread init, zero transitive dependency bloat, PII redaction before persistence, a bounded ring-buffer disk quota, gzip batching to avoid cellular radio wakeups, and holding non-critical flushes when batterysaver is active."`,
    labs: [
      {
        id: "l31-lab-1-sdk-batcher",
        title: "Lab 1: Build a Mobile SDK Telemetry Ring-Buffer (PII Scrubbing + Battery-Aware Flush)",
        badge: "SDK Design",
        badgeClass: "badge-plum",
        filename: "sdkBuffer.js",
        promptHtml: `<p>Implement <code>createTelemetryBuffer({ maxEvents, batchSize })</code> returning <code>{ enqueue(event), flushBatch(batteryLow = false), size() }</code>:</p>
          <ul>
            <li>Validate positive integers <code>maxEvents &gt;= 1</code> and <code>batchSize &gt;= 1</code> (else throw <code>"invalid"</code>).</li>
            <li><code>enqueue({ id, priority = "NORMAL", props = {} })</code>: without mutating caller's <code>event</code> or <code>props</code>, replace values of any key in <code>props</code> whose lowercase name is <code>"email"</code>, <code>"token"</code>, or <code>"password"</code> with <code>"[REDACTED]"</code>. If buffer already holds <code>maxEvents</code>, evict the <strong>oldest</strong> queued event (FIFO ring eviction) before appending!</li>
            <li><code>flushBatch(batteryLow = false)</code>:
              <ul>
                <li>When <code>batteryLow === false</code>: remove and return up to the oldest <code>batchSize</code> events in FIFO order.</li>
                <li>When <code>batteryLow === true</code>: remove and return up to <code>batchSize</code> events whose <code>priority === "CRITICAL"</code> (preserving FIFO order), keeping <code>"NORMAL"</code> events queued for later!</li>
              </ul>
            </li>
          </ul>`,
        starterCode: `function createTelemetryBuffer({ maxEvents, batchSize }) {
  const queue = [];
  return {
    enqueue(event) { queue.push(event); },
    flushBatch(batteryLow = false) { return queue.splice(0, batchSize); },
    size() { return queue.length; }
  };
}`,
        exportNames: ["createTelemetryBuffer"],
        hints: [
          `Validate <code>Number.isSafeInteger(maxEvents) &amp;&amp; maxEvents &gt;= 1</code> and <code>Number.isSafeInteger(batchSize) &amp;&amp; batchSize &gt;= 1</code>.`,
          `Build a fresh <code>cleanProps</code> copy checking <code>SENSITIVE.has(k.toLowerCase()) ? "[REDACTED]" : v</code>; if <code>queue.length &gt;= maxEvents</code> call <code>queue.shift()</code> before pushing.`,
          `When <code>batteryLow === true</code>, partition <code>queue</code> in one pass: pull up to <code>batchSize</code> <code>"CRITICAL"</code> items into <code>flushed</code> and keep everything else in <code>remaining</code>!`,
        ],
        solutionNote: `This single clean module demonstrates four L5 Mobile SDK rubric points: caller immutability, pre-storage PII scrubbing, bounded ring quota, and battery-aware adaptive flushing.`,
        solutionCode: `const SENSITIVE = new Set(["email", "token", "password"]);

function scrubProps(props) {
  const out = {};
  for (const [k, v] of Object.entries(props || {})) {
    out[k] = SENSITIVE.has(k.toLowerCase()) ? "[REDACTED]" : v;
  }
  return out;
}

function createTelemetryBuffer({ maxEvents, batchSize } = {}) {
  if (
    !Number.isSafeInteger(maxEvents) || maxEvents < 1 ||
    !Number.isSafeInteger(batchSize) || batchSize < 1
  ) {
    throw new Error("Invalid buffer configuration");
  }
  let queue = [];

  function enqueue(event) {
    const clean = {
      id: event.id,
      priority: event.priority || "NORMAL",
      props: scrubProps(event.props),
    };
    if (queue.length >= maxEvents) {
      queue.shift();
    }
    queue.push(clean);
  }

  function flushBatch(batteryLow = false) {
    if (!batteryLow) {
      return queue.splice(0, batchSize);
    }
    const flushed = [];
    const kept = [];
    for (const item of queue) {
      if (item.priority === "CRITICAL" && flushed.length < batchSize) {
        flushed.push(item);
      } else {
        kept.push(item);
      }
    }
    queue = kept;
    return flushed;
  }

  function size() {
    return queue.length;
  }

  return { enqueue, flushBatch, size };
}`,
        tests: [
          {
            name: "Scrubs PII keys case-insensitively without mutating caller payload",
            run: ({ createTelemetryBuffer }, { assertEq }) => {
              const buf = createTelemetryBuffer({ maxEvents: 5, batchSize: 2 });
              const rawProps = { Email: "a@b.com", Token: "sec_1", screen: "Checkout" };
              buf.enqueue({ id: "e1", props: rawProps });
              assertEq(rawProps.Email, "a@b.com");
              const out = buf.flushBatch(false);
              assertEq(out[0].props, { Email: "[REDACTED]", Token: "[REDACTED]", screen: "Checkout" });
            },
          },
          {
            name: "Enforces bounded ring-buffer eviction when offline queue exceeds maxEvents",
            run: ({ createTelemetryBuffer }, { assertEq }) => {
              const buf = createTelemetryBuffer({ maxEvents: 2, batchSize: 5 });
              buf.enqueue({ id: "e1" });
              buf.enqueue({ id: "e2" });
              buf.enqueue({ id: "e3" });
              assertEq(buf.size(), 2);
              assertEq(buf.flushBatch(false).map((x) => x.id), ["e2", "e3"]);
            },
          },
          {
            name: "Battery-low mode flushes only CRITICAL events up to batchSize and holds NORMAL events",
            run: ({ createTelemetryBuffer }, { assertEq }) => {
              const buf = createTelemetryBuffer({ maxEvents: 10, batchSize: 2 });
              buf.enqueue({ id: "n1", priority: "NORMAL" });
              buf.enqueue({ id: "c1", priority: "CRITICAL" });
              buf.enqueue({ id: "c2", priority: "CRITICAL" });
              buf.enqueue({ id: "c3", priority: "CRITICAL" });
              assertEq(buf.flushBatch(true).map((x) => x.id), ["c1", "c2"]);
              assertEq(buf.size(), 2);
              assertEq(buf.flushBatch(false).map((x) => x.id), ["n1", "c3"]);
            },
          },
          {
            name: "Rejects invalid maxEvents or batchSize",
            run: ({ createTelemetryBuffer }, { assertThrows }) => {
              assertThrows(() => createTelemetryBuffer({ maxEvents: 0, batchSize: 2 }), "invalid");
            },
          },
        ],
      },
    ],
    quizzes: [
      {
        id: "l31-q1",
        tag: "Media Feed Caching",
        prompt: "In an Instagram-style Android feed, what should the L1 RAM cache and L2 Disk cache store respectively?",
        correctIndex: 1,
        summary: "L1 RAM stores downsampled decoded `Bitmap`s (fast draw); L2 Disk stores compressed WebP/AVIF bytes (space efficient).",
        options: [
          { text: "Persist uncompressed bitmaps on disk and URLs alone", why: "Raw 48MB bitmaps on disk waste 10–20× flash storage and slow down disk I/O." },
          { text: "Decoded bitmaps in RAM plus compressed disk files", why: "Avoids CPU re-decoding on scroll hits while keeping disk footprint compact via WebP/AVIF." },
          { text: "Large video blobs inside Android SavedState bundles now", why: "Crashes Binder IPC immediately; media belongs in memory/disk caches." },
          { text: "Base64 image strings inside plain SharedPreferences XML files", why: "Parses the entire XML into heap on startup and triggers severe ANRs and OOMs!" },
        ],
      },
      {
        id: "l31-q2",
        tag: "Cellular Radio Battery",
        prompt: "Why does batching 40 analytics events into 1 HTTP request save ~90% battery compared to 40 separate tiny POST requests?",
        correctIndex: 2,
        summary: "Every mobile HTTP transmission wakes the cellular modem into a high-power tail state for several seconds.",
        options: [
          { text: "JSON brackets consume extra battery per individual character", why: "CPU JSON serialization cost is negligible compared to cellular radio power draw." },
          { text: "OkHttp spawns forty new Linux processes per request", why: "OkHttp reuses a shared thread/connection pool inside one app process." },
          { text: "Avoids repeatedly waking cellular radio high-power tail states", why: "Waking the 5G/LTE radio once every 30–60s instead of every tap slashes modem energy drain." },
          { text: "Android refunds battery quota when payloads exceed kilobytes", why: "Hardware battery drain is physical radio power, not a synthetic refund." },
        ],
      },
      {
        id: "l31-q3",
        tag: "SDK Privacy & PII",
        prompt: "When designing a third-party crash or telemetry Android SDK, WHEN must PII scrubbing (`email`, `token`) execute?",
        correctIndex: 0,
        summary: "Scrub PII in memory *before* writing events to local disk so device storage never holds raw secrets.",
        options: [
          { text: "In memory before persisting events to local disk", why: "Prevents raw bearer tokens or emails from ever sitting unencrypted in crash/analytics files." },
          { text: "Only inside backend analytics dashboards thirty days later", why: "By then raw secrets have already leaked onto disk, logs, proxies, and ingestion buckets." },
          { text: "Only after uploading raw payloads over cleartext HTTP", why: "Exposes secrets in transit and on disk—both critical security failures." },
          { text: "Never on mobile devices because scrubbing crashes CPUs", why: "Key-name and bounded token redaction takes microseconds in Kotlin." },
        ],
      },
      {
        id: "l31-q4",
        tag: "Live Location Tracking",
        prompt: "In an Uber/DoorDash rider app showing a moving driver pin every 3 seconds, how do you render smooth 60fps pin motion without polling at 60 RPS?",
        correctIndex: 3,
        summary: "Interpolate (dead-reckon) position and bearing locally on the client between 2–4 second server GPS snapshots!",
        options: [
          { text: "Poll backend REST endpoints sixty times every second", why: "DDoSes backend servers and drains rider battery in minutes." },
          { text: "Freeze the map UI completely between three-second updates", why: "Produces jarring 3-second teleporting jumps instead of smooth motion." },
          { text: "Download entire city vector map tiles every second", why: "Map vector tiles cache locally; only tiny coordinate/bearing deltas stream live." },
          { text: "Interpolate position and bearing locally between server ticks", why: "Client animation smoothly tweens along the road segment between low-bandwidth 3s WebSocket ticks." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Fast-Fling Prefetch Cancellation", q: `"If a user flings rapidly past 80 posts in 1 second, how do you stop prefetched image downloads for rows 5..60 from starving rows 81..85?"` },
      { title: "Probe 2 · SDK Dependency Hygiene", q: `"If you publish an Android library SDK used by 500 apps, why is bundling heavy transitive dependencies (like Guava or a pinned Retrofit major version) dangerous?"` },
    ],
  },

  // ===================== L32 =====================
  {
    id: "lesson-32",
    num: "32",
    slug: "0032-junior-android-to-senior-leveling-defense",
    phaseLabel: "Phase 9 · System Design & Leveling",
    title: "Bridging Junior Android → Mid (L4) & Senior (L5): Technical Defense & Rollouts",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Stop accidental Junior (L3) down-leveling in its tracks. Master the C-I-T-E project defense framework, semantic-version feature flags, remote kill-switches, and auto-rollback guardrails.",
    sourceHtml: `<a href="../reference/system-design-cheat-sheet.html">Leveling Rubric &amp; Capstone Defense</a>`,
    stageGateNote: `Final Stage Gate: Run <a href="../mocks/m08-mobile-system-design-radio-live.html">Mock M08 (45-Min Mobile System Design)</a> and <a href="../mocks/m06-senior-cross-stack-grill.html">Mock M06 (Senior Cross-Stack Grill)</a>!`,
    conceptHtml: `
      <p>Many talented Junior Android developers pass the coding tests yet get **down-leveled from L5 to L4 (or L4 to L3)** because of *how* they talk about shipping software. Unlike web deployments (where <code>git revert</code> rolls back 100% of users in 60 seconds), **a bad Android APK shipped to 100% on Google Play cannot be un-installed from users' phones**—a Play Store hotfix review + user update adoption can take 48–96 hours!</p>
      <p>Speak like an L4/L5 engineer across every technical, system design, and behavioral project walkthrough using **two habits**:</p>
      <ul>
        <li><strong>1. Eliminate L3 Phrases → Use C-I-T-E Narration:</strong> Never say <em>"My tech lead designed it and I coded the Compose screen."</em> Frame every technical story (and your **<code>LedgerFlow</code>** capstone!) via **C-I-T-E**: **C**onstraint &amp; blast radius → **I**nvariant &amp; rejected alternative (<em>"Rejected EncryptedSharedPreferences and unguarded LWW..."</em>) → **T**elemetry, remote feature flag &amp; kill-switch → **E**nd-to-end outcome (crash-free rate, p95 latency, zero double-charges).</li>
        <li><strong>2. Always Ship Mobile Features Behind Remote Feature Flags + Semver Guards + Kill-Switches:</strong> Bucket users deterministically (<code>hash(userId) % 100 &lt; rolloutPct</code> so a user's UI never flickers on/off across app restarts!), compare semantic versions numerically (<code>"2.10.0" &gt; "2.9.0"</code>—never string comparison!), and auto-disable if crash rate crosses your SLO guardrail!</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">FeatureGate.kt · String-Semver &amp; Random-Flicker Bugs vs. Sticky Guardrail Rollout</span>
          <span class="badge badge-sage">Production Craft</span>
        </div>
        <pre><code><span class="tok-cmt">// Two classic mobile rollout bugs: "2.10.0" &lt; "2.9.0" lexicographically + Random() flickers UI every launch!</span>
<span class="tok-bad">fun isEnabled(appVer: String, minVer: String, pct: Int): Boolean =</span>
<span class="tok-bad">    appVer &gt;= minVer &amp;&amp; kotlin.random.Random.nextInt(100) &lt; pct</span>

<span class="tok-cmt">// Senior mobile gate: kill-switch first -&gt; crash SLO guardrail -&gt; numeric semver -&gt; sticky userId bucket</span>
<span class="tok-good">if (killSwitch || crashRatePct &gt; maxCrashRatePct) return false</span>
<span class="tok-good">if (compareSemver(appVer, minVer) &lt; 0) return false</span>
<span class="tok-good">return stickyBucket0To99(userId) &lt; rolloutPct</span></code></pre>
        <div class="code-caption">
          <strong>Instant Senior Android credibility:</strong> Calling out why mobile binaries require remote kill-switches (because Play Store binaries stay on devices!) and numeric semver comparison shows battle-tested mobile ownership.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Kotlin sticky user bucketing + numeric SemVer comparison for Android Remote Config gates
fun compareSemver(a: String, b: String): Int {
    val pa = a.split(".").map { it.toInt() }
    val pb = b.split(".").map { it.toInt() }
    for (i in 0 until maxOf(pa.size, pb.size)) {
        val diff = pa.getOrElse(i) { 0 }.compareTo(pb.getOrElse(i) { 0 })
        if (diff != 0) return diff
    }
    return 0
}

fun stickyBucket(userId: String): Int =
    (userId.fold(0) { acc, c -> (acc * 31 + c.code) and 0x7fffffff }) % 100`,
      java: `// Backend Feature-Flag Evaluation Service feeding Android /sync bootstrap config
public boolean evaluateFlag(FlagConfig cfg, String userId, String clientSemver, double liveCrashPct) {
    if (cfg.killSwitch() || liveCrashPct > cfg.maxCrashPct()) return false;
    if (Semver.compare(clientSemver, cfg.minAppVersion()) < 0) return false;
    int bucket = Math.floorMod(userId.hashCode(), 100);
    return bucket < cfg.rolloutPct();
}`,
      python: `# Python release guardrail evaluator (auto-halts rollout if crash-free SLO degrades)
def parse_semver(v: str) -> tuple[int, ...]:
    parts = tuple(int(p) for p in v.split("."))
    if len(parts) != 3 or any(x < 0 for x in parts):
        raise ValueError("Invalid semver")
    return parts`,
    },
    juniorTrap: `"When asked how I'd ship the new sync engine, I said 'merge to main and publish 100% to Play Store once unit tests pass.'"`,
    midSay: `"I'll gate the new sync engine behind a remote feature flag starting at 5% of users, monitor crash-free rate, and ramp to 100%."`,
    seniorSay: `"Because shipped Android binaries can't be rolled back instantly like web deploys, I'll ship behind a sticky userId-bucketed remote flag gated by numeric minAppVersion, pair it with an instant remote kill-switch falling back to legacy sync, and monitor p95 sync latency plus outbox failure rate."`,
    labs: [
      {
        id: "l32-lab-1-rollout-guard",
        title: "Lab 1: Build a Sticky Mobile Feature-Flag Evaluator (Kill-Switch + SemVer + Crash Guardrail)",
        badge: "Senior Rollout Craft",
        badgeClass: "badge-sage",
        filename: "rolloutGuard.js",
        promptHtml: `<p>Implement <code>evaluateRollout(ctx)</code> returning <code>{ enabled: boolean, reason: string }</code> for <code>{ userId, appVersion, minVersion, rolloutPct, killSwitch, crashRatePct, maxCrashRatePct }</code>:</p>
          <ul>
            <li>Validate non-empty <code>userId</code>, valid 3-part non-negative integer semvers <code>"X.Y.Z"</code> for both <code>appVersion</code> and <code>minVersion</code>, and <code>0 &lt;= rolloutPct &lt;= 100</code> (else throw <code>"invalid"</code>).</li>
            <li>Precedence order:
              <ol>
                <li><code>killSwitch === true</code> → <code>{ enabled: false, reason: "kill_switch" }</code></li>
                <li><code>crashRatePct &gt; maxCrashRatePct</code> → <code>{ enabled: false, reason: "crash_guardrail" }</code></li>
                <li>Numeric semver <code>appVersion &lt; minVersion</code> (e.g. <code>"2.9.0" &lt; "2.10.0"</code>!) → <code>{ enabled: false, reason: "version_too_old" }</code></li>
                <li>Compute deterministic sticky bucket: sum character codes of <code>userId</code> as <code>acc = (acc * 31 + userId.charCodeAt(i)) % 100000</code> across all chars, then <code>bucket = acc % 100</code>. If <code>bucket &lt; rolloutPct</code> → <code>{ enabled: true, reason: "rolled_out" }</code>, else <code>{ enabled: false, reason: "outside_bucket" }</code>.</li>
              </ol>
            </li>
          </ul>`,
        starterCode: `function evaluateRollout(ctx) {
  // Buggy L3 check: lexicographical semver ("2.10.0" < "2.9.0"!) + ignores killSwitch & crash SLO!
  if (ctx.appVersion < ctx.minVersion) return { enabled: false, reason: "version_too_old" };
  return { enabled: ctx.rolloutPct > 0, reason: "rolled_out" };
}`,
        exportNames: ["evaluateRollout"],
        hints: [
          `Write <code>parseSemver(s)</code> verifying <code>/^\\d+\\.\\d+\\.\\d+$/.test(s)</code> and returning <code>s.split(".").map(Number)</code>; compare major, then minor, then patch numerically!`,
          `Check <code>killSwitch</code> first, then <code>crashRatePct &gt; maxCrashRatePct</code>, then <code>cmpSemver(appVersion, minVersion) &lt; 0</code>.`,
          `Compute sticky bucket with <code>let acc = 0; for (let i = 0; i &lt; userId.length; i++) acc = (acc * 31 + userId.charCodeAt(i)) % 100000; const bucket = acc % 100;</code>.`,
        ],
        solutionNote: `Numeric SemVer comparison catches the infamous <code>"2.10.0" &lt; "2.9.0"</code> mobile release bug, and sticky hashing ensures a user never sees features appear and disappear randomly across app launches.`,
        solutionCode: `function parseSemver(v) {
  if (typeof v !== "string" || !/^\\d+\\.\\d+\\.\\d+$/.test(v)) {
    throw new Error("Invalid semver: " + v);
  }
  return v.split(".").map(Number);
}

function cmpSemver(a, b) {
  const pa = parseSemver(a);
  const pb = parseSemver(b);
  for (let i = 0; i < 3; i++) {
    if (pa[i] !== pb[i]) return pa[i] < pb[i] ? -1 : 1;
  }
  return 0;
}

function stickyBucket(userId) {
  let acc = 0;
  for (let i = 0; i < userId.length; i++) {
    acc = (acc * 31 + userId.charCodeAt(i)) % 100000;
  }
  return acc % 100;
}

function evaluateRollout(ctx) {
  if (
    !ctx ||
    typeof ctx.userId !== "string" || !ctx.userId.trim() ||
    !Number.isFinite(ctx.rolloutPct) || ctx.rolloutPct < 0 || ctx.rolloutPct > 100
  ) {
    throw new Error("Invalid rollout context");
  }
  // Validate both semvers upfront
  const verCmp = cmpSemver(ctx.appVersion, ctx.minVersion);

  if (ctx.killSwitch === true) {
    return { enabled: false, reason: "kill_switch" };
  }
  if (ctx.crashRatePct > ctx.maxCrashRatePct) {
    return { enabled: false, reason: "crash_guardrail" };
  }
  if (verCmp < 0) {
    return { enabled: false, reason: "version_too_old" };
  }
  return stickyBucket(ctx.userId) < ctx.rolloutPct
    ? { enabled: true, reason: "rolled_out" }
    : { enabled: false, reason: "outside_bucket" };
}`,
        tests: [
          {
            name: "Handles multi-digit SemVer accurately ('2.10.0' >= '2.9.0' and '2.8.9' < '2.9.0')",
            run: ({ evaluateRollout }, { assertEq }) => {
              const base = { userId: "u1", minVersion: "2.9.0", rolloutPct: 100, killSwitch: false, crashRatePct: 0.1, maxCrashRatePct: 0.5 };
              assertEq(evaluateRollout({ ...base, appVersion: "2.10.0" }), { enabled: true, reason: "rolled_out" });
              assertEq(evaluateRollout({ ...base, appVersion: "2.8.9" }), { enabled: false, reason: "version_too_old" });
            },
          },
          {
            name: "Enforces killSwitch and crashRatePct SLO auto-rollback before rollout bucketing",
            run: ({ evaluateRollout }, { assertEq }) => {
              const base = { userId: "u1", appVersion: "3.0.0", minVersion: "2.0.0", rolloutPct: 100, killSwitch: false, crashRatePct: 0.2, maxCrashRatePct: 0.5 };
              assertEq(evaluateRollout({ ...base, killSwitch: true, crashRatePct: 0.9 }), { enabled: false, reason: "kill_switch" });
              assertEq(evaluateRollout({ ...base, crashRatePct: 0.8 }), { enabled: false, reason: "crash_guardrail" });
            },
          },
          {
            name: "Sticky bucketing stays deterministic across repeated launches and respects 0% / 100%",
            run: ({ evaluateRollout }, { assertEq }) => {
              const mk = (pct) => ({ userId: "user_42", appVersion: "2.9.0", minVersion: "2.9.0", rolloutPct: pct, killSwitch: false, crashRatePct: 0.1, maxCrashRatePct: 0.5 });
              assertEq(evaluateRollout(mk(0)), { enabled: false, reason: "outside_bucket" });
              assertEq(evaluateRollout(mk(100)), { enabled: true, reason: "rolled_out" });
              assertEq(evaluateRollout(mk(35)), evaluateRollout(mk(35)));
            },
          },
          {
            name: "Rejects malformed semvers or invalid rolloutPct",
            run: ({ evaluateRollout }, { assertThrows }) => {
              assertThrows(() => evaluateRollout({ userId: "u1", appVersion: "2.9", minVersion: "2.0.0", rolloutPct: 50, killSwitch: false, crashRatePct: 0, maxCrashRatePct: 1 }), "invalid");
              assertThrows(() => evaluateRollout({ userId: "u1", appVersion: "2.9.0", minVersion: "2.0.0", rolloutPct: 150, killSwitch: false, crashRatePct: 0, maxCrashRatePct: 1 }), "invalid");
            },
          },
        ],
      },
    ],
    quizzes: [
      {
        id: "l32-q1",
        tag: "Mobile Release Reality",
        prompt: "Why are remote feature flags and kill-switches even MORE critical on Android than on server-rendered web apps?",
        correctIndex: 2,
        summary: "Shipped APKs live on user devices—you cannot `git revert` an installed mobile binary instantly!",
        options: [
          { text: "Android compilers delete unit tests from release builds", why: "ProGuard/R8 strips test code normally; binary distribution latency is the real reason." },
          { text: "Google Play forbids uploading bugfix patches after launch", why: "Play Store allows updates, but review + user download adoption takes days." },
          { text: "Shipped mobile APKs cannot revert instantly without flags", why: "A remote kill-switch disables a crashing code path in minutes without waiting days for APK updates." },
          { text: "Kotlin bytecode executes much slower without feature flags", why: "Feature flags have zero runtime speed benefit; operational blast-radius control is the win." },
        ],
      },
      {
        id: "l32-q2",
        tag: "Sticky Bucketing",
        prompt: "Why must a 25% feature rollout hash a stable `userId` (`hash(userId) % 100 < 25`) rather than calling `Random.nextInt(100) < 25` on each app open?",
        correctIndex: 0,
        summary: "Random rolls flip features on and off every launch, corrupting local Room state and confusing users!",
        options: [
          { text: "Prevents jarring UI and schema flips across launches", why: "Deterministic user hashing keeps each user consistently in or out as you ramp 5% → 25% → 100%." },
          { text: "Random generators require root hardware permissions on Android", why: "`kotlin.random.Random` requires zero permissions; UX/state consistency is the requirement." },
          { text: "Hashing userId encrypts network traffic without using TLS", why: "Bucketing hashes are non-cryptographic modulo math, unrelated to TLS transport security." },
          { text: "Modulo arithmetic compresses APK download size by half", why: "A 3-line hash has zero impact on APK binary size." },
        ],
      },
      {
        id: "l32-q3",
        tag: "L3 -> L5 Framing",
        prompt: "When walking a hiring manager or Senior interviewer through `LedgerFlow` or a past Android project, which opening signals L4/L5 ownership?",
        correctIndex: 1,
        summary: "Lead with C-I-T-E: business/device constraint, invariant + rejected trade-off, rollout guardrail, and measurable outcome.",
        options: [
          { text: "Recite every library dependency inside your Gradle script", why: "Reciting library names sounds L3; senior interviewers grade constraints and trade-offs." },
          { text: "Frame constraints, invariants, rejected paths, and clear metrics", why: "C-I-T-E immediately demonstrates architectural ownership rather than ticket-taking." },
          { text: "Explain how your manager chose every architecture path", why: "Passively disclaiming all technical reasoning caps your evaluation at Junior L3." },
          { text: "Claim your initial design involved zero engineering tradeoffs", why: "Every real engineering design has trade-offs; claiming perfection destroys senior credibility." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · C-I-T-E Rehearsal on LedgerFlow", q: `"Deliver a 60-second C-I-T-E pitch for LedgerFlow out loud right now: Constraint, Invariant + Rejected Alternative, Telemetry/Rollout, and End-to-End proof."` },
      { title: "Probe 2 · Final Dress Rehearsal", q: `"You've completed all 32 lessons! Open Mock M08 (Mobile System Design) and Mock M06 (Cross-Stack Senior Grill) to complete your full-loop simulation."` },
    ],
  },
];
