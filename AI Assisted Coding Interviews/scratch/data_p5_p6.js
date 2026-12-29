/* Phase 5 (L18-L20) and Phase 6 Playbooks (L21-L24) — Upgraded 2027 Benchmark Edition */
module.exports = [
  // ===================== L18 =====================
  {
    id: "lesson-18",
    num: "18",
    slug: "0018-eliminating-quadratic-and-n-plus-one",
    phaseLabel: "Phase 5 · Scale & Optimization",
    title: "Eliminating O(n²) Regressions & ORM/Room N+1 Lookups",
    levelLabel: "Mid L4 + Senior L5",
    lead: "LLMs love generating `.find()` inside loops, per-row Room DAO queries, and lazy Hibernate getters. Spot quadratic traps on sight and convert them to linear O(n + m) joins.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Audit Sheet: Scale &amp; N+1 Traps</a>`,
    conceptHtml: `
      <p>In Phase 3 of an AI-assisted round, the interviewer scales input size from 10 rows to 50,000 rows—or asks what happens to database latency under production traffic. Two structurally identical anti-patterns cause 90% of Phase 3 failures:</p>
      <ul>
        <li><strong>In-Memory Quadratic Scan (<code>O(n · m)</code> → <code>O(n + m)</code>):</strong> Calling <code>users.find { it.id == order.ownerId }</code> inside a Compose list or service loop scans <code>m</code> users <code>n</code> times. Pre-indexing once via <code>associateBy</code> / <code>Map</code> drops 2.5 billion comparisons (at 50k×50k) down to 100,000 hash operations!</li>
        <li><strong>Database N+1 Storm (<code>1 + N</code> SQL queries → <code>1</code> or <code>2</code> queries):</strong> Accessing a lazy JPA collection inside a loop or calling a Room <code>@Dao</code> query per feed item fires 101 round-trips for 100 rows. Fix with Room <code>@Transaction</code> + <code>@Relation</code>, Hibernate <code>JOIN FETCH</code> / <code>@EntityGraph</code>, or a single batched <code>WHERE id IN (:ids)</code> lookup.</li>
        <li><strong>Senior Hibernate Caveat:</strong> Never combine collection <code>JOIN FETCH</code> directly with Spring <code>Pageable</code>—Hibernate loads all rows into JVM RAM to paginate (<code>HHH90003004</code>)! Page parent IDs first, then batch-fetch children by <code>IN (:ids)</code>.</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">FeedMapper.kt · Per-Row O(n·m) Lookup vs. Pre-Indexed O(n + m) Map</span>
          <span class="badge badge-plum">Phase 3 Scale</span>
        </div>
        <pre><code><span class="tok-cmt">// AI first draft: runs O(n * m) linear scan on every Compose state emission!</span>
<span class="tok-bad">fun enrichPosts(posts: List&lt;Post&gt;, authors: List&lt;Author&gt;): List&lt;FeedRow&gt; =</span>
<span class="tok-bad">    posts.map { p -&gt; FeedRow(p, authors.find { it.id == p.authorId }?.name ?: "Unknown") }</span>

<span class="tok-cmt">// Audited O(n + m) fix: build HashMap once, resolve each post in O(1)</span>
<span class="tok-good">fun enrichPosts(posts: List&lt;Post&gt;, authors: List&lt;Author&gt;): List&lt;FeedRow&gt; {</span>
<span class="tok-good">    val authorById = authors.associateBy { it.id } // O(m) extra space -&gt; O(n + m) time!</span>
<span class="tok-good">    return posts.map { p -&gt; FeedRow(p, authorById[p.authorId]?.name ?: "Unknown") }</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Android frame impact:</strong> At 2,000 cached posts and 1,000 authors, <code>authors.find</code> performs 2,000,000 iterations and drops frames; <code>associateBy</code> finishes in under 1 millisecond.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Android Room: eliminate N+1 local SQLite queries with @Transaction + @Relation
data class OrderWithItems(
    @Embedded val order: OrderEntity,
    @Relation(parentColumn = "id", entityColumn = "orderId")
    val items: List<LineItemEntity>
)

@Dao
interface OrderDao {
    @Transaction
    @Query("SELECT * FROM orders WHERE tenantId = :tid ORDER BY createdAtMs DESC")
    fun observeOrdersWithItems(tid: String): Flow<List<OrderWithItems>>
}`,
      java: `// Spring Data JPA: two-step ID paging + JOIN FETCH avoids both N+1 AND HHH90003004 RAM warning!
@Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.id IN :ids")
List<Order> findAllWithItemsByIdIn(@Param("ids") List<String> ids);`,
      python: `# Python: convert O(n * m) membership/lookup list into O(1) dict/set index once
def attach_owners(orders: list[dict], users: list[dict]) -> list[dict]:
    name_by_id = {u["id"]: u["name"] for u in users}
    return [{**o, "ownerName": name_by_id.get(o["ownerId"], "Unknown")} for o in orders]`,
    },
    juniorTrap: `"All 5 unit tests passed with 'users.find(...)' inside '.map', so I didn't notice the nested loop."`,
    midSay: `"I'll index users by ID in a Map first so enrichment drops from O(n·m) down to O(n + m)."`,
    seniorSay: `"Nested find() in memory and lazy getters in JPA/Room are the exact same N+1 bottleneck. I'll pre-index in O(m) space for linear time—and for paginated collections I'll fetch IDs first before batch-loading children."`,
    labs: [
      {
        id: "l18-lab-1-enrich-linear",
        title: "Lab 1: Refactor O(n·m) Join Into O(n + m) Hash Index",
        badge: "Phase 3 · Scale",
        badgeClass: "badge-plum",
        filename: "enrich.js",
        promptHtml: `<p>Refactor <code>attachOwners(orders, users)</code> to return new order objects enriched with <code>ownerName</code> (defaulting to <code>"Unknown"</code> when missing) in strict <strong><code>O(n + m)</code></strong> time without mutating input arrays or objects. Note: our automated test counts property accesses on <code>user.id</code> and fails if a nested scan occurs!</p>`,
        starterCode: `function attachOwners(orders, users) {
  // Currently O(n * m) — replace nested .find() with a single O(m) Map index!
  return orders.map((o) => {
    const u = users.find((user) => user.id === o.ownerId);
    return { ...o, ownerName: u ? u.name : "Unknown" };
  });
}`,
        exportNames: ["attachOwners"],
        hints: [
          `Build <code>const byId = new Map();</code> in one loop over <code>users</code>: <code>byId.set(u.id, u.name)</code>.`,
          `Map <code>orders</code> into fresh copies: <code>({ ...o, ownerName: byId.has(o.ownerId) ? byId.get(o.ownerId) : "Unknown" })</code>.`,
        ],
        solutionNote: `Reads <code>u.id</code> at most <code>m</code> times total instead of <code>n × m</code> times—the exact fix expected in Meta and LinkedIn Phase 3 rounds.`,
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
          { name: "Joins owners and defaults missing ownerId to Unknown", run: ({ attachOwners }, { assertEq }) => assertEq(attachOwners([{ id: 1, ownerId: "u1" }, { id: 2, ownerId: "u9" }], [{ id: "u1", name: "Ada" }]), [{ id: 1, ownerId: "u1", ownerName: "Ada" }, { id: 2, ownerId: "u9", ownerName: "Unknown" }]) },
          { name: "Executes in linear O(n + m) property reads (zero nested scan)", run: ({ attachOwners }, { assertEq }) => {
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
            if (reads > 400) throw new Error(`Expected <= 400 user.id reads, got ${reads}`);
          }},
          { name: "Preserves empty string ownerName when valid and avoids mutating inputs", run: ({ attachOwners }, { assertEq }) => {
            const orig = { id: 1, ownerId: "u1" };
            const res = attachOwners([orig], [{ id: "u1", name: "" }]);
            assertEq(res[0].ownerName, "");
            assertEq("ownerName" in orig, false);
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l18-q1",
        tag: "Hibernate / ORM N+1",
        prompt: "Your Spring endpoint loads 100 orders via `findAll()`, then loops calling `order.getLineItems().size()` (LAZY). How many SQL queries run?",
        correctIndex: 2,
        summary: "1 parent query + 100 per-row lazy child queries = 101 queries.",
        options: [
          { text: "Exactly one joined query runs against Postgres", why: "Lazy collections are omitted from the initial SELECT unless JOIN FETCH or @EntityGraph is used." },
          { text: "Two queries run loading all children together", why: "Batch IN fetching only happens when `@BatchSize` or explicit two-step loading is configured." },
          { text: "One hundred and one separate queries execute", why: "Classic N+1: 1 query fetches 100 orders, then each lazy getter triggers another SELECT." },
          { text: "Zero queries run due to permanent caching", why: "Hibernate's L1 persistence context starts empty on each new request transaction." },
        ],
      },
      {
        id: "l18-q2",
        tag: "Pagination + JOIN FETCH",
        prompt: "Why does combining `JOIN FETCH` on a one-to-many collection with Spring `Pageable` trigger a severe production hazard?",
        correctIndex: 1,
        summary: "SQL row multiplication forces Hibernate to load the entire table into memory to paginate.",
        options: [
          { text: "Postgres refuses to execute any joined SELECT query", why: "Postgres runs joined queries fine, but SQL LIMIT counts joined child rows, not parent entities." },
          { text: "Hibernate loads all rows into memory before slicing", why: "Because 1 order with 10 items produces 10 SQL rows, Hibernate fetches everything into JVM RAM (`HHH90003004`)." },
          { text: "Spring deletes child rows beyond the page size", why: "Read queries never delete database rows; memory exhaustion is the real danger." },
          { text: "JOIN FETCH turns off database connection pools forever", why: "Connection pools continue operating normally, though long queries tie up connections." },
        ],
      },
      {
        id: "l18-q3",
        tag: "Compose Performance",
        prompt: "In Jetpack Compose, why should `users.associateBy { it.id }` be wrapped inside `remember(users)` rather than run bare inside a Composable?",
        correctIndex: 0,
        summary: "`remember(users)` avoids rebuilding the HashMap on unrelated recompositions.",
        options: [
          { text: "Caches the map across unrelated UI recompositions", why: "Rebuilds the O(m) lookup map only when `users` actually changes, keeping frame times tiny." },
          { text: "Persists the map automatically inside Room storage", why: "`remember` caches in composition memory only; it never writes to SQLite." },
          { text: "Survives Android system process death without serialization", why: "Plain `remember` clears on both rotation and process death (`rememberSaveable` handles Bundle state)." },
          { text: "Executes map construction on background GPU threads", why: "`remember` executes synchronously during composition, not on the GPU." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Space vs Time Trade-Off", q: `"When might a nested scan without allocating a HashMap actually be faster in practice?"` },
      { title: "Probe 2 · String Concatenation O(n²)", q: `"Why does ` + "`result += line`" + ` inside a 50,000-iteration loop degrade to O(n²) in Java/Kotlin, and how does StringBuilder fix it?"` },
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
    lead: "Two evergreen building blocks tested at Meta, Atlassian, Stripe, Datadog, and Google Android: clock-injected O(1) LRU/TTL caches and memory-bounded rate limiters.",
    sourceHtml: `<a href="https://www.hellointerview.com/practice/ai-coding" target="_blank" rel="noopener">Hello Interview: LRU Cache Archetype</a>`,
    conceptHtml: `
      <p>Whether you are caching decoded thumbnails on Android or rate-limiting tenant API keys on a backend gateway, interviewers probe four exact invariants that AI drafts routinely botch:</p>
      <ul>
        <li><strong>True <code>O(1)</code> Recency Refresh:</strong> Both <code>get(k)</code> (on a non-expired hit) and <code>put(k, v)</code> must promote <code>k</code> to most-recently-used in <code>O(1)</code> using an insertion/access-ordered map (Kotlin/Java <code>LinkedHashMap(cap, 0.75f, true)</code>, Android <code>androidx.collection.LruCache</code>, Python <code>OrderedDict</code>, JS <code>Map</code>).</li>
        <li><strong>Existing-Key Overwrite Rule:</strong> Calling <code>put(existingKey, newValue)</code> when <code>size == capacity</code> must <strong>update in place</strong> without evicting another entry!</li>
        <li><strong>Deterministic TTL + Falsy Zero:</strong> Check <code>nowFn() &gt;= expiresAt</code> lazily on <code>get</code>, and handle <code>ttlMs = 0</code> via <code>typeof ttlMs === "number"</code> (never truthiness <code>if (ttlMs)</code>!).</li>
        <li><strong>Byte-Sized vs. Count-Sized Caching (Android Senior Signal):</strong> For bitmaps, override <code>LruCache.sizeOf(key, bitmap)</code> using <code>bitmap.allocationByteCount</code>—caching "100 images" by count crashes with <code>OutOfMemoryError</code> when each 12MP bitmap is 48MB!</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">LruTtlCache.kt · Two Classic AI Eviction &amp; TTL Bugs</span>
          <span class="badge badge-rust">Primitive Audit</span>
        </div>
        <pre><code><span class="tok-cmt">// Bug 1: checks size &gt;= cap BEFORE checking if key already exists -&gt; false eviction!</span>
<span class="tok-bad">if (map.size &gt;= capacity) map.remove(map.keys.first())</span>
<span class="tok-cmt">// Bug 2: truthy ttl check treats ttlMs = 0 as "never expires"!</span>
<span class="tok-bad">val exp = if (ttlMs != null &amp;&amp; ttlMs &gt; 0) clock() + ttlMs else Long.MAX_VALUE</span>

<span class="tok-cmt">// Fixed order: remove existing key first, evict only on net-new insert, honor ttlMs == 0L</span>
<span class="tok-good">if (map.containsKey(key)) map.remove(key)</span>
<span class="tok-good">else if (map.size &gt;= capacity) map.remove(map.keys.first())</span>
<span class="tok-good">val exp = if (ttlMs != null) clock() + ttlMs else Long.MAX_VALUE</span></code></pre>
        <div class="code-caption">
          <strong>Why interviewers test <code>put</code> on an existing key at full capacity:</strong> It separates candidates who understand cache invariants from candidates who pasted boilerplate without tracing state transitions.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Android Bitmap Cache: bound by bytes (allocationByteCount), NOT item count!
class ThumbnailMemoryCache(maxBytes: Int) : androidx.collection.LruCache<String, Int>(maxBytes) {
    // In Android Bitmap cache: override fun sizeOf(key: String, bitmap: Bitmap) = bitmap.allocationByteCount
}

// Pure Kotlin JVM O(1) access-ordered LinkedHashMap (synchronize or guard with Mutex for concurrency!)
fun <K, V> createAccessOrderMap(capacity: Int): MutableMap<K, V> =
    object : LinkedHashMap<K, V>(capacity, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > capacity
    }`,
      java: `// Java: wrap LinkedHashMap in synchronized lock (or use Caffeine in prod Spring Boot!)
public final class SimpleLru<K, V> {
    private final Map<K, V> map;
    public SimpleLru(int capacity) {
        this.map = Collections.synchronizedMap(new LinkedHashMap<>(capacity, 0.75f, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > capacity;
            }
        });
    }
}`,
      python: `from collections import OrderedDict

class LruTtlCache:
    def __init__(self, capacity: int, now_fn=time.monotonic):
        if capacity < 1:
            raise ValueError("Invalid capacity")
        self.cap, self.now, self.data = capacity, now_fn, OrderedDict()

    def get(self, key):
        if key not in self.data:
            return None
        val, exp = self.data[key]
        if self.now() >= exp:
            del self.data[key]
            return None
        self.data.move_to_end(key)
        return val`,
    },
    juniorTrap: `"I built an Android image cache with 'maxSize = 200' items without overriding 'sizeOf', causing OOM crashes on high-res photos."`,
    midSay: `"I'll use an insertion-ordered Map so both get and put stay O(1), and check if the key exists before evicting."`,
    seniorSay: `"Ordered Map deletion/re-insertion gives O(1) recency without brittle manual pointer bugs. I'll inject the clock for TTL tests, handle ttlMs=0 explicitly, and discuss thread safety plus periodic expired-key sweeps."`,
    labs: [
      {
        id: "l19-lab-1-lru-ttl",
        title: "Lab 1: Implement O(1) LRU Cache with Optional TTL & Injected Clock",
        badge: "Core Primitive",
        badgeClass: "badge-plum",
        filename: "lruCache.js",
        promptHtml: `<p>Implement <code>createLruCache(capacity, nowFn = () =&gt; Date.now())</code> returning <code>{ get(key), put(key, value, ttlMs) }</code>:</p>
          <ul>
            <li>Throw an <code>Error</code> mentioning <code>"invalid"</code> if <code>!Number.isSafeInteger(capacity) || capacity &lt; 1</code>.</li>
            <li><code>get(key)</code> returns <code>undefined</code> if missing or expired (<code>nowFn() &gt;= expiresAt</code>; delete expired entry). Otherwise marks key as <strong>most recently used</strong> and returns value.</li>
            <li><code>put(key, value, ttlMs)</code> sets/updates key as most recently used (with optional numeric <code>ttlMs</code>; if omitted/undefined, entry never expires). Updating an existing key must <strong>not</strong> evict another key! Inserting a new key at capacity evicts the <strong>least recently used</strong> entry.</li>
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
          `Validate <code>Number.isSafeInteger(capacity) &amp;&amp; capacity &gt;= 1</code>.`,
          `In JS <code>Map</code>, <code>map.keys().next().value</code> is always the oldest inserted key; <code>map.delete(key); map.set(key, entry);</code> promotes <code>key</code> to newest in <code>O(1)</code>.`,
          `Use <code>typeof ttlMs === "number" ? nowFn() + ttlMs : Infinity</code> so <code>ttlMs = 0</code> expires immediately instead of turning into <code>Infinity</code>!`,
        ],
        solutionNote: `Clean 30-line <code>O(1)</code> implementation with zero flaky wall-clock timers.`,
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
          { name: "Evicts least recently used key after get() refreshes recency", run: ({ createLruCache }, { assertEq }) => {
            const c = createLruCache(2, () => 0);
            c.put("a", 1); c.put("b", 2);
            assertEq(c.get("a"), 1);
            c.put("c", 3);
            assertEq(c.get("b"), undefined);
            assertEq(c.get("a"), 1);
            assertEq(c.get("c"), 3);
          }},
          { name: "Updating an existing key at full capacity does NOT evict sibling key", run: ({ createLruCache }, { assertEq }) => {
            const c = createLruCache(2, () => 0);
            c.put("a", 1); c.put("b", 2);
            c.put("a", 99);
            assertEq(c.get("b"), 2);
            assertEq(c.get("a"), 99);
          }},
          { name: "Honors deterministic TTL expiry including ttlMs = 0", run: ({ createLruCache }, { assertEq }) => {
            let t = 100;
            const c = createLruCache(2, () => t);
            c.put("x", 42, 50);
            t = 149; assertEq(c.get("x"), 42);
            t = 150; assertEq(c.get("x"), undefined);
            c.put("zero", 7, 0);
            assertEq(c.get("zero"), undefined);
          }},
          { name: "Rejects non-integer or zero capacity", run: ({ createLruCache }, { assertThrows }) => {
            assertThrows(() => createLruCache(0), "invalid");
            assertThrows(() => createLruCache(1.5), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l19-q1",
        tag: "LRU Eviction Bug",
        prompt: "An LRU cache (`capacity = 2`) holds `{a, b}`. Calling `put('a', 99)` mistakenly evicts `'b'`. What caused the bug?",
        correctIndex: 1,
        summary: "Checking `size >= capacity` before handling an existing-key overwrite triggers a false eviction.",
        options: [
          { text: "Hash maps forbid overwriting values for existing keys", why: "Maps overwrite existing keys normally; ordering of the capacity check caused the bug." },
          { text: "Capacity was checked before testing existing key presence", why: "Delete or update an existing key first; only evict when inserting a net-new key at capacity." },
          { text: "LRU caches always evict the newest inserted entry", why: "Evicting newest is LIFO; LRU evicts the oldest untouched key." },
          { text: "Garbage collection cleared active entries inside the map", why: "Strong references inside a live Map are never collected by GC." },
        ],
      },
      {
        id: "l19-q2",
        tag: "Android Bitmap Cache",
        prompt: "On Android, why does `LruCache<String, Bitmap>(100)` without overriding `sizeOf` crash with `OutOfMemoryError`?",
        correctIndex: 2,
        summary: "Default `sizeOf` returns `1` per entry, ignoring that 100 decoded bitmaps can exceed heap limits.",
        options: [
          { text: "Android blocks storing Bitmap objects inside memory caches", why: "`androidx.collection.LruCache` is standard for in-memory thumbnails when sized in bytes." },
          { text: "LruCache leaks worker threads onto main UI loopers", why: "`LruCache` does not spawn background threads; heap accounting is the defect." },
          { text: "Default sizeOf counts entries instead of bitmap bytes", why: "Override `sizeOf` with `bitmap.allocationByteCount` and cap at a fraction of available heap." },
          { text: "Immutable string cache keys double size each frame", why: "Immutable `String` keys do not grow per frame." },
        ],
      },
      {
        id: "l19-q3",
        tag: "JVM Concurrency",
        prompt: "Why is exposing a raw `java.util.LinkedHashMap` (`accessOrder = true`) unsafe across concurrent threads?",
        correctIndex: 0,
        summary: "Even `get()` mutates internal doubly-linked pointers when `accessOrder = true`!",
        options: [
          { text: "Access-order reads mutate linked pointers without thread locks", why: "Concurrent `get()` calls corrupt the internal linked list unless synchronized or replaced by Caffeine." },
          { text: "LinkedHashMap blocks forever whenever two threads read keys", why: "It has no internal locks at all—it corrupts state or throws `ConcurrentModificationException`." },
          { text: "Java deletes all entries when multiple threads exist", why: "No automatic clearing occurs; unguarded structural pointer mutation is the hazard." },
          { text: "Access order works only on single-core mobile CPUs", why: "Thread-safety is a synchronization issue across any multi-threaded runtime." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Lazy TTL Memory Bound", q: `"If TTL expiry is checked lazily only inside get(), what happens if 1M keys expire and are never queried again—and how do you bound RAM?"` },
      { title: "Probe 2 · Cache Stampede", q: `"When a hot cached key expires under 2,000 RPS, how does single-flight coalescing or stale-while-revalidate prevent a DB stampede?"` },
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
    lead: "OFFSET pagination skips and duplicates feed posts under live writes, and materializing 10M rows crashes Android heaps and backend pods. Master keyset cursors.",
    sourceHtml: `<a href="https://developer.android.com/topic/libraries/architecture/paging/v3-network-db" target="_blank" rel="noopener">Android Paging 3 + RemoteMediator Architecture</a>`,
    stageGateNote: `Stage Gate: Put Phase 5 scale patterns to work in <a href="../mocks/m04-springboot-senior-n1-race.html">Mock M04 (Senior N+1 &amp; Race)</a>!`,
    conceptHtml: `
      <p>Two scalability traps separate Mid from Senior engineers in feed, audit-log, and mobile sync interviews:</p>
      <ul>
        <li><strong>Why <code>OFFSET</code> Fails Under Live Writes:</strong> If a user views page 1 (<code>LIMIT 20 OFFSET 0</code>) and 3 new posts arrive at the top before they scroll to page 2 (<code>OFFSET 20</code>), 3 posts from page 1 shift down and appear as <strong>duplicates</strong> on page 2—while <code>OFFSET 100000</code> forces Postgres/SQLite to scan and discard 100,000 rows!</li>
        <li><strong>Composite Keyset Cursors + <code>limit + 1</code>:</strong> Seek directly via composite index <code>(created_at, id)</code>: <code>WHERE ts &gt; :cTs OR (ts = :cTs AND id &gt; :cId)</code>. Fetch <code>limit + 1</code> rows so you compute <code>hasNext = rows.size &gt; limit</code> with <strong>zero slow <code>COUNT(*)</code> query</strong>.</li>
        <li><strong>Android <code>Paging 3</code> + Bounded Streaming:</strong> On Android, pair network keyset cursors with <code>RemoteMediator</code> writing into Room SSOT. For large files or exports, stream line-by-line (Kotlin <code>BufferedReader.useLines</code>, Java <code>Stream</code>, Python <code>yield</code> generators) in <code>O(1)</code> working RAM.</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">CursorQuery.kt · Single-Column Timestamp Loss vs. Tie-Safe Composite Cursor</span>
          <span class="badge badge-plum">Pagination Audit</span>
        </div>
        <pre><code><span class="tok-cmt">// Buggy AI cursor: permanently skips sibling rows created in the exact same millisecond!</span>
<span class="tok-bad">WHERE created_at &gt; :lastTimestamp ORDER BY created_at ASC LIMIT :limit</span>

<span class="tok-cmt">// Senior tie-safe composite cursor + limit+1 hasNext probe</span>
<span class="tok-good">WHERE (created_at &gt; :lastTs) OR (created_at = :lastTs AND id &gt; :lastId)</span>
<span class="tok-good">ORDER BY created_at ASC, id ASC LIMIT (:limit + 1)</span></code></pre>
        <div class="code-caption">
          <strong>Production reality:</strong> Batch imports and webhook bursts routinely share identical millisecond timestamps. Adding unique <code>id</code> as a tie-breaker guarantees zero dropped or duplicated items.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Android Room + Paging 3 / Keyset Sync: composite index backs tie-safe cursor seeks
@Entity(
    tableName = "audit_events",
    indices = [Index(value = ["createdAtMs", "id"])]
)
data class AuditEventEntity(@PrimaryKey val id: String, val createdAtMs: Long, val summary: String)

// Bounded-memory file streaming on Android/JVM: O(1) heap instead of readLines() OOM!
fun countErrorLines(file: java.io.File): Int =
    file.useLines { lines -> lines.count { "ERROR" in it } }`,
      java: `// Spring Boot: fetch limit + 1 rows to compute hasNext without an expensive COUNT(*) query
public CursorPage<EventDto> nextPage(long cursorTs, String cursorId, int limit) {
    List<EventDto> rows = repo.seekAfter(cursorTs, cursorId, PageRequest.of(0, limit + 1));
    boolean hasNext = rows.size() > limit;
    List<EventDto> data = hasNext ? rows.subList(0, limit) : rows;
    Cursor next = hasNext ? new Cursor(data.get(data.size() - 1).ts(), data.get(data.size() - 1).id()) : null;
    return new CursorPage<>(data, next, hasNext);
}`,
      python: `# Python generator streaming: processes a 20 GB log file in <5 MB of constant RAM
def stream_error_events(file_path: str):
    with open(file_path, "r", encoding="utf-8") as fh:
        for line in fh:  # lazy line iterator, NOT fh.readlines()!
            if ",ERROR," in line:
                yield line.rstrip("\\n")`,
    },
    juniorTrap: `"I used 'OFFSET page * 20' on a live social feed and wondered why users saw duplicate cards while scrolling."`,
    midSay: `"I'll use a cursor with limit + 1 so we detect whether a next page exists without running COUNT(*)."`,
    seniorSay: `"Offset pagination drifts under concurrent inserts and degrades linearly. A composite (ts, id) keyset cursor backed by a matching composite B-tree index seeks in O(log n) with zero tie loss."`,
    labs: [
      {
        id: "l20-lab-1-cursor-page",
        title: "Lab 1: Implement Deterministic Tie-Safe Cursor Pagination (`limit + 1`)",
        badge: "Cursor Pagination",
        badgeClass: "badge-plum",
        filename: "cursor.js",
        promptHtml: `<p>Implement <code>paginateCursor(items, { cursor = null, limit = 2 })</code> over records <code>{ id: string, ts: number }</code> ordered <strong>ascending by <code>ts</code>, tie-broken ascending by <code>id</code></strong>:</p>
          <ul>
            <li>Throw an <code>Error</code> mentioning <code>"invalid"</code> if <code>!Number.isSafeInteger(limit) || limit &lt; 1</code>.</li>
            <li>When <code>cursor</code> is non-null (<code>{ ts, id }</code>), keep only items strictly after it: <code>item.ts &gt; cursor.ts || (item.ts === cursor.ts &amp;&amp; item.id &gt; cursor.id)</code>.</li>
            <li>Use the <code>limit + 1</code> slice technique to set <code>hasNext</code>, returning <code>{ data, nextCursor, hasNext }</code> (where <code>nextCursor</code> is <code>{ ts, id }</code> of the last item in <code>data</code> when <code>hasNext</code> is <code>true</code>, otherwise <code>null</code>). Never mutate <code>items</code>!</li>
          </ul>`,
        starterCode: `function paginateCursor(items, { cursor = null, limit = 2 } = {}) {
  return { data: [], nextCursor: null, hasNext: false };
}`,
        exportNames: ["paginateCursor"],
        hints: [
          `Validate <code>limit</code>, then sort a shallow copy: <code>[...items].sort((a, b) =&gt; a.ts - b.ts || (a.id &lt; b.id ? -1 : a.id &gt; b.id ? 1 : 0))</code>.`,
          `Filter items strictly greater than <code>cursor</code> when <code>cursor</code> is provided, then take <code>filtered.slice(0, limit + 1)</code>.`,
          `Set <code>hasNext = extra.length &gt; limit</code> and trim <code>data = hasNext ? extra.slice(0, limit) : extra</code>.`,
        ],
        solutionNote: `Composite <code>(ts, id)</code> keyset comparison is the exact paging primitive used in <code>LedgerFlow</code> and Mock <code>M01</code>.`,
        solutionCode: `function paginateCursor(items, { cursor = null, limit = 2 } = {}) {
  if (!Number.isSafeInteger(limit) || limit < 1) {
    throw new Error("Invalid limit");
  }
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
          { name: "Pages across tied timestamps without skipping or duplicating rows", run: ({ paginateCursor }, { assertEq }) => {
            const items = [{ id: "b", ts: 10 }, { id: "a", ts: 10 }, { id: "c", ts: 10 }, { id: "d", ts: 11 }];
            const p1 = paginateCursor(items, { limit: 2 });
            assertEq(p1.data.map((x) => x.id), ["a", "b"]);
            assertEq(p1.hasNext, true);
            const p2 = paginateCursor(items, { cursor: p1.nextCursor, limit: 2 });
            assertEq(p2.data.map((x) => x.id), ["c", "d"]);
            assertEq(p2.hasNext, false);
            assertEq(p2.nextCursor, null);
          }},
          { name: "Empty dataset returns empty data and null nextCursor", run: ({ paginateCursor }, { assertEq }) => assertEq(paginateCursor([], { limit: 3 }), { data: [], nextCursor: null, hasNext: false }) },
          { name: "Rejects invalid limit <= 0 without mutating input array", run: ({ paginateCursor }, { assertEq, assertThrows }) => {
            const raw = [{ id: "b", ts: 2 }, { id: "a", ts: 1 }];
            assertThrows(() => paginateCursor(raw, { limit: 0 }), "invalid");
            assertEq(raw.map((x) => x.id), ["b", "a"]);
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l20-q1",
        tag: "Keyset Ties",
        prompt: "Why does a pagination cursor using only `created_at` (without `id`) silently drop items in production?",
        correctIndex: 0,
        summary: "Strict `created_at > lastTs` skips remaining items sharing that exact millisecond.",
        options: [
          { text: "Items sharing one millisecond get skipped across pages", why: "Adding unique `id` as tie-breaker makes `(created_at, id)` strictly total-ordered." },
          { text: "SQLite refuses to index integer epoch timestamp columns", why: "SQLite and Postgres index 64-bit integer timestamps efficiently via B-trees." },
          { text: "HTTP gateways strip numeric cursor query string values", why: "Opaque or query cursors transmit normally over HTTP." },
          { text: "Offset queries randomize row ordering on small tables", why: "Any query without a unique `ORDER BY` tie-breaker can return non-deterministic ties." },
        ],
      },
      {
        id: "l20-q2",
        tag: "Bounded Memory",
        prompt: "A service must count `ERROR` lines inside an 8 GB log file inside a 512 MB container. Which approach prevents OOM?",
        correctIndex: 3,
        summary: "Lazy line iterators (`useLines` / generators) keep memory `O(1)` per line.",
        options: [
          { text: "Call readLines loading all strings into one list", why: "Materializing 8 GB of UTF-16/object strings immediately triggers `OutOfMemoryError`." },
          { text: "Read entire bytes array then split on newlines", why: "Allocates both an 8 GB byte buffer and millions of substring objects simultaneously." },
          { text: "Serialize the whole file into a JSON array", why: "Multiplies memory usage even further and crashes immediately." },
          { text: "Stream lines lazily using useLines or generator yield", why: "Processes one line at a time in constant `O(1)` buffer memory." },
        ],
      },
      {
        id: "l20-q3",
        tag: "Android Paging 3",
        prompt: "In Android's offline-first `Paging 3` architecture, what is the role of `RemoteMediator`?",
        correctIndex: 1,
        summary: "`RemoteMediator` fetches network pages on boundary exhaustion and writes them into Room SSOT.",
        options: [
          { text: "Renders LazyColumn rows directly onto the GPU canvas", why: "UI rendering belongs to Compose `LazyColumn`, never the data-layer mediator." },
          { text: "Fetches network pages into Room single source storage", why: "Room remains the single source of truth feeding `PagingSource` to the UI cleanly offline." },
          { text: "Replaces Android Keystore for encrypting bearer auth tokens", why: "Token encryption uses DataStore + Tink, not `RemoteMediator`." },
          { text: "Disables SQLite transactions so inserts skip disk writes", why: "`RemoteMediator` specifically wraps cache refresh + remote keys inside a Room `@Transaction`!" },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Matching SQL Index", q: `"If your query sorts by ORDER BY created_at DESC, id DESC, why does an index on (created_at ASC, id DESC) hurt performance?"` },
      { title: "Probe 2 · Opaque Cursor Encoding", q: `"Why do production APIs Base64-encode {ts, id} as an opaque cursor token instead of exposing raw SQL column names?"` },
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
    lead: "Master Meta's 60-minute AI-enabled multi-file CoderPad round—chat-only model picker, 18/24/18 phase checkpoints, and a full `LinkLock` 3-phase simulation.",
    sourceHtml: `<a href="https://www.hellointerview.com/practice/ai-coding" target="_blank" rel="noopener">Hello Interview: Meta AI-Enabled Coding Guide</a>`,
    conceptHtml: `
      <p>Meta rolled out its <strong>60-minute AI-Enabled Coding Round</strong> inside multi-file CoderPad projects (paired elsewhere in the loop with an AI-free speed round and Mobile/Generalist System Design). Know the exact mechanics before interview day:</p>
      <ul>
        <li><strong>Workspace Layout &amp; Chat-Only Rule:</strong> Left file tree, center code/test runner, right instructions + built-in AI chat picker (Llama, Claude, GPT, Gemini variants). The assistant sees project files but <strong>replies in chat only</strong>—you decide what to apply and verify.</li>
        <li><strong>Higher Volume Bar:</strong> Because boilerplate is fast with AI, Meta grades you across a full 3-phase repository arc (<code>LinkLock</code>, <code>Schedulr</code>, <code>Fileshare</code>). Getting stuck in Phase 1 past minute 22 puts Senior E5 out of reach.</li>
        <li><strong>Exact Checkpoints:</strong> <strong>Min 0–4</strong> T-E-S-T triage &amp; run existing tests → <strong>Min 4–18</strong> Phase 1 bug fix green → <strong>Min 18–42</strong> Phase 2 feature extension green → <strong>Min 42–56</strong> Phase 3 scale/quota/concurrency green → <strong>Min 56–60</strong> trade-off summary.</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">LinkLockStore.kt · Meta Archetype: Expiry, Quota &amp; Revocation</span>
          <span class="badge badge-teal">Meta 3-Phase Arc</span>
        </div>
        <pre><code><span class="tok-cmt">// Phase 1 AI bug: strict &gt; lets link resolve at exact expiration millisecond + increments revoked links!</span>
<span class="tok-bad">if (clock() &gt; link.expiresAtMs) return Expired</span>
<span class="tok-bad">link.uses++ // increments BEFORE checking maxUses or revoked flag!</span>

<span class="tok-cmt">// Audited 3-phase order: revoked -&gt; expired (&gt;=) -&gt; quota (&gt;= maxUses) -&gt; atomic increment</span>
<span class="tok-good">if (link.revoked) return ResolveResult.Revoked</span>
<span class="tok-good">if (clock() &gt;= link.expiresAtMs) return ResolveResult.Expired</span>
<span class="tok-good">if (link.uses &gt;= link.maxUses) return ResolveResult.QuotaExceeded</span>
<span class="tok-good">link.uses += 1</span></code></pre>
        <div class="code-caption">
          <strong>Classic Meta evaluation signal:</strong> Checking failure guards in deterministic precedence order <em>before</em> mutating usage counters prevents failed attempts from burning user quota or mutating terminal states.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Kotlin Meta CoderPad clean domain model (LinkLock archetype)
sealed interface LinkOutcome {
    data class Active(val targetUrl: String, val remainingUses: Int) : LinkOutcome
    data class Blocked(val reason: String) : LinkOutcome // not_found | revoked | expired | quota_exceeded
}

class LinkLockService(private val nowMs: () -> Long) {
    private data class Entry(val target: String, val expiresAtMs: Long, val maxUses: Int, var uses: Int = 0, var revoked: Boolean = false)
    private val store = HashMap<String, Entry>()

    fun resolve(id: String): LinkOutcome {
        val e = store[id] ?: return LinkOutcome.Blocked("not_found")
        if (e.revoked) return LinkOutcome.Blocked("revoked")
        if (nowMs() >= e.expiresAtMs) return LinkOutcome.Blocked("expired")
        if (e.uses >= e.maxUses) return LinkOutcome.Blocked("quota_exceeded")
        e.uses++
        return LinkOutcome.Active(e.target, e.maxUses - e.uses)
    }
}`,
      java: `// Java CoderPad equivalent: ConcurrentHashMap.compute serializes concurrent resolves per link ID!
public ResolveResult resolve(String id) {
    AtomicReference<ResolveResult> out = new AtomicReference<>();
    store.compute(id, (k, entry) -> {
        if (entry == null) { out.set(ResolveResult.blocked("not_found")); return null; }
        if (entry.revoked()) { out.set(ResolveResult.blocked("revoked")); return entry; }
        if (clock.millis() >= entry.expiresAtMs()) { out.set(ResolveResult.blocked("expired")); return entry; }
        if (entry.uses() >= entry.maxUses()) { out.set(ResolveResult.blocked("quota_exceeded")); return entry; }
        Entry updated = entry.withUses(entry.uses() + 1);
        out.set(ResolveResult.ok(updated.target(), updated.maxUses() - updated.uses()));
        return updated;
    });
    return out.get();
}`,
      python: `# Python CoderPad: clean O(1) dict store with injected clock
class LinkStore:
    def __init__(self, now_fn):
        self._now = now_fn
        self._links = {}

    def resolve(self, link_id: str) -> dict:
        rec = self._links.get(link_id)
        if rec is None:
            return {"ok": False, "reason": "not_found"}
        if rec["revoked"]:
            return {"ok": False, "reason": "revoked"}
        if self._now() >= rec["expires_at_ms"]:
            return {"ok": False, "reason": "expired"}
        if rec["uses"] >= rec["max_uses"]:
            return {"ok": False, "reason": "quota_exceeded"}
        rec["uses"] += 1
        return {"ok": True, "target": rec["target"], "remainingUses": rec["max_uses"] - rec["uses"]}`,
    },
    juniorTrap: `"I spent 32 minutes polishing Phase 1 helper names and ran out of time before reaching Phase 3."`,
    midSay: `"Phase 1 tests are green at minute 16; let me confirm the quota and revocation precedence before building Phase 2."`,
    seniorSay: `"I checkpoint a passing test run every 10 minutes, enforce guard precedence (not_found → revoked → expired → quota) before mutating state, and call out ConcurrentHashMap.compute for Phase 3 thread safety."`,
    labs: [
      {
        id: "l21-lab-1-linklock",
        title: "Lab 1 (Meta 3-Phase Sim): Build & Audit the `LinkLock` Expiring Share-Link Store",
        badge: "Meta Archetype",
        badgeClass: "badge-teal",
        filename: "linkLock.js",
        promptHtml: `<p>Implement <code>createLinkStore(nowFn = () =&gt; Date.now())</code> returning <code>{ createLink(spec), resolveLink(id), revokeLink(id) }</code> across all 3 Meta phases:</p>
          <ul>
            <li><code>createLink({ id, target, expiresAtMs, maxUses })</code>: validate non-empty strings <code>id</code> &amp; <code>target</code>, finite <code>expiresAtMs</code>, and integer <code>maxUses &gt;= 1</code> (else throw <code>"invalid"</code>). Throw <code>"duplicate"</code> if <code>id</code> already exists. Do not mutate caller's <code>spec</code> object!</li>
            <li><code>revokeLink(id)</code>: returns <code>true</code> if <code>id</code> exists (marking it permanently revoked), or <code>false</code> if <code>id</code> does not exist.</li>
            <li><code>resolveLink(id)</code> in <code>O(1)</code> time checking precedence: missing → <code>{ ok: false, reason: "not_found" }</code>; revoked → <code>{ ok: false, reason: "revoked" }</code>; <code>nowFn() &gt;= expiresAtMs</code> → <code>{ ok: false, reason: "expired" }</code>; <code>uses &gt;= maxUses</code> → <code>{ ok: false, reason: "quota_exceeded" }</code>. Otherwise increment <code>uses</code> and return <code>{ ok: true, target, remainingUses }</code>.</li>
          </ul>`,
        starterCode: `function createLinkStore(nowFn = () => Date.now()) {
  // Starter has broken expiry boundary (> instead of >=) and missing quota/revocation!
  const links = [];
  return {
    createLink(spec) { links.push(spec); },
    revokeLink(id) { return false; },
    resolveLink(id) {
      const found = links.find((l) => l.id === id);
      if (!found) return { ok: false, reason: "not_found" };
      if (nowFn() > found.expiresAtMs) return { ok: false, reason: "expired" };
      return { ok: true, target: found.target, remainingUses: found.maxUses };
    }
  };
}`,
        exportNames: ["createLinkStore"],
        hints: [
          `Replace the <code>O(n)</code> <code>links</code> array with a <code>Map</code> storing a fresh internal record <code>{ target, expiresAtMs, maxUses, uses: 0, revoked: false }</code>.`,
          `In <code>createLink</code>, check validation first, then <code>if (store.has(id)) throw new Error("Duplicate link id");</code>.`,
          `In <code>resolveLink</code>, check <code>not_found</code> → <code>revoked</code> → <code>expired</code> (<code>nowFn() &gt;= rec.expiresAtMs</code>) → <code>quota_exceeded</code> (<code>rec.uses &gt;= rec.maxUses</code>) BEFORE incrementing <code>rec.uses++</code>.`,
        ],
        solutionNote: `Notice how replacing the starter's <code>links.find(...)</code> array with a <code>Map</code> hits Phase 3's <code>O(1)</code> lookup target automatically while preserving clean encapsulation.`,
        solutionCode: `function createLinkStore(nowFn = () => Date.now()) {
  const store = new Map();

  function createLink(spec) {
    if (
      !spec ||
      typeof spec.id !== "string" || !spec.id.trim() ||
      typeof spec.target !== "string" || !spec.target.trim() ||
      !Number.isFinite(spec.expiresAtMs) ||
      !Number.isSafeInteger(spec.maxUses) || spec.maxUses < 1
    ) {
      throw new Error("Invalid link specification");
    }
    if (store.has(spec.id)) {
      throw new Error("Duplicate link id: " + spec.id);
    }
    store.set(spec.id, {
      target: spec.target,
      expiresAtMs: spec.expiresAtMs,
      maxUses: spec.maxUses,
      uses: 0,
      revoked: false,
    });
  }

  function revokeLink(id) {
    if (!store.has(id)) return false;
    store.get(id).revoked = true;
    return true;
  }

  function resolveLink(id) {
    const rec = store.get(id);
    if (!rec) return { ok: false, reason: "not_found" };
    if (rec.revoked) return { ok: false, reason: "revoked" };
    if (nowFn() >= rec.expiresAtMs) return { ok: false, reason: "expired" };
    if (rec.uses >= rec.maxUses) return { ok: false, reason: "quota_exceeded" };
    rec.uses += 1;
    return {
      ok: true,
      target: rec.target,
      remainingUses: rec.maxUses - rec.uses,
    };
  }

  return { createLink, revokeLink, resolveLink };
}`,
        tests: [
          {
            name: "Enforces maxUses quota and exact expiry boundary (now === expiresAtMs)",
            run: ({ createLinkStore }, { assertEq }) => {
              let now = 100;
              const s = createLinkStore(() => now);
              s.createLink({ id: "k1", target: "https://doc", expiresAtMs: 500, maxUses: 2 });
              assertEq(s.resolveLink("k1"), { ok: true, target: "https://doc", remainingUses: 1 });
              assertEq(s.resolveLink("k1"), { ok: true, target: "https://doc", remainingUses: 0 });
              assertEq(s.resolveLink("k1"), { ok: false, reason: "quota_exceeded" });

              s.createLink({ id: "k2", target: "https://exp", expiresAtMs: 200, maxUses: 5 });
              now = 200;
              assertEq(s.resolveLink("k2"), { ok: false, reason: "expired" });
            },
          },
          {
            name: "Revocation takes precedence over expiry/quota and handles unknown IDs",
            run: ({ createLinkStore }, { assertEq }) => {
              let now = 100;
              const s = createLinkStore(() => now);
              s.createLink({ id: "r1", target: "https://sec", expiresAtMs: 200, maxUses: 1 });
              assertEq(s.revokeLink("missing"), false);
              assertEq(s.revokeLink("r1"), true);
              now = 999;
              assertEq(s.resolveLink("r1"), { ok: false, reason: "revoked" });
              assertEq(s.resolveLink("missing"), { ok: false, reason: "not_found" });
            },
          },
          {
            name: "Rejects invalid specs and duplicate IDs without mutating caller object",
            run: ({ createLinkStore }, { assertEq, assertThrows }) => {
              const s = createLinkStore(() => 0);
              const spec = { id: "d1", target: "https://a", expiresAtMs: 100, maxUses: 1 };
              s.createLink(spec);
              s.resolveLink("d1");
              assertEq(Object.keys(spec).sort(), ["expiresAtMs", "id", "maxUses", "target"]);
              assertThrows(() => s.createLink(spec), "duplicate");
              assertThrows(() => s.createLink({ id: "", target: "x", expiresAtMs: 10, maxUses: 1 }), "invalid");
              assertThrows(() => s.createLink({ id: "x", target: "x", expiresAtMs: 10, maxUses: 0 }), "invalid");
            },
          },
        ],
      },
    ],
    quizzes: [
      {
        id: "l21-q1",
        tag: "Meta Pacing",
        prompt: "You reach minute 23 of a 60-minute Meta CoderPad AI round and Phase 1 passes 7 of 8 tests. What is your best move?",
        correctIndex: 1,
        summary: "Bisect the single failing assertion immediately so Phases 2 and 3 aren't starved.",
        options: [
          { text: "Spend twenty minutes renaming fields across all files", why: "Cosmetic churn burns Phase 2 time completely without advancing functional signal." },
          { text: "Bisect that single assertion now and advance promptly", why: "Nails the remaining boundary bug quickly while protecting 35+ minutes for Phases 2 and 3." },
          { text: "Comment out the failing test and claim victory", why: "Instant integrity failure visible in both live screen-share and playback logs." },
          { text: "Delete all project files and rebuild from zero", why: "Throws away working code and guarantees an unfinished repository." },
        ],
      },
      {
        id: "l21-q2",
        tag: "CoderPad Chat Mechanics",
        prompt: "In Meta's CoderPad AI-enabled environment, how does the built-in model assistant interact with your files?",
        correctIndex: 2,
        summary: "It reads project files for context and replies in chat—you review and apply edits.",
        options: [
          { text: "It silently commits code directly to production git", why: "CoderPad runs an isolated sandbox with no external git push access." },
          { text: "It hides all prompts from the human interviewer", why: "Every prompt and model reply is visible to your interviewer and saved in playback." },
          { text: "It reads repo context and replies inside chat", why: "You steer via chat prompts, audit the proposed snippet, and wire changes cleanly." },
          { text: "It disables the test runner whenever chat opens", why: "Running tests frequently alongside chat is expected and encouraged." },
        ],
      },
      {
        id: "l21-q3",
        tag: "Concurrency Follow-Up",
        prompt: "In `LinkLock`, `maxUses = 1`. Two threads call `resolveLink('k1')` simultaneously on a plain `HashMap`. What breaks?",
        correctIndex: 0,
        summary: "Both threads read `uses == 0` before either increments, allowing 2 downloads on a 1-use link!",
        options: [
          { text: "Concurrent threads read zero usage and succeed twice", why: "Classic check-then-act race; synchronize per-key via `ConcurrentHashMap.compute` or atomic SQL UPDATE." },
          { text: "HashMap automatically locks entries across all worker threads", why: "`HashMap` has zero synchronization and can even corrupt buckets under concurrent writes." },
          { text: "Immutable strings expire ten seconds earlier under load", why: "String immutability does not alter numeric expiration timestamps." },
          { text: "Java runtime turns maxUses into negative infinity values", why: "No automatic value corruption occurs; lost increment synchronization is the defect." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Password-Protected Links", q: `"If Phase 2 adds an optional link password, why must you store a hash (or compare digests in constant time) rather than plain ` + "`==`" + `?"` },
      { title: "Probe 2 · Expired Link Cleanup", q: `"If 10 million expired links sit unread in memory, how do you reclaim RAM without pausing live resolves?"` },
    ],
  },

  // ===================== L22 =====================
  {
    id: "lesson-22",
    num: "22",
    slug: "0022-canva-shopify-byoe-playbook",
    phaseLabel: "Phase 6 · Live Loop Playbooks",
    title: "Playbook: Canva & Shopify Open-AI / Agentic BYOE Rounds",
    levelLabel: "Mid L4 + Senior L5",
    lead: "When Cursor, Copilot, Claude, or Android Studio Gemini Agent is explicitly mandatory, typing code is easy. Win on pre-flight IDE readiness, hunk discipline, and ACL/domain rigor.",
    sourceHtml: `<a href="https://www.canva.dev/blog/engineering/yes-you-can-use-ai-in-our-interviews/" target="_blank" rel="noopener">Canva Engineering: Mandatory AI Policy</a>`,
    conceptHtml: `
      <p>Canva and Shopify pioneered open-AI / <strong>BYOE (Bring Your Own Everything)</strong> interviews—and by 2027 dozens of mid-tech product companies use the exact same format. Because every candidate has Cursor, Claude Code, or Gemini Agent running in their own IDE, <em>merely getting a working happy path scores below bar</em>.</p>
      <p>Prepare and execute your BYOE workflow with zero friction:</p>
      <ul>
        <li><strong>24 Hours Before (Pre-Flight Setup):</strong> Have a pre-warmed, empty Kotlin/Gradle (and Java or Python) starter template with JUnit 5 + <code>coroutines-test</code> already cached offline so Gradle sync never eats 8 minutes on Zoom! Set editor font to <code>15–16px</code>, mute OS notifications, and dock your AI panel + test runner side-by-side.</li>
        <li><strong>During Development (Agentic Hunk Etiquette):</strong> Narrate <em>before</em> prompting, restrict the agent to 1 file per step, verbally call out any line you edit or reject in the proposed hunk, and run tests every 2–3 minutes.</li>
        <li><strong>During Discussion (Final 15 Min):</strong> Expect deep probing on permission precedence, cyclic graphs, caching invalidation, and what you would harden before production rollout.</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">AclEvaluator.kt · Fileshare Archetype: Allow-First Bug vs. Closest-Deny Precedence</span>
          <span class="badge badge-sage">BYOE Archetype</span>
        </div>
        <pre><code><span class="tok-cmt">// Buggy AI ACL walk: checks root/ancestor readers without checking explicit local block or cycles!</span>
<span class="tok-bad">fun canRead(id: String?, user: String, nodes: Map&lt;String, Node&gt;): Boolean {</span>
<span class="tok-bad">    val n = nodes[id] ?: return false</span>
<span class="tok-bad">    return user in n.readers || canRead(n.parentId, user, nodes) // ignores n.blocked + infinite loop on cycle!</span>
<span class="tok-bad">}</span>

<span class="tok-cmt">// Senior fix: visited cycle guard + explicit block at current level overrides inherited parent allow</span>
<span class="tok-good">if (user in node.blocked) return false // closest explicit deny wins immediately!</span>
<span class="tok-good">if (user in node.readers) return true</span></code></pre>
        <div class="code-caption">
          <strong>Security invariant:</strong> In hierarchical folder permissions (Google Drive, Canva folders, GitHub orgs), an explicit <code>blocked</code> rule on a child document must override an inherited <code>readers</code> grant on the parent folder.
        </div>
      </div>`,
    langTabs: {
      kotlin: `data class AclNode(val parentId: String?, val readers: Set<String> = emptySet(), val blocked: Set<String> = emptySet())

fun canRead(nodeId: String, userId: String, nodes: Map<String, AclNode>): Boolean {
    val visited = HashSet<String>()
    var currId: String? = nodeId
    while (currId != null && visited.add(currId)) { // visited.add returns false on cycle!
        val node = nodes[currId] ?: return false
        if (userId in node.blocked) return false
        if (userId in node.readers) return true
        currId = node.parentId
    }
    return false
}`,
      java: `public boolean canRead(String nodeId, String userId, Map<String, AclNode> nodes) {
    Set<String> visited = new HashSet<>();
    String curr = nodeId;
    while (curr != null && visited.add(curr)) {
        AclNode node = nodes.get(curr);
        if (node == null) return false;
        if (node.blocked().contains(userId)) return false;
        if (node.readers().contains(userId)) return true;
        curr = node.parentId();
    }
    return false;
}`,
      python: `def can_read(node_id: str, user_id: str, nodes: dict[str, dict]) -> bool:
    visited: set[str] = set()
    curr = node_id
    while curr and curr not in visited:
        visited.add(curr)
        node = nodes.get(curr)
        if not node:
            return False
        if user_id in node.get("blocked", ()):
            return False
        if user_id in node.get("readers", ()):
            return True
        curr = node.get("parentId")
    return False`,
    },
    juniorTrap: `"My Gradle build downloaded dependencies for 9 minutes on Zoom, then I accepted a 200-line Cursor diff without testing cycle or deny-override cases."`,
    midSay: `"My local Kotlin JUnit template is ready. Let's align on closest-node deny precedence before I ask the assistant to scaffold the node lookup."`,
    seniorSay: `"Since AI removes boilerplate friction, let's lock down same-node deny-vs-allow precedence and cycle safety upfront, build in small verified hunks, and save 12 minutes to discuss permission cache invalidation."`,
    labs: [
      {
        id: "l22-lab-1-acl-check",
        title: "Lab 1: Hierarchical Folder ACL Evaluator (`Canva / Fileshare` Archetype)",
        badge: "BYOE Archetype",
        badgeClass: "badge-sage",
        filename: "acl.js",
        promptHtml: `<p>Implement <code>canRead(nodeId, userId, nodes)</code> for a collaborative folder tree where <code>nodes[id]</code> is <code>{ parentId: string|null, readers: string[], blocked: string[] }</code>:</p>
          <ul>
            <li>Walk upward from <code>nodeId</code> toward root via <code>parentId</code>.</li>
            <li>At any level, <code>blocked</code> takes strict precedence over <code>readers</code> (even on the <strong>same node</strong>, and a closer child <code>blocked</code> overrides an ancestor <code>readers</code>!).</li>
            <li>If a node is missing or a <code>parentId</code> cycle is encountered without finding a grant, return <code>false</code> safely without hanging.</li>
          </ul>`,
        starterCode: `function canRead(nodeId, userId, nodes) {
  return false;
}`,
        exportNames: ["canRead"],
        hints: [
          `Track <code>const visited = new Set();</code> and loop <code>while (currId &amp;&amp; !visited.has(currId))</code>.`,
          `Check <code>(node.blocked || []).includes(userId)</code> BEFORE <code>(node.readers || []).includes(userId)</code> so deny always beats allow at the same level!`,
        ],
        solutionNote: `Checking <code>blocked</code> before <code>readers</code> at each hop upward naturally enforces both same-node deny precedence and closest-ancestor override.`,
        solutionCode: `function canRead(nodeId, userId, nodes) {
  if (!nodeId || !userId || !nodes) return false;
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
          { name: "Inherits read permission from parent workspace folder", run: ({ canRead }, { assertEq }) => assertEq(canRead("doc1", "ada", { root: { parentId: null, readers: ["ada"], blocked: [] }, doc1: { parentId: "root", readers: [], blocked: [] } }), true) },
          { name: "Child explicit block overrides parent read grant", run: ({ canRead }, { assertEq }) => assertEq(canRead("doc1", "ada", { root: { parentId: null, readers: ["ada"], blocked: [] }, doc1: { parentId: "root", readers: [], blocked: ["ada"] } }), false) },
          { name: "Same-node block overrides same-node read grant", run: ({ canRead }, { assertEq }) => assertEq(canRead("doc1", "ada", { doc1: { parentId: null, readers: ["ada"], blocked: ["ada"] } }), false) },
          { name: "Terminates safely returning false on cyclic parent pointers", run: ({ canRead }, { assertEq }) => assertEq(canRead("a", "ada", { a: { parentId: "b", readers: [], blocked: [] }, b: { parentId: "a", readers: [], blocked: [] } }), false) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l22-q1",
        tag: "BYOE Judgment",
        prompt: "In a Canva mandatory-AI round, your assistant generates a passing baseline in 4 minutes with 35 minutes left. What earns a Strong Hire?",
        correctIndex: 2,
        summary: "Use the saved typing time to prove edge-case rigor, tests, and architectural trade-offs.",
        options: [
          { text: "End the call early declaring your solution finished", why: "Forfeits the entire edge-case audit, testing, and architectural discussion rubric." },
          { text: "Generate four unrequested microservices just to look busy", why: "Bloats the workspace with speculative code you will struggle to defend." },
          { text: "Audit edge cases, expand tests, and discuss scale", why: "Directly satisfies Canva's Development and Discussion rubrics for senior ownership." },
          { text: "Prompt the assistant to praise your design aloud", why: "Adds zero verification signal; interviewers want *your* critical review." },
        ],
      },
      {
        id: "l22-q2",
        tag: "Pre-Flight BYOE Setup",
        prompt: "What pre-interview preparation avoids the #1 time-waster for Android/Kotlin engineers in BYOE rounds?",
        correctIndex: 0,
        summary: "Pre-syncing a minimal offline-cached Gradle + JUnit template prevents 10-minute dependency downloads.",
        options: [
          { text: "Pre-cache a minimal Gradle JUnit starter project offline", why: "Lets you run tests in 1 second on minute one instead of waiting on Maven downloads." },
          { text: "Install twelve untested IDE plugins right before joining", why: "Last-minute plugin updates frequently freeze IDEs or break keybindings mid-call." },
          { text: "Leave chat and email alert banners visible onscreen", why: "Pop-up notifications distract you and leak private messages on screen-share." },
          { text: "Configure your editor font size to eight pixels", why: "Tiny text makes it impossible for your interviewer to follow your diff reviews." },
        ],
      },
      {
        id: "l22-q3",
        tag: "ACL Security",
        prompt: "In `canRead`, user `ada` appears in BOTH `readers` and `blocked` on folder `F`. Which rule must win?",
        correctIndex: 3,
        summary: "Explicit deny (`blocked`) must always override allow (`readers`) at the same specificity.",
        options: [
          { text: "Allow wins whenever readers list is checked first", why: "Fail-open ordering leaks confidential documents when an admin blocks a compromised member." },
          { text: "Throw an unhandled crash bringing down the server", why: "Data configuration overlaps must resolve deterministically, never crash the service." },
          { text: "Flip a random coin on every read request", why: "Authorization decisions must be 100% deterministic and fail-closed." },
          { text: "Explicit deny wins so access fails closed safely", why: "Checking `blocked` before `readers` guarantees fail-closed security on conflicting entries." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Group & Team Membership", q: `"If permissions can be granted to groups (e.g. 'eng-team') as well as user IDs, how do you extend canRead without making every check O(depth × groups)?"` },
      { title: "Probe 2 · Permission Cache Revocation", q: `"If you cache ` + "`canRead`" + ` results for 60 seconds at 50k RPS, how do you ensure revoking access on a sensitive folder takes effect immediately?"` },
    ],
  },

  // ===================== L23 =====================
  {
    id: "lesson-23",
    num: "23",
    slug: "0023-google-code-comprehension-playbook",
    phaseLabel: "Phase 6 · Live Loop Playbooks",
    title: "Playbook: Google Gemini Code Comprehension & Fault Audits",
    levelLabel: "Senior L5 Focus",
    lead: "Navigate Google's 60-minute Code Comprehension round (unfamiliar 200–500 line codebase + embedded Gemini): 3-sentence summaries, overflow audits, and surgical diffs.",
    sourceHtml: `<a href="../reference/company-matrix.html">Company Matrix: Google Gemini Pilot</a>`,
    conceptHtml: `
      <p>Google introduced its <strong>Code Comprehension</strong> round (with **Gemini** embedded directly inside the interview environment and outside tools strictly prohibited) to evaluate how engineers read, diagnose, and safely evolve unfamiliar 200–500 line codebases.</p>
      <p>Win every Code Comprehension round with three disciplined habits:</p>
      <ol>
        <li><strong>Deliver a 3-Sentence Module Summary Before Editing:</strong> State (1) the business invariant the module owns, (2) the input → state → output data path, and (3) the exact fault seam (overflow, race, off-by-one, or unclosed resource).</li>
        <li><strong>Audit Gemini for Arithmetic &amp; Subtlety Traps:</strong> LLMs routinely write <code>baseMs * (1 &lt;&lt; attempt)</code> for retry backoff—which overflows 32-bit signed integers into a <strong>negative delay at <code>attempt = 31</code></strong>, triggering an instant zero-delay retry DDoS against a recovering server!</li>
        <li><strong>Keep Diffs Surgical:</strong> Do not reformat untouched methods or rename public APIs; touch only lines directly tied to the defect and its unit tests.</li>
      </ol>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">RetryBackoff.kt · 32-Bit Signed Shift Overflow vs. Capped Jittered Backoff</span>
          <span class="badge badge-rust">Fault Audit</span>
        </div>
        <pre><code><span class="tok-cmt">// Buggy snippet: (1 shl 31) == Int.MIN_VALUE (-2147483648) -&gt; negative sleep / retry storm!</span>
<span class="tok-bad">fun backoffMs(attempt: Int, baseMs: Long, maxMs: Long): Long =</span>
<span class="tok-bad">    minOf(maxMs, baseMs * (1 shl attempt)) // Int shift overflows BEFORE Long promotion!</span>

<span class="tok-cmt">// Audited fix: cap shift exponent early + add randomized jitter to prevent thundering herds</span>
<span class="tok-good">fun backoffMs(attempt: Int, baseMs: Long, maxMs: Long): Long {</span>
<span class="tok-good">    require(attempt &gt;= 0 &amp;&amp; baseMs &gt; 0 &amp;&amp; maxMs &gt;= baseMs)</span>
<span class="tok-good">    val shift = minOf(attempt, 60) // 1L shl 60 fits safely in positive 64-bit Long</span>
<span class="tok-good">    val raw = if (baseMs &gt; maxMs shr shift) maxMs else baseMs shl shift</span>
<span class="tok-good">    return minOf(maxMs, raw)</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Why Google interviewers love this bug:</strong> <code>1 shl attempt</code> in Kotlin (or <code>1 &lt;&lt; attempt</code> in Java/JS) performs 32-bit signed arithmetic even when multiplied by a <code>Long</code>!
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Kotlin Android / OkHttp retry interceptor helper: overflow-safe + full jitter
fun computeJitteredBackoffMs(
    attempt: Int,
    baseMs: Long,
    maxMs: Long,
    randomDouble: () -> Double = kotlin.random.Random::nextDouble
): Long {
    require(attempt >= 0 && baseMs > 0 && maxMs >= baseMs) { "Invalid backoff args" }
    val exp = Math.pow(2.0, minOf(attempt, 62).toDouble())
    val capped = minOf(maxMs.toDouble(), baseMs.toDouble() * exp)
    return (capped * randomDouble()).toLong().coerceIn(0L, maxMs)
}`,
      java: `// Java: guard shift exponent and overflow before multiplying
public static long computeCappedBackoffMs(int attempt, long baseMs, long maxMs) {
    if (attempt < 0 || baseMs <= 0 || maxMs < baseMs) {
        throw new IllegalArgumentException("Invalid backoff params");
    }
    double capped = Math.min((double) maxMs, baseMs * Math.pow(2.0, Math.min(attempt, 62)));
    return (long) capped;
}`,
      python: `# Python ints have arbitrary precision, yet unbound 2 ** 100000 wastes CPU & memory!
def compute_backoff_ms(attempt: int, base_ms: int, max_ms: int, jitter: float = 0.0, rand_fn=lambda: 0.5) -> int:
    if attempt < 0 or base_ms <= 0 or max_ms < base_ms or not (0.0 <= jitter <= 1.0):
        raise ValueError("Invalid backoff parameters")
    capped = min(max_ms, base_ms * (1 << min(attempt, 62)))
    factor = 1.0 - jitter + 2.0 * jitter * rand_fn()
    return int(max(0.0, min(float(max_ms), capped * factor)))`,
    },
    juniorTrap: `"I asked Gemini to rewrite the whole 350-line file instead of isolating the 4-line retry overflow bug."`,
    midSay: `"This helper computes exponential retry delays, and ' + "'1 << attempt'" + ' overflows 32-bit ints at attempt 31, so I'll cap the exponent."`,
    seniorSay: `"3-sentence summary: this scheduler spaces retries, flows through a bit-shift multiplier, and fails at attempt >= 31 due to signed 32-bit overflow plus zero jitter causing synchronized thundering herds. I'll patch only those two lines."`,
    labs: [
      {
        id: "l23-lab-1-backoff",
        title: "Lab 1: Audit & Fix an Exponential Backoff Helper (Overflow + Symmetric Jitter)",
        badge: "Fault Audit",
        badgeClass: "badge-rust",
        filename: "backoff.js",
        promptHtml: `<p>Fix <code>computeBackoffMs(attempt, baseMs, maxMs, jitterRatio = 0, randFn = () =&gt; 0.5)</code>:</p>
          <ul>
            <li>Validate safe integer <code>attempt &gt;= 0</code>, finite <code>baseMs &gt; 0</code>, finite <code>maxMs &gt;= baseMs</code>, and finite <code>0 &lt;= jitterRatio &lt;= 1</code>; otherwise throw an <code>Error</code> mentioning <code>"invalid"</code>.</li>
            <li>Prevent 32-bit shift overflow and <code>Infinity</code>/<code>NaN</code> for huge <code>attempt</code> (e.g., <code>attempt = 35</code> or <code>1000</code> must saturate cleanly at <code>maxMs</code>).</li>
            <li>Apply symmetric jitter around <code>capped</code>: <code>capped * (1 - jitterRatio + 2 * jitterRatio * randFn())</code>, clamped to <code>[0, maxMs]</code> and floored via <code>Math.floor</code>.</li>
          </ul>`,
        starterCode: `function computeBackoffMs(attempt, baseMs, maxMs, jitterRatio = 0, randFn = () => 0.5) {
  return baseMs * (1 << attempt); // BUG: signed 32-bit shift overflows negative at attempt = 31!
}`,
        exportNames: ["computeBackoffMs"],
        hints: [
          `Validate all four numeric parameters upfront and throw <code>new Error("Invalid backoff parameters")</code> when broken.`,
          `Avoid bitwise <code>&lt;&lt;</code> completely: <code>const capped = Math.min(maxMs, baseMs * Math.pow(2, Math.min(attempt, 62)));</code> never overflows to negative or <code>NaN</code>.`,
          `Multiply <code>capped</code> by <code>(1 - jitterRatio + 2 * jitterRatio * randFn())</code>, clamp to <code>[0, maxMs]</code>, and apply <code>Math.floor</code>.`,
        ],
        solutionNote: `Capping the exponent at 62 keeps <code>Math.pow(2, 62)</code> finite so <code>baseMs * exp</code> never hits <code>Infinity * 0 = NaN</code> edge cases and always clamps cleanly to <code>maxMs</code>.`,
        solutionCode: `function computeBackoffMs(attempt, baseMs, maxMs, jitterRatio = 0, randFn = () => 0.5) {
  if (
    !Number.isSafeInteger(attempt) || attempt < 0 ||
    !Number.isFinite(baseMs) || baseMs <= 0 ||
    !Number.isFinite(maxMs) || maxMs < baseMs ||
    !Number.isFinite(jitterRatio) || jitterRatio < 0 || jitterRatio > 1
  ) {
    throw new Error("Invalid backoff parameters");
  }
  const exp = Math.pow(2, Math.min(attempt, 62));
  const capped = Math.min(maxMs, baseMs * exp);
  const factor = 1 - jitterRatio + 2 * jitterRatio * randFn();
  return Math.floor(Math.max(0, Math.min(maxMs, capped * factor)));
}`,
        tests: [
          { name: "Computes exponential growth and caps cleanly at maxMs", run: ({ computeBackoffMs }, { assertEq }) => {
            assertEq(computeBackoffMs(0, 100, 1000, 0), 100);
            assertEq(computeBackoffMs(2, 100, 1000, 0), 400);
            assertEq(computeBackoffMs(5, 100, 1000, 0), 1000);
          }},
          { name: "Never overflows negative on attempt 31, 35, or 1000", run: ({ computeBackoffMs }, { assertEq }) => {
            assertEq(computeBackoffMs(31, 100, 5000, 0), 5000);
            assertEq(computeBackoffMs(35, 100, 5000, 0), 5000);
            assertEq(computeBackoffMs(1000, 100, 5000, 0), 5000);
          }},
          { name: "Applies deterministic jitter clamped within [0, maxMs]", run: ({ computeBackoffMs }, { assertEq }) => {
            assertEq(computeBackoffMs(2, 100, 1000, 0.2, () => 0), 320);
            assertEq(computeBackoffMs(2, 100, 1000, 0.2, () => 1), 480);
            assertEq(computeBackoffMs(10, 100, 1000, 0.5, () => 1), 1000);
          }},
          { name: "Rejects negative attempts, inverted maxMs < baseMs, or invalid jitter", run: ({ computeBackoffMs }, { assertThrows }) => {
            assertThrows(() => computeBackoffMs(-1, 100, 1000), "invalid");
            assertThrows(() => computeBackoffMs(1, 1000, 500), "invalid");
            assertThrows(() => computeBackoffMs(1, 100, 500, 1.5), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l23-q1",
        tag: "32-Bit Shift Trap",
        prompt: "In Kotlin, Java, or JS, why does `baseMs * (1 << attempt)` cause a production incident when `attempt` reaches 31?",
        correctIndex: 0,
        summary: "Signed 32-bit shift flips the sign bit to `-2147483648`, causing zero-delay retry storms.",
        options: [
          { text: "Signed thirty-two-bit shift overflows into negative delay", why: "`1 << 31` evaluates to `-2147483648`, turning backoff delay negative and hammering the server immediately!" },
          { text: "Left shift promotes integers into arbitrary BigDecimals", why: "Bitwise shifts stay in 32-bit signed `int` unless explicitly using `1L` with bounded shifts." },
          { text: "Compilers reject bitwise operators inside retry methods", why: "It compiles with zero errors, making it a classic silent production defect." },
          { text: "Bitwise shift operators divide delays toward zero", why: "Left shift multiplies by powers of two until signed integer overflow occurs." },
        ],
      },
      {
        id: "l23-q2",
        tag: "Google Gemini Policy",
        prompt: "During Google's 60-minute Code Comprehension round with embedded Gemini, which tool usage rule applies?",
        correctIndex: 2,
        summary: "Use only the embedded platform Gemini—external tools/overlays are strictly forbidden.",
        options: [
          { text: "Open personal Cursor and external browser tabs freely", why: "Outside AI tools are strictly prohibited when an embedded interview sandbox is provided." },
          { text: "Refuse touching Gemini because using it subtracts points", why: "The round explicitly grades 'AI fluency'—steering and validating Gemini effectively is part of the score!" },
          { text: "Use only embedded Gemini and verify every claim", why: "Follows sandbox integrity rules while demonstrating sharp prompt steering and code verification." },
          { text: "Paste the entire repository into public forums live", why: "Violates NDA and interview integrity immediately." },
        ],
      },
      {
        id: "l23-q3",
        tag: "Thundering Herd",
        prompt: "When 50,000 offline Android clients reconnect after a 2-minute outage, why is exponential backoff WITHOUT jitter dangerous?",
        correctIndex: 1,
        summary: "Deterministic backoff aligns all 50,000 retries onto identical synchronized timestamps.",
        options: [
          { text: "Android blocks network sockets unless delays are random", why: "OS sockets permit deterministic timers; server load spikes are the actual problem." },
          { text: "Synchronized retry waves repeatedly knock down recovering servers", why: "Jitter spreads retry traffic evenly across time so backend pods can recover smoothly." },
          { text: "Fixed delays corrupt local SQLite database indexes permanently", why: "Retry timing has zero impact on SQLite index integrity." },
          { text: "Exponential math disables TLS certificate validation on mobile", why: "Backoff scheduling is completely independent of TLS handshakes." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · 3-Sentence Drill", q: `"Look at Lab 1's solution and deliver a crisp 3-sentence summary (purpose, data flow, risky seam) out loud in 20 seconds."` },
      { title: "Probe 2 · Surgical Diffs", q: `"Why does reformatting 80 unrelated lines in an unfamiliar repo hurt you in both code comprehension interviews and real PR reviews?"` },
    ],
  },

  // ===================== L24 =====================
  {
    id: "lesson-24",
    num: "24",
    slug: "0024-hybrid-loop-survival",
    phaseLabel: "Phase 6 · Live Loop Playbooks",
    title: "Hybrid-Loop Survival: Verbal Defense & Closing Strong",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Tie your AI-assisted coding workflow to the rest of the 2027 full loop—closing every round with a Staff-grade recap before diving into Deep Android (Phase 7), AI-Free DSA (Phase 8), and System Design (Phase 9).",
    sourceHtml: `<a href="../reference/company-matrix.html">Company Matrix: 2027 Hybrid Loops</a>`,
    conceptHtml: `
      <p>In 2027, almost no FAANG or top mid-tech company hires Mid (L4/E4) or Senior (L5/E5) engineers from a single round type. Your onsite is a <strong>Hybrid Loop</strong>:</p>
      <ul>
        <li><strong>Round Type 1 — AI-Assisted Multi-File Coding (<code>L01–L23</code> + <code>M01–M06</code>):</strong> Graded on triage speed, C-I-C-N / hunk control, bug-audit rigor, and Phase 3 scaling.</li>
        <li><strong>Round Type 2 — Deep Android Runtime &amp; Architecture (<code>Phase 7: L25–L27</code>):</strong> Compose rendering &amp; stability, Coroutines/Flows, process death, Binder IPC, and 2027 <code>DataStore + Tink</code> / On-Device AI.</li>
        <li><strong>Round Type 3 — Strict AI-Free DSA Speed (<code>Phase 8: L28–L29</code> + <code>M07</code>):</strong> Cold coding fluency in Kotlin/Java/Python when AI is turned off (Meta Round 2, Google DSA, Uber, Apple, Anthropic).</li>
        <li><strong>Round Type 4 — Mobile &amp; API System Design + Senior Defense (<code>Phase 9: L30–L32</code> + <code>M08</code>):</strong> The level-deciding round separating L4 from L5.</li>
      </ul>
      <p><strong>The Final-3-Minutes Closing Script:</strong> Never end a coding round in awkward silence once tests pass. Deliver a crisp 3-bullet Staff PR summary: (1) <em>Invariants proven by tests</em>, (2) <em>Exact time &amp; space complexity</em> (including e.g. <code>O(u log k)</code> min-heap upgrade when <code>k &lt;&lt; u</code>), and (3) <em>Top 2 production hardening steps</em> (metrics/observability, concurrency lock, or rollout flag).</p>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">TopK.kt · Non-Deterministic Tie Order vs. Exact Heap / Comparator Contract</span>
          <span class="badge badge-teal">Cold Warmup</span>
        </div>
        <pre><code><span class="tok-cmt">// Sloppy tie-break: HashMap iteration order makes tied frequencies flaky across JVM runs!</span>
<span class="tok-bad">freq.entries.sortedByDescending { it.value }.take(k).map { it.key }</span>

<span class="tok-cmt">// Deterministic comparator: frequency DESC, then lexicographical word ASC</span>
<span class="tok-good">freq.entries.sortedWith(compareByDescending&lt;Map.Entry&lt;String, Int&gt;&gt; { it.value }.thenBy { it.key })</span>
<span class="tok-good">    .take(k).map { it.key }</span></code></pre>
        <div class="code-caption">
          <strong>Senior follow-up reflex:</strong> Always state that full sorting is <code>O(n + u log u)</code>, whereas a bounded size-<code>k</code> min-heap (with inverted tie-breaker so worse ties evict first!) drops time to <code>O(n + u log k)</code> when <code>u = 10M</code> and <code>k = 10</code>.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Kotlin O(n + u log k) bounded min-heap for Top-K (evicts lowest freq / lexicographically LARGER tie!)
fun topKFrequentHeap(words: List<String>, k: Int): List<String> {
    require(k >= 0) { "Invalid k" }
    if (k == 0 || words.isEmpty()) return emptyList()
    val freq = words.groupingBy { it }.eachCount()
    val minHeap = java.util.PriorityQueue<Map.Entry<String, Int>>(
        compareBy<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key }
    )
    for (entry in freq.entries) {
        minHeap.offer(entry)
        if (minHeap.size > k) minHeap.poll()
    }
    return MutableList(minHeap.size) { minHeap.poll().key }.asReversed()
}`,
      java: `public List<String> topKFrequent(List<String> words, int k) {
    if (k < 0) throw new IllegalArgumentException("Invalid k");
    if (k == 0 || words.isEmpty()) return List.of();
    Map<String, Integer> freq = new HashMap<>();
    for (String w : words) freq.merge(w, 1, Integer::sum);
    PriorityQueue<Map.Entry<String, Integer>> pq = new PriorityQueue<>(
        Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue)
            .thenComparing(Map.Entry::getKey, Comparator.reverseOrder())
    );
    for (var e : freq.entrySet()) {
        pq.offer(e);
        if (pq.size() > k) pq.poll();
    }
    List<String> out = new ArrayList<>();
    while (!pq.isEmpty()) out.add(pq.poll().getKey());
    Collections.reverse(out);
    return out;
}`,
      python: `from collections import Counter

def top_k_frequent(words: list[str], k: int) -> list[str]:
    if k < 0:
        raise ValueError("Invalid k")
    if k == 0 or not words:
        return []
    counts = Counter(words)
    # (-count, word) sorts frequency DESC and word ASC cleanly
    return [w for w, _ in sorted(counts.items(), key=lambda kv: (-kv[1], kv[0]))[:k]]`,
    },
    juniorTrap: `"Once the tests turned green with 4 minutes left, I stopped talking and waited silently for the interviewer."`,
    midSay: `"Here's the O(n + u log u) Map + sort baseline with deterministic alphabetical tie-breaking, and with a size-k min-heap we can optimize to O(n + u log k)."`,
    seniorSay: `"To wrap up: we verified empty, k=0, and tie-break invariants; runtime is O(n + u log u) or O(n + u log k) via a bounded min-heap; in production I'd bound cardinality with Count-Min Sketch / heavy-hitters if u is unbounded."`,
    labs: [
      {
        id: "l24-lab-1-topk",
        title: "Lab 1 (AI-Free Warmup): Top-K Frequent Terms With Deterministic Tie-Break",
        badge: "Core Pattern",
        badgeClass: "badge-teal",
        filename: "topK.js",
        promptHtml: `<p>Without peeking at hints, implement <code>topKFrequent(words, k)</code> returning the <code>k</code> most frequent strings sorted by <strong>frequency descending</strong>, tie-broken <strong>lexicographically ascending</strong>:</p>
          <ul>
            <li>Throw an <code>Error</code> mentioning <code>"invalid"</code> if <code>!Number.isSafeInteger(k) || k &lt; 0</code>.</li>
            <li>Return <code>[]</code> when <code>k === 0</code> or <code>words</code> is empty.</li>
            <li>Use a <code>Map</code> so reserved names like <code>"constructor"</code> or <code>"toString"</code> never collide with <code>Object.prototype</code>.</li>
          </ul>`,
        starterCode: `function topKFrequent(words, k) {
  return [];
}`,
        exportNames: ["topKFrequent"],
        hints: [
          `Validate <code>Number.isSafeInteger(k) &amp;&amp; k &gt;= 0</code>, returning <code>[]</code> early for <code>k === 0 || words.length === 0</code>.`,
          `Count occurrences in <code>const freq = new Map()</code>, then sort entries with <code>b[1] - a[1] || (a[0] &lt; b[0] ? -1 : a[0] &gt; b[0] ? 1 : 0)</code> and slice <code>0..k</code>.`,
        ],
        solutionNote: `Clean warmup bridging directly into Phase 8's dedicated AI-Free Hybrid DSA drills (<code>L28–L29</code> and <code>M07</code>).`,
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
          { name: "Orders by frequency desc then alphabetical asc on ties", run: ({ topKFrequent }, { assertEq }) => assertEq(topKFrequent(["kotlin", "java", "kotlin", "python", "java", "compose"], 2), ["java", "kotlin"]) },
          { name: "Handles k larger than unique count and k = 0", run: ({ topKFrequent }, { assertEq }) => {
            assertEq(topKFrequent(["a", "a", "b"], 10), ["a", "b"]);
            assertEq(topKFrequent(["a"], 0), []);
          }},
          { name: "Handles Object.prototype key names safely and rejects negative k", run: ({ topKFrequent }, { assertEq, assertThrows }) => {
            assertEq(topKFrequent(["constructor", "constructor", "toString"], 1), ["constructor"]);
            assertThrows(() => topKFrequent(["a"], -1), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l24-q1",
        tag: "Closing Strong",
        prompt: "You finish a Senior coding round with all tests green and 3 minutes left on the clock. What closes strongest?",
        correctIndex: 3,
        summary: "Deliver a crisp PR-style recap of verified invariants, Big-O, and top 2 production next steps.",
        options: [
          { text: "Start refactoring working code into brand new files", why: "Risks breaking green tests right as the clock hits zero." },
          { text: "Wait silently onscreen until the video call ends", why: "Leaves easy Senior rubric points on trade-offs and production ownership unclaimed." },
          { text: "Apologize repeatedly aloud for using permitted AI tools", why: "Projects insecurity; thoughtful steering of allowed tools is an explicit positive signal." },
          { text: "Recap invariants, complexity, and two prod hardening steps", why: "Sounds like a trusted Senior teammate summarizing a clean PR and locks in Strong Hire signal." },
        ],
      },
      {
        id: "l24-q2",
        tag: "Heap Tie-Breaker",
        prompt: "In a size-`k` min-heap for Top-K (ties broken alphabetically ascending), which tied entry must sit at the heap root for eviction?",
        correctIndex: 1,
        summary: "The min-heap must evict the *worse* candidate first: lowest frequency, or lexicographically *larger* word on ties!",
        options: [
          { text: "Alphabetically smaller word so best answer gets evicted", why: "Putting `" + "apple" + "` above `" + "zebra" + "` in the min-heap evicts `" + "apple" + "` when size exceeds k!" },
          { text: "Alphabetically larger word so worse tie evicts first", why: "Inverting the tie-breaker (`thenByDescending { it.key }`) evicts `" + "zebra" + "` and retains `" + "apple" + "`." },
          { text: "Highest frequency word so top items drop immediately", why: "Evicting highest frequency computes Bottom-K, not Top-K." },
          { text: "Random heap ordering since ties never affect tests", why: "Deterministic tie-breaking is explicitly asserted in automated test suites." },
        ],
      },
      {
        id: "l24-q3",
        tag: "2027 Full-Loop Prep",
        prompt: "Why must a Junior Android Developer targeting 2027 FAANG L4/L5 pair AI-assisted coding prep with Deep Android, AI-Free DSA, and RADIO System Design?",
        correctIndex: 2,
        summary: "Hybrid loops evaluate all four pillars, and System Design + Android runtime depth decide L4 vs L5.",
        options: [
          { text: "Big Tech removed every system design interview round", why: "System Design remains the primary level-decider for L4/L5 across Big Tech and mid-tech." },
          { text: "Android roles never ask Compose or coroutine questions", why: "Mid/Senior Android loops probe Compose stability, Coroutines, and offline sync heavily." },
          { text: "Hybrid loops grade all four pillars for leveling", why: "Passing AI coding alone cannot rescue a failed AI-free coding round or weak Mobile System Design." },
          { text: "Companies permit Cursor inside every single round now", why: "AI-free rounds strictly forbid AI helpers; cold fluency remains mandatory." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Bucket Sort O(n)", q: `"When word frequencies are bounded by array length n, how can Bucket Sort solve Top-K without even the log k heap factor (when tie sorting fits)?"` },
      { title: "Probe 2 · Ready for Phase 7", q: `"Next up is Phase 7 (Deep Android Runtime: Compose internals, Coroutines, Process Death & 2027 Stack). Ready to dive into L25?"` },
    ],
  },
];
