/* Phase 5 (L18-L20) and Phase 6 Playbooks (L21-L24) */
module.exports = [
  // ===================== L18 =====================
  {
    id: "lesson-18",
    num: "18",
    slug: "0018-eliminating-quadratic-and-n-plus-one",
    phaseLabel: "Phase 5 · Scale & Optimization",
    title: "Eliminating O(n²) Regressions & Hibernate N+1 Lookups",
    levelLabel: "Mid L4 + Senior L5",
    lead: "AI loves writing `list.find()` inside a loop and lazy JPA getters inside a controller loop. Spot both instantly and trade tiny memory for linear speed.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Audit Sheet: Spring Boot &amp; Scale Traps</a>`,
    conceptHtml: `
      <p>The two most common Phase 3 performance wins across backend &amp; mobile interviews:</p>
      <ul>
        <li><strong>In-memory <code>O(n²) → O(n)</code>:</strong> Replace repeated <code>.find()</code> / <code>.includes()</code> / <code>.contains()</code> inside loops with a pre-indexed <code>Map</code> or <code>Set</code>.</li>
        <li><strong>Database N+1 → 1 query:</strong> In Spring Data JPA, fetching 100 orders then accessing <code>order.getItems()</code> lazily fires <strong>101 SQL queries</strong>. Fix with <code>JOIN FETCH</code>, <code>@EntityGraph</code>, or batched <code>IN (:ids)</code> lookup.</li>
      </ul>`,
    langTabs: {
      java: `// Fix Hibernate N+1 in one line using JOIN FETCH or @EntityGraph!
@Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.tenantId = :tid")
List<Order> findWithItemsByTenant(@Param("tid") String tenantId);`,
      kotlin: `// Android: build lookup Map once instead of O(n*m) nested find inside Compose
val userById = remember(users) { users.associateBy { it.id } }`,
      python: `# O(n^2) trap: if item_id in list_of_ids:
# O(n) fix: precompute set once!
blocked_set = set(blocked_ids)
allowed = [u for u in users if u["id"] not in blocked_set]`,
    },
    midSay: `"I'll index the users by ID in a Map so enrichment runs in O(n) instead of O(n²)."`,
    seniorSay: `"In memory this is O(n*m) from nested scans; against Postgres it's the exact same N+1 pattern. I'll pre-index with a Map/batch query and explain the extra O(n) space trade-off."`,
    labs: [
      {
        id: "l18-lab-1-enrich-linear",
        title: "Lab 1: Refactor O(n·m) Join Into O(n + m) Hash Index",
        badge: "Phase 3 · Scale",
        badgeClass: "badge-plum",
        filename: "enrich.js",
        promptHtml: `<p>Refactor <code>attachOwners(orders, users)</code> to return new order objects with <code>ownerName</code> (default <code>"Unknown"</code> if missing) in <strong><code>O(n + m)</code></strong> time without mutating inputs.</p>`,
        starterCode: `function attachOwners(orders, users) {
  // Currently O(n * m) — replace nested .find() with a Map index!
  return orders.map((o) => {
    const u = users.find((user) => user.id === o.ownerId);
    return { ...o, ownerName: u ? u.name : "Unknown" };
  });
}`,
        exportNames: ["attachOwners"],
        hints: [
          `Build <code>const userMap = new Map(users.map((u) =&gt; [u.id, u.name]));</code> once before mapping orders.`,
          `Check <code>userMap.has(o.ownerId) ? userMap.get(o.ownerId) : "Unknown"</code>.`,
        ],
        solutionNote: `Passes 50,000-row benchmark in milliseconds; the nested version stalls dramatically.`,
        solutionCode: `function attachOwners(orders, users) {
  const byId = new Map();
  for (const u of users) {
    byId.set(u.id, u.name);
  }
  return orders.map((o) => ({
    ...o,
    ownerName: byId.has(o.ownerId) ? byId.get(o.ownerId) : "Unknown",
  }));
}`,
        tests: [
          { name: "Joins owners and defaults missing owner to Unknown", run: ({ attachOwners }, { assertEq }) => assertEq(attachOwners([{ id: 1, ownerId: "u1" }, { id: 2, ownerId: "u9" }], [{ id: "u1", name: "Ada" }]), [{ id: 1, ownerId: "u1", ownerName: "Ada" }, { id: 2, ownerId: "u9", ownerName: "Unknown" }]) },
          { name: "Runs in linear O(n + m) time (no nested scans)", run: ({ attachOwners }, { assertEq }) => {
            let reads = 0;
            const users = Array.from({ length: 200 }, (_, i) => {
              const u = { name: "User" + i };
              Object.defineProperty(u, "id", { enumerable: true, get() { reads++; return "u" + i; } });
              return u;
            });
            const orders = Array.from({ length: 200 }, (_, i) => ({ id: i, ownerId: "u" + (199 - i) }));
            const res = attachOwners(orders, users);
            assertEq(res.length, 200);
            assertEq(res[0].ownerName, "User199");
            if (reads > 400) throw new Error(`Expected O(n + m) reads (<= 400), got ${reads} — nested scan detected!`);
          }},
          { name: "Does not mutate original order objects", run: ({ attachOwners }, { assertEq }) => {
            const o = { id: 1, ownerId: "u1" };
            attachOwners([o], [{ id: "u1", name: "Ada" }]);
            assertEq("ownerName" in o, false);
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l18-q1",
        tag: "Spring Boot N+1",
        prompt: "Your Spring endpoint loads 100 orders via `findAll()`, then loops calling `order.getLineItems().size()` (LAZY). How many SQL queries run?",
        correctIndex: 2,
        summary: "Classic Hibernate N+1: 1 query for parents + N queries for children.",
        options: [
          { text: "Exactly one joined query executes against the database", why: "Lazy associations are NOT fetched in the initial SELECT unless explicitly requested." },
          { text: "Two queries run fetching every child row together", why: "Hibernate only batches like this when @BatchSize or IN-fetch is explicitly configured." },
          { text: "One hundred and one separate SQL queries execute", why: "1 query selects 100 orders, then each lazy collection triggers its own SELECT query." },
          { text: "Zero queries run because JPA caches everything forever", why: "Hibernate's L1 cache only caches within the current transaction after rows are loaded." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Pagination + JOIN FETCH", q: `"Why does combining JOIN FETCH on a collection with Spring Pageable cause in-memory pagination warnings?"` },
      { title: "Probe 2 · Trade-off", q: `"When might an O(n·m) scan actually beat allocating a HashMap?"` },
    ],
  },

  // ===================== L19 =====================
  {
    id: "lesson-19",
    num: "19",
    slug: "0019-lru-ttl-cache-and-rate-limiters",
    phaseLabel: "Phase 5 · Scale & Optimization",
    title: "Core Primitives: LRU/TTL Cache & Rate Limiters",
    levelLabel: "Senior L5 Focus",
    lead: "Two evergreen AI-assisted interview favorites across Atlassian, Meta, Stripe, and Android/Spring systems: bounded LRU/TTL caches and clock-injected rate limiters.",
    sourceHtml: `<a href="https://www.hellointerview.com/practice/ai-coding" target="_blank" rel="noopener">Hello Interview: LRU Cache Archetype</a>`,
    conceptHtml: `
      <p><strong>Key invariants interviewers probe:</strong></p>
      <ul>
        <li><strong>LRU Cache:</strong> <code>O(1)</code> <code>get</code> and <code>put</code> using insertion-ordered map (<code>LinkedHashMap</code> in Java, <code>OrderedDict</code> in Python, <code>Map</code> in JS). Remember: updating an existing key refreshes recency and must <em>not</em> falsely evict another key!</li>
        <li><strong>TTL Expiry:</strong> Check expiry lazily on <code>get</code> using an injected clock (no background timer thread needed in unit tests!).</li>
      </ul>`,
    langTabs: {
      java: `// Java LinkedHashMap supports access-order LRU cleanly!
new LinkedHashMap<K, V>(capacity, 0.75f, true) {
  @Override protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
    return size() > capacity;
  }
};`,
      kotlin: `// Android uses androidx.collection.LruCache<K, V> — beware thread safety & sizeOf()!`,
      python: `from collections import OrderedDict
class LruCache:
    def __init__(self, cap: int):
        self.cap, self.data = cap, OrderedDict()`,
    },
    midSay: `"I'll use an insertion-ordered Map so both get and put stay O(1) while tracking recency."`,
    seniorSay: `"Using Map insertion order gives O(1) get/put without fragile manual doubly-linked-list pointers. I'll also inject the clock for deterministic TTL testing and discuss periodic sweep memory bounds."`,
    labs: [
      {
        id: "l19-lab-1-lru-ttl",
        title: "Lab 1: Implement O(1) LRU Cache with Optional TTL & Injected Clock",
        badge: "Core Primitive",
        badgeClass: "badge-plum",
        filename: "lruCache.js",
        promptHtml: `<p>Implement <code>createLruCache(capacity, nowFn = () =&gt; Date.now())</code> returning <code>{ get(key), put(key, value, ttlMs) }</code>:</p>
          <ul>
            <li>Throw <code>"invalid"</code> if <code>capacity &lt; 1</code>.</li>
            <li><code>get(key)</code> returns <code>undefined</code> if missing or expired (<code>nowFn() &gt;= expiresAt</code>; delete expired entry). Otherwise marks key as <strong>most recently used</strong> and returns value.</li>
            <li><code>put(key, value, ttlMs)</code> sets/updates key as most recently used. If updating an existing key, do <strong>not</strong> evict another entry! If inserting a new key when full, evict the <strong>least recently used</strong> key.</li>
          </ul>`,
        starterCode: `function createLruCache(capacity, nowFn = () => Date.now()) {
  if (capacity < 1) throw new Error("Invalid capacity");
  const map = new Map();
  return {
    get(key) { return map.get(key)?.value; },
    put(key, value, ttlMs) { map.set(key, { value, expiresAt: ttlMs ? nowFn() + ttlMs : Infinity }); }
  };
}`,
        exportNames: ["createLruCache"],
        hints: [
          `To mark a key most-recently-used in JS <code>Map</code>: <code>map.delete(key); map.set(key, entry);</code>.`,
          `On eviction: <code>const oldestKey = map.keys().next().value; map.delete(oldestKey);</code>.`,
          `Handle <code>ttlMs === 0</code> carefully (check <code>typeof ttlMs === "number"</code>, not truthiness!).`,
        ],
        solutionNote: `Clean <code>O(1)</code> LRU + TTL with clock injection—zero flaky <code>setTimeout</code> tests.`,
        solutionCode: `function createLruCache(capacity, nowFn = () => Date.now()) {
  if (!Number.isSafeInteger(capacity) || capacity < 1) {
    throw new Error("Invalid capacity");
  }
  const map = new Map();

  function get(key) {
    if (!map.has(key)) return undefined;
    const entry = map.get(key);
    if (nowFn() >= entry.expiresAt) {
      map.delete(key);
      return undefined;
    }
    map.delete(key);
    map.set(key, entry);
    return entry.value;
  }

  function put(key, value, ttlMs) {
    const expiresAt = typeof ttlMs === "number" ? nowFn() + ttlMs : Infinity;
    if (map.has(key)) {
      map.delete(key);
    } else if (map.size >= capacity) {
      const oldestKey = map.keys().next().value;
      map.delete(oldestKey);
    }
    map.set(key, { value, expiresAt });
  }

  return { get, put };
}`,
        tests: [
          { name: "Evicts least recently used key (respecting get refresh)", run: ({ createLruCache }, { assertEq }) => {
            const c = createLruCache(2, () => 0);
            c.put("a", 1); c.put("b", 2);
            assertEq(c.get("a"), 1); // refreshes a
            c.put("c", 3); // evicts b
            assertEq(c.get("b"), undefined);
            assertEq(c.get("a"), 1);
            assertEq(c.get("c"), 3);
          }},
          { name: "Updating existing key does NOT evict another entry", run: ({ createLruCache }, { assertEq }) => {
            const c = createLruCache(2, () => 0);
            c.put("a", 1); c.put("b", 2);
            c.put("a", 10);
            assertEq(c.get("b"), 2);
            assertEq(c.get("a"), 10);
          }},
          { name: "Respects deterministic TTL expiry including ttlMs = 0", run: ({ createLruCache }, { assertEq }) => {
            let t = 100;
            const c = createLruCache(2, () => t);
            c.put("x", 42, 50);
            t = 149; assertEq(c.get("x"), 42);
            t = 150; assertEq(c.get("x"), undefined);
            c.put("z", 7, 0);
            assertEq(c.get("z"), undefined);
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l19-q1",
        tag: "Cache Correctness",
        prompt: "A bounded LRU cache (`capacity = 2`) holds `{a, b}`. A caller runs `put('a', 99)` and a buggy implementation evicts `'a'` or `'b'`. Why did that happen?",
        correctIndex: 1,
        summary: "Checking size before handling existing-key update triggers false eviction.",
        options: [
          { text: "Hash maps cannot overwrite values for existing string keys", why: "Maps overwrite existing keys trivially; the bug is eviction ordering." },
          { text: "It checked capacity before verifying if key already existed", why: "Always update/delete an existing key first; only evict when inserting a brand new key at capacity." },
          { text: "Least recently used means evicting newest inserted key always", why: "That describes LIFO, not LRU." },
          { text: "Garbage collectors randomly drop keys from active cache maps", why: "Strong references inside Map are never garbage-collected while still present." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Memory Leak", q: `"With lazy TTL checks only on get(), what happens if millions of keys expire and are never read again?"` },
      { title: "Probe 2 · Concurrency", q: `"In Java, LinkedHashMap is NOT thread-safe. How would you protect it under Spring Boot traffic?"` },
    ],
  },

  // ===================== L20 =====================
  {
    id: "lesson-20",
    num: "20",
    slug: "0020-streaming-cursor-pagination-and-memory",
    phaseLabel: "Phase 5 · Scale & Optimization",
    title: "Streaming, Cursor Pagination & Bounded Memory",
    levelLabel: "Senior L5 Focus",
    lead: "Offset pagination drifts and duplicates rows under live inserts, and loading 10M rows into memory crashes pods and Android devices. Master cursor pagination.",
    sourceHtml: `<a href="../mocks/m01-android-mid-feed-cache.html">Practiced in Mock M01 (Android Feed Pagination)</a>`,
    conceptHtml: `
      <p><strong>Offset vs. Keyset (Cursor) Pagination:</strong></p>
      <ul>
        <li><code>OFFSET 10000 LIMIT 20</code> scans and discards 10,000 rows <em>and</em> duplicates/skips items whenever a new row arrives!</li>
        <li><strong>Keyset cursor:</strong> <code>WHERE (created_at, id) &lt; (:cursorTime, :cursorId) ORDER BY created_at DESC, id DESC LIMIT :pageSize + 1</code>. Fetching <code>limit + 1</code> tells you <code>hasNext</code> with zero extra <code>COUNT(*)</code> query!</li>
      </ul>`,
    langTabs: {
      java: `// Fetch limit + 1 rows to compute hasNext cleanly without COUNT(*)!
List<Event> rows = repo.findNextPage(cursorTime, cursorId, PageRequest.of(0, limit + 1));
boolean hasNext = rows.size() > limit;
List<Event> page = hasNext ? rows.subList(0, limit) : rows;`,
      kotlin: `// Android Paging 3 / custom cursor feed: deduplicate by stable id on refresh!`,
      python: `# Bounded memory generator: never materialize 10M log lines into a list!
def iter_errors(lines):
    for line in lines:
        if "ERROR" in line:
            yield line`,
    },
    midSay: `"I'll fetch limit + 1 rows so I know if there's another page without running a separate COUNT query."`,
    seniorSay: `"Offset pagination degrades linearly and skips rows under concurrent writes. A composite (timestamp, id) cursor handles ties deterministically in O(log n) index seek time."`,
    labs: [
      {
        id: "l20-lab-1-cursor-page",
        title: "Lab 1: Implement Deterministic Tie-Safe Cursor Pagination",
        badge: "Cursor Pagination",
        badgeClass: "badge-plum",
        filename: "cursor.js",
        promptHtml: `<p>Implement <code>paginateCursor(items, { cursor, limit })</code> over <code>{ id, ts }</code> sorted <strong>ascending by <code>ts</code>, tie-broken ascending by <code>id</code></strong>:</p>
          <ul>
            <li>Cursor is <code>null</code>/<code>undefined</code> for first page, or <code>{ ts, id }</code> representing the last item already seen.</li>
            <li>Return only items strictly <em>after</em> the cursor: <code>item.ts &gt; c.ts || (item.ts === c.ts &amp;&amp; item.id &gt; c.id)</code>.</li>
            <li>Use the <code>limit + 1</code> trick to set <code>hasNext</code> and return <code>{ data, nextCursor, hasNext }</code> (where <code>nextCursor</code> is <code>{ ts, id }</code> of last returned item if <code>hasNext</code> is true, else <code>null</code>).</li>
          </ul>`,
        starterCode: `function paginateCursor(items, { cursor = null, limit = 2 } = {}) {
  return { data: [], nextCursor: null, hasNext: false };
}`,
        exportNames: ["paginateCursor"],
        hints: [
          `Sort a shallow copy: <code>[...items].sort((a, b) =&gt; a.ts - b.ts || (a.id &lt; b.id ? -1 : a.id &gt; b.id ? 1 : 0))</code>.`,
          `Filter strictly after cursor, take <code>slice(0, limit + 1)</code>, then set <code>hasNext = slice.length &gt; limit</code>.`,
        ],
        solutionNote: `Zero skipped rows and zero duplicate rows even when multiple events share the exact same millisecond timestamp!`,
        solutionCode: `function paginateCursor(items, { cursor = null, limit = 2 } = {}) {
  if (!Number.isSafeInteger(limit) || limit < 1) throw new Error("Invalid limit");
  const sorted = [...items].sort(
    (a, b) => a.ts - b.ts || (a.id < b.id ? -1 : a.id > b.id ? 1 : 0)
  );
  const filtered = cursor
    ? sorted.filter((it) => it.ts > cursor.ts || (it.ts === cursor.ts && it.id > cursor.id))
    : sorted;
  const extra = filtered.slice(0, limit + 1);
  const hasNext = extra.length > limit;
  const data = hasNext ? extra.slice(0, limit) : extra;
  const last = data.length > 0 ? data[data.length - 1] : null;
  const nextCursor = hasNext && last ? { ts: last.ts, id: last.id } : null;
  return { data, nextCursor, hasNext };
}`,
        tests: [
          { name: "Handles tied timestamps without skipping or duplicating items", run: ({ paginateCursor }, { assertEq }) => {
            const items = [{ id: "b", ts: 10 }, { id: "a", ts: 10 }, { id: "c", ts: 10 }, { id: "d", ts: 11 }];
            const p1 = paginateCursor(items, { limit: 2 });
            assertEq(p1.data.map((x) => x.id), ["a", "b"]);
            assertEq(p1.hasNext, true);
            const p2 = paginateCursor(items, { cursor: p1.nextCursor, limit: 2 });
            assertEq(p2.data.map((x) => x.id), ["c", "d"]);
            assertEq(p2.hasNext, false);
            assertEq(p2.nextCursor, null);
          }},
          { name: "Empty dataset returns empty page and null cursor", run: ({ paginateCursor }, { assertEq }) => assertEq(paginateCursor([], { limit: 3 }), { data: [], nextCursor: null, hasNext: false }) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l20-q1",
        tag: "Pagination",
        prompt: "Why does a cursor built solely from `created_at` (without `id`) lose rows in high-throughput APIs?",
        correctIndex: 0,
        summary: "Composite (timestamp, id) tie-breaking eliminates duplicate/skipped rows.",
        options: [
          { text: "Rows sharing one millisecond get skipped on next page", why: "Using `created_at > lastTs` skips tied rows; adding `id` makes ordering strictly unique." },
          { text: "Databases refuse to index any columns holding timestamp integers", why: "Timestamps are commonly B-tree indexed; uniqueness on ties is the issue." },
          { text: "JSON cannot serialize integer timestamps larger than one thousand", why: "JSON handles epoch milliseconds easily (beware 64-bit longs in JS beyond 2^53)." },
          { text: "OFFSET queries automatically switch to a random sorting order", why: "Both need a deterministic unique ORDER BY tie-breaker." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Composite Index", q: `"What SQL index backs WHERE (created_at, id) < (?, ?) ORDER BY created_at DESC, id DESC?"` },
      { title: "Probe 2 · Android Scroll", q: `"How does cursor drift show up visually inside an Android RecyclerView/LazyColumn feed?"` },
    ],
  },

  // ===================== L21 =====================
  {
    id: "lesson-21",
    num: "21",
    slug: "0021-meta-coderpad-playbook",
    phaseLabel: "Phase 6 · Live Loop Playbooks",
    title: "Playbook: Meta-Style Multi-File CoderPad Rounds",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Exact pacing blueprint for Meta's 60-minute AI-enabled CoderPad round (left file tree, center editor, right problem + chat-only model picker).",
    sourceHtml: `<a href="https://www.hellointerview.com/practice/ai-coding" target="_blank" rel="noopener">Hello Interview: Meta AI-Enabled Guide</a>`,
    conceptHtml: `
      <ul>
        <li><strong>Remember:</strong> In chat-only sandboxes, the AI reads your repo context but <em>cannot edit files directly</em>—you apply and review every line.</li>
        <li><strong>Time budget:</strong> Min 0–4 read repo &amp; run tests · Min 4–18 Phase 1 bug fix · Min 18–42 Phase 2 feature · Min 42–56 Phase 3 optimize/edge cases · Min 56–60 summary &amp; trade-offs.</li>
        <li><strong>Don't forget:</strong> Meta still commonly pairs this with 1 traditional <strong>AI-free</strong> coding round—keep L24 habits sharp!</li>
      </ul>`,
    midSay: `"Tests pass for Phase 1; before jumping into Phase 2, let me summarize my fix and confirm our interface contract."`,
    seniorSay: `"I'm checkpointing a clean green test run every 10 minutes so even if Phase 3 scales up sharply, we always ship a verified, production-clean state."`,
    labs: [
      {
        id: "l21-lab-1-checkpoint-timer",
        title: "Lab 1: Pacing Analyzer for a 60-Min Three-Phase Arc",
        badge: "Loop Playbook",
        badgeClass: "badge-teal",
        filename: "pacing.js",
        promptHtml: `<p>Implement <code>checkPacing({ triageMin, phase1Min, phase2Min, phase3Min })</code> returning <code>{ status, warnings }</code>:</p>
          <ul>
            <li>Sum total minutes. Warn <code>"over_budget"</code> if total &gt; 60.</li>
            <li>Warn <code>"skipped_triage"</code> if <code>triageMin &lt; 2</code>.</li>
            <li>Warn <code>"rushed_phase3"</code> if <code>phase3Min &lt; 10</code>.</li>
            <li><code>status</code> is <code>"on_track"</code> if <code>warnings.length === 0</code>, else <code>"adjust"</code>.</li>
          </ul>`,
        starterCode: `function checkPacing(splits) {
  return { status: "on_track", warnings: [] };
}`,
        exportNames: ["checkPacing"],
        hints: [`Collect warnings into an array in order: <code>"over_budget"</code>, <code>"skipped_triage"</code>, <code>"rushed_phase3"</code>.`],
        solutionNote: `Internalizing pacing stops you from spending 35 minutes polishing Phase 1.`,
        solutionCode: `function checkPacing({ triageMin, phase1Min, phase2Min, phase3Min }) {
  const warnings = [];
  const total = triageMin + phase1Min + phase2Min + phase3Min;
  if (total > 60) warnings.push("over_budget");
  if (triageMin < 2) warnings.push("skipped_triage");
  if (phase3Min < 10) warnings.push("rushed_phase3");
  return { status: warnings.length === 0 ? "on_track" : "adjust", warnings };
}`,
        tests: [
          { name: "Balanced 4/14/24/16 plan is on_track", run: ({ checkPacing }, { assertEq }) => assertEq(checkPacing({ triageMin: 4, phase1Min: 14, phase2Min: 24, phase3Min: 16 }), { status: "on_track", warnings: [] }) },
          { name: "Flags skipped triage, rushed phase 3, and over budget", run: ({ checkPacing }, { assertEq }) => assertEq(checkPacing({ triageMin: 0, phase1Min: 30, phase2Min: 30, phase3Min: 5 }), { status: "adjust", warnings: ["over_budget", "skipped_triage", "rushed_phase3"] }) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l21-q1",
        tag: "Meta Pacing",
        prompt: "You hit minute 25 of a 60-minute Meta-style AI round and Phase 1 still passes 8/9 tests. What is the smartest move?",
        correctIndex: 1,
        summary: "Time-box debugging and use targeted hypotheses to stay on pace.",
        options: [
          { text: "Spend thirty more minutes refactoring all variable names everywhere", why: "Cosmetic renames burn Phase 2/3 completely while adding zero functional score." },
          { text: "Isolate that one assertion now and confirm phase move", why: "Check in with the interviewer, nail the root cause quickly, and protect time for Phases 2 and 3." },
          { text: "Delete the failing unit test and claim complete success", why: "Automatic integrity and engineering-judgment red flag." },
          { text: "Start a brand new project folder from scratch again", why: "Throws away 25 minutes of progress and leaves nothing finished." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Checkpoints", q: `"Why should you run the test suite every time you finish one logical change?"` },
      { title: "Probe 2 · Final 3 Minutes", q: `"What 3 sentences should you deliver when wrapping up a CoderPad AI round?"` },
    ],
  },

  // ===================== L22 =====================
  {
    id: "lesson-22",
    num: "22",
    slug: "0022-canva-shopify-byoe-playbook",
    phaseLabel: "Phase 6 · Live Loop Playbooks",
    title: "Playbook: Canva & Shopify Open-AI / BYOE Rounds",
    levelLabel: "Mid L4 + Senior L5",
    lead: "When you can use Cursor, Copilot, or Claude freely in your own IDE, everyone ships fast. You win on clarity, architecture, code review, and trade-off defense.",
    sourceHtml: `<a href="https://www.canva.dev/blog/engineering/" target="_blank" rel="noopener">Canva Engineering: Mandatory AI Policy</a>`,
    conceptHtml: `
      <p>Prepare your <strong>BYOE setup</strong> before interview day: clean empty starter workspace, fast test runner (Gradle/JUnit or Python unittest), font size readable on Zoom, notifications OFF, and transparent AI chat visible on screen.</p>`,
    midSay: `"Here's the simple structure I'm scaffolding first—I'll ask Cursor for the boilerplate DTOs while I double-check the permission rules."`,
    seniorSay: `"Since AI removes typing friction, let's invest 3 minutes upfront aligning on ACL inheritance and failure states before generating code, then reserve 10 minutes to stress-test edge cases and discuss prod hardening."`,
    labs: [
      {
        id: "l22-lab-1-acl-check",
        title: "Lab 1: Permission Inheritance Check (Canva/Fileshare Archetype)",
        badge: "BYOE Archetype",
        badgeClass: "badge-sage",
        filename: "acl.js",
        promptHtml: `<p>Implement <code>canRead(nodeId, userId, nodes)</code> for a folder tree where each node is <code>{ parentId: string|null, readers: string[], blocked: string[] }</code>. Rule: explicit <code>blocked</code> on a node or any closer ancestor overrides inherited <code>readers</code>! Guard against cycles in <code>parentId</code>.</p>`,
        starterCode: `function canRead(nodeId, userId, nodes) {
  return false;
}`,
        exportNames: ["canRead"],
        hints: [
          `Walk from <code>nodeId</code> upward using <code>parentId</code> with a <code>visited</code> Set.`,
          `At each node: if <code>node.blocked.includes(userId)</code> return <code>false</code> immediately; if <code>node.readers.includes(userId)</code> return <code>true</code> immediately.`,
        ],
        solutionNote: `Closest-node-wins precedence (explicit deny beats inherited allow) is a classic Canva/Shopify/Fileshare requirement.`,
        solutionCode: `function canRead(nodeId, userId, nodes) {
  const visited = new Set();
  let currId = nodeId;
  while (currId && !visited.has(currId)) {
    visited.add(currId);
    const node = nodes[currId];
    if (!node) return false;
    if ((node.blocked || []).includes(userId)) return false;
    if ((node.readers || []).includes(userId)) return true;
    currId = node.parentId;
  }
  return false;
}`,
        tests: [
          { name: "Inherits read access from parent folder", run: ({ canRead }, { assertEq }) => assertEq(canRead("file1", "ada", { root: { parentId: null, readers: ["ada"], blocked: [] }, file1: { parentId: "root", readers: [], blocked: [] } }), true) },
          { name: "Closer explicit block overrides parent read grant", run: ({ canRead }, { assertEq }) => assertEq(canRead("file1", "ada", { root: { parentId: null, readers: ["ada"], blocked: [] }, file1: { parentId: "root", readers: [], blocked: ["ada"] } }), false) },
          { name: "Handles cyclic parentId safely", run: ({ canRead }, { assertEq }) => assertEq(canRead("a", "ada", { a: { parentId: "b", readers: [], blocked: [] }, b: { parentId: "a", readers: [], blocked: [] } }), false) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l22-q1",
        tag: "BYOE Judgment",
        prompt: "In a Canva mandatory-AI round, your assistant generates a clean solution in 90 seconds with 30 minutes left. What earns a Strong Hire?",
        correctIndex: 2,
        summary: "Use the saved time to harden tests, review security/scale, and discuss trade-offs.",
        options: [
          { text: "End the interview early claiming the task looks done", why: "Misses the entire discussion, edge-case auditing, and Senior trade-off evaluation." },
          { text: "Generate five extra unrelated microservices just to look busy", why: "Creates unrequested bloat you'll struggle to defend under follow-up questions." },
          { text: "Audit edge cases, add tests, and discuss production trade-offs", why: "Directly hits Canva's Development and Discussion rubrics for ownership and judgment." },
          { text: "Paste the solution into chat asking only for compliments", why: "Zero engineering signal; always verify critically yourself." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · ACL Conflict", q: `"What if a user belongs to both an allowed team and a blocked role at the SAME folder level?"` },
      { title: "Probe 2 · Caching", q: `"How would you cache permission checks at 50k RPS without serving stale access after a revoke?"` },
    ],
  },

  // ===================== L23 =====================
  {
    id: "lesson-23",
    num: "23",
    slug: "0023-google-code-comprehension-playbook",
    phaseLabel: "Phase 6 · Live Loop Playbooks",
    title: "Playbook: Google-Style Code Comprehension & Fault Audits",
    levelLabel: "Senior L5 Focus",
    lead: "In code comprehension rounds, you are graded on reading accuracy, hypothesis narration, and minimal surgical fixes—not rewriting everything from scratch.",
    sourceHtml: `<a href="../reference/company-matrix.html">Company Matrix: Google Pilot</a>`,
    conceptHtml: `
      <p>Practice summarizing unfamiliar code in <strong>3 sentences</strong> before editing:</p>
      <ol>
        <li><em>Purpose:</em> What business contract does this module fulfill?</li>
        <li><em>Data flow:</em> Input → transform → state/side effect → output.</li>
        <li><em>Risky seam:</em> Where can concurrency, boundary math, nullability, or performance break?</li>
      </ol>`,
    midSay: `"This method builds a retry backoff schedule; the subtle risk is capping delay after shifting 1 << attempt, which overflows 32-bit ints."`,
    seniorSay: `"Summary in 3 lines: inputs, state mutation, and the risky overflow/jitter seam. I'll fix only the overflow and missing jitter without altering unrelated callers."`,
    labs: [
      {
        id: "l23-lab-1-backoff",
        title: "Lab 1: Audit an AI-Generated Exponential Backoff Helper",
        badge: "Fault Audit",
        badgeClass: "badge-rust",
        filename: "backoff.js",
        promptHtml: `<p>Fix <code>computeBackoffMs(attempt, baseMs, maxMs, jitterRatio = 0, randFn = () =&gt; 0.5)</code>:</p>
          <ul>
            <li>Validate <code>attempt &gt;= 0</code> integer, <code>baseMs &gt; 0</code>, <code>maxMs &gt;= baseMs</code>, <code>0 &lt;= jitterRatio &lt;= 1</code> (throw <code>"invalid"</code>).</li>
            <li>Prevent overflow for huge <code>attempt</code> (e.g., <code>attempt = 1000</code> must return capped <code>maxMs</code>, <strong>not</strong> <code>Infinity</code> or negative 32-bit shift overflow!).</li>
            <li>Apply symmetric jitter: <code>capped * (1 - jitterRatio + 2 * jitterRatio * randFn())</code>, clamped to <code>[0, maxMs]</code> and floored to integer ms.</li>
          </ul>`,
        starterCode: `function computeBackoffMs(attempt, baseMs, maxMs, jitterRatio = 0, randFn = () => 0.5) {
  return baseMs * (1 << attempt); // BUG: overflows 32-bit signed int at attempt >= 31!
}`,
        exportNames: ["computeBackoffMs"],
        hints: [
          `Never use <code>1 &lt;&lt; attempt</code> (32-bit signed overflow turns negative!). Compute safely with <code>Math.min(maxMs, baseMs * Math.pow(2, attempt))</code> (guarding <code>Infinity</code> naturally via <code>Math.min</code>!).`,
          `Clamp jittered result: <code>Math.floor(Math.max(0, Math.min(maxMs, raw)))</code>.`,
        ],
        solutionNote: `Bit-shift overflow in retry backoff is a classic real-world Java/Kotlin/JS bug (e.g. negative delay causing tight retry storms!).`,
        solutionCode: `function computeBackoffMs(attempt, baseMs, maxMs, jitterRatio = 0, randFn = () => 0.5) {
  if (
    !Number.isSafeInteger(attempt) || attempt < 0 ||
    !Number.isFinite(baseMs) || baseMs <= 0 ||
    !Number.isFinite(maxMs) || maxMs < baseMs ||
    !Number.isFinite(jitterRatio) || jitterRatio < 0 || jitterRatio > 1
  ) {
    throw new Error("Invalid backoff parameters");
  }
  const exp = Math.pow(2, Math.min(attempt, 1024));
  const capped = Math.min(maxMs, baseMs * exp);
  const factor = 1 - jitterRatio + 2 * jitterRatio * randFn();
  return Math.floor(Math.max(0, Math.min(maxMs, capped * factor)));
}`,
        tests: [
          { name: "Handles normal exponential growth and cap", run: ({ computeBackoffMs }, { assertEq }) => {
            assertEq(computeBackoffMs(0, 100, 1000, 0), 100);
            assertEq(computeBackoffMs(2, 100, 1000, 0), 400);
            assertEq(computeBackoffMs(5, 100, 1000, 0), 1000);
          }},
          { name: "Never overflows negative on attempt 35 or 1000", run: ({ computeBackoffMs }, { assertEq }) => {
            assertEq(computeBackoffMs(35, 100, 5000, 0), 5000);
            assertEq(computeBackoffMs(1000, 100, 5000, 0), 5000);
          }},
          { name: "Applies deterministic jitter clamped to [0, maxMs]", run: ({ computeBackoffMs }, { assertEq }) => {
            assertEq(computeBackoffMs(2, 100, 1000, 0.2, () => 0), 320);
            assertEq(computeBackoffMs(2, 100, 1000, 0.2, () => 1), 480);
            assertEq(computeBackoffMs(10, 100, 1000, 0.5, () => 1), 1000);
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l23-q1",
        tag: "Bit-Shift Trap",
        prompt: "In Java, Kotlin, or JS, why is `baseMs * (1 << attempt)` dangerous inside a retry loop when `attempt` reaches 31?",
        correctIndex: 0,
        summary: "32-bit signed shift overflows into a negative number, causing zero-delay retry storms.",
        options: [
          { text: "Signed thirty two bit shift overflows into negative delay", why: "`1 << 31` is `-2147483648` in 32-bit signed arithmetic—hammering a failing downstream service immediately." },
          { text: "Shift operator automatically upgrades values to IEEE floating point", why: "Bitwise shifts stay in 32-bit signed integers, never floating point." },
          { text: "Compilers reject bit shifts inside every retry helper loop", why: "It compiles silently without warnings, which makes it a classic production incident." },
          { text: "Left shift divides the base delay down to zero", why: "Left shift multiplies by powers of two until signed overflow flips the sign bit." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Thundering Herd", q: `"Why does exponential backoff WITHOUT jitter still take down a recovering Spring Boot service?"` },
      { title: "Probe 2 · Surgical Diff", q: `"When fixing a bug in unfamiliar code, why avoid reformatting adjacent methods?"` },
    ],
  },

  // ===================== L24 =====================
  {
    id: "lesson-24",
    num: "24",
    slug: "0024-hybrid-loop-survival",
    phaseLabel: "Phase 6 · Live Loop Playbooks",
    title: "Hybrid-Loop Survival: Verbal Defense & AI-Free Readiness",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Nearly every 2027 Big Tech loop pairs an AI-enabled round with an AI-free round (and Anthropic bans AI altogether). Stay sharp on both without burning out.",
    sourceHtml: `<a href="../reference/company-matrix.html">Company Matrix: Hybrid vs. No-AI Loops</a>`,
    conceptHtml: `
      <p>Keep one simple <strong>70 / 30 split</strong>:</p>
      <ul>
        <li><strong>70% AI-assisted mastery:</strong> Multi-file triage, scoping, prompting, auditing, tests, Phase 3 optimization, and your <strong>6 Mock AI Interviews (M01–M06)</strong>.</li>
        <li><strong>30% AI-free fluency:</strong> Core 8 patterns typed cold in Java/Kotlin/Python (HashMap/Set, Two Pointers, Sliding Window, BFS/DFS, Binary Search, Heap/Top-K, Intervals, Topological Sort).</li>
      </ul>`,
    langTabs: {
      java: `// Keep Java core DSA muscle memory sharp:
PriorityQueue<int[]> minHeap = new PriorityQueue<>(Comparator.comparingInt(a -> a[0]));
Map<String, Integer> freq = new HashMap<>();
freq.merge(key, 1, Integer::sum);`,
      kotlin: `// Kotlin concise DSA idioms:
val freq = mutableMapOf<String, Int>()
freq[key] = freq.getOrDefault(key, 0) + 1`,
      python: `# Python concise DSA idioms:
from collections import Counter, defaultdict, deque
import heapq`,
    },
    midSay: `"Here's the O(n log k) heap approach I'd write cold—and with AI disabled I can trace the edge cases by hand cleanly."`,
    seniorSay: `"In the final 5 minutes I close with: (1) invariants verified, (2) time/space complexity, (3) what I'd add next for production observability and concurrency."`,
    labs: [
      {
        id: "l24-lab-1-topk",
        title: "Lab 1 (AI-Free Warmup): Top-K Frequent Items With Deterministic Tie-Break",
        badge: "Core Pattern",
        badgeClass: "badge-teal",
        filename: "topK.js",
        promptHtml: `<p>Write <code>topKFrequent(words, k)</code> returning the <code>k</code> most frequent strings sorted by <strong>frequency descending</strong>, then <strong>lexicographical ascending</strong> on ties. Throw <code>"invalid"</code> if <code>k &lt; 0</code>. Return <code>[]</code> if <code>k === 0</code> or <code>words</code> is empty.</p>`,
        starterCode: `function topKFrequent(words, k) {
  return [];
}`,
        exportNames: ["topKFrequent"],
        hints: [
          `Count frequencies in a <code>Map</code> so keys like <code>"toString"</code> stay safe.`,
          `Sort entries with <code>b[1] - a[1] || (a[0] &lt; b[0] ? -1 : a[0] &gt; b[0] ? 1 : 0)</code> and slice <code>0..k</code>.`,
        ],
        solutionNote: `Clean <code>O(n + u log u)</code> baseline (mention in interviews that a size-<code>k</code> min-heap reduces sorting to <code>O(u log k)</code> when <code>k &lt;&lt; u</code>!).`,
        solutionCode: `function topKFrequent(words, k) {
  if (!Number.isSafeInteger(k) || k < 0) throw new Error("Invalid k");
  if (k === 0 || words.length === 0) return [];
  const freq = new Map();
  for (const w of words) {
    freq.set(w, (freq.get(w) || 0) + 1);
  }
  return Array.from(freq.entries())
    .sort((a, b) => b[1] - a[1] || (a[0] < b[0] ? -1 : a[0] > b[0] ? 1 : 0))
    .slice(0, k)
    .map(([word]) => word);
}`,
        tests: [
          { name: "Ranks by frequency desc then alphabetical tie-break", run: ({ topKFrequent }, { assertEq }) => assertEq(topKFrequent(["kotlin", "java", "kotlin", "python", "java", "go"], 2), ["java", "kotlin"]) },
          { name: "Handles k > unique words and k = 0", run: ({ topKFrequent }, { assertEq }) => {
            assertEq(topKFrequent(["a", "a", "b"], 10), ["a", "b"]);
            assertEq(topKFrequent(["a"], 0), []);
          }},
          { name: "Handles prototype keys safely", run: ({ topKFrequent }, { assertEq }) => assertEq(topKFrequent(["constructor", "constructor", "toString"], 1), ["constructor"]) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l24-q1",
        tag: "Closing Strong",
        prompt: "You have 3 minutes left at the end of a Senior coding round with all tests green. What finishes strongest?",
        correctIndex: 3,
        summary: "Crisp recap of invariants, complexity, and concrete production follow-ups.",
        options: [
          { text: "Start rewriting the architecture into a brand new file", why: "Risks breaking green code right as the timer expires." },
          { text: "Sit quietly waiting for the Zoom call to disconnect", why: "Leaves easy Senior rubric points on ownership and trade-offs uncollected." },
          { text: "Apologize repeatedly for using AI during the allowed round", why: "Weakens confidence; using permitted tooling well is what's being evaluated." },
          { text: "Summarize invariants, complexity, and top two prod next steps", why: "Frames your solution like a Staff/Senior PR summary and leaves a memorable closing signal." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Heap Optimization", q: `"When u = 10 million unique terms and k = 10, how do you beat sorting all u entries?"` },
      { title: "Probe 2 · Next Step", q: `"Ready for M01–M06? Start the 60-minute clock on Mock AI #1 and run it solo like the real thing!"` },
    ],
  },
];
