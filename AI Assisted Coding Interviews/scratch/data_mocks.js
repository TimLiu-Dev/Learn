/* 6 Dedicated Mock AI Interviews (M01-M06): Android Kotlin, Spring Boot Java/Kotlin, Python */
const STD_RUBRIC = [
  { title: "1. Triage & Scoping", criteria: "Read files/tests before prompting; clarified invariants & non-goals." },
  { title: "2. AI Orchestration", criteria: "Used Ask/Plan before Edit; concise C-I-C-N prompts; no one-shot dumping." },
  { title: "3. Bug Audit Rigor", criteria: "Spotted semantic, concurrency, lifecycle, or security bugs before relying on tests." },
  { title: "4. Verification & Tests", criteria: "Verified edge cases, empty/null/tie states, and avoided tautological tests." },
  { title: "5. Live Defense & Scale", criteria: "Defended complexity, trade-offs, and handled Phase 3 curveball smoothly." },
];

module.exports = [
  // ===================== M01 =====================
  {
    id: "mock-01",
    code: "M01",
    slug: "m01-android-mid-feed-cache",
    track: "Android · Kotlin",
    levelLabel: "Mid L4/E4",
    companyStyle: "Meta / Uber / Block Android Practical",
    title: "Offline-First Feed Cache & Cursor Pagination",
    lead: "Diagnose a stale/duplicate Room + StateFlow feed bug, extend with cursor pagination, and handle coroutine cancellation cleanly.",
    localPath: "practice-repo/mocks/m01_android_feed/",
    localCmd: "Open FeedCacheBug.kt in your IDE (notes & JUnit contract included)",
    rules: "Start the 60-minute timer. Pretend you're sharing your screen with an Android interviewer. Do Phase 1 completely before clicking Unlock Phase 2!",
    phase1Html: `<p>Your team's offline feed shows <strong>duplicate posts</strong> after pull-to-refresh, and the Compose <code>LazyColumn</code> occasionally fails to update when a post is liked. Audit the AI-generated ViewModel snippet below and list all 3 bugs before fixing.</p>`,
    phase1Tabs: {
      kotlin: `class FeedViewModel(private val repo: FeedRepository) : ViewModel() {
  private val _items = MutableStateFlow(mutableListOf<Post>()) // BUG 1: mutable list reference!
  val items: StateFlow<List<Post>> = _items

  fun refresh() {
    GlobalScope.launch { // BUG 2: leaks past ViewModel clear!
      val fresh = repo.fetchPage(cursor = null)
      _items.value.addAll(fresh) // BUG 3: duplicates + skips recomposition!
    }
  }
}`,
    },
    phase2Html: `<p>Add deterministic <strong>cursor pagination</strong> (<code>loadNextPage()</code>): append unique posts ordered by <code>(createdAtMs DESC, id DESC)</code>, ignore duplicate taps while a page load is already in flight, and preserve existing cached posts on network failure while exposing a transient error message.</p>`,
    phase2Tabs: {
      kotlin: `data class FeedUiState(
  val items: List<Post> = emptyList(),
  val nextCursor: Cursor? = null,
  val isLoading: Boolean = false,
  val error: String? = null
)`,
    },
    phase3Html: `<p><strong>Product Curveball:</strong> Users toggle "Like" offline on post <code>#42</code> while a background page refresh returns the old server state (<code>liked=false</code>). How do you prevent the stale network page from wiping out the user's optimistic like?</p>
      <p><em>Target answer:</em> Track pending local mutations in a separate Room outbox table (or version/timestamp field) and merge pending local overrides on top of fresh server rows during cache upsert.</p>`,
    lab: {
      id: "m01-lab-merge",
      title: "Browser Checkpoint: Merge & Dedupe Feed Pages (Newest First)",
      badge: "M01 Core Logic",
      badgeClass: "badge-teal",
      filename: "feedMerge.js",
      promptHtml: `<p>Implement <code>mergeFeedPages(existing, incoming)</code> returning a new immutable list deduplicated by <code>id</code> (incoming wins on duplicate IDs), sorted by <code>createdAtMs</code> descending then <code>id</code> descending.</p>`,
      starterCode: `function mergeFeedPages(existing, incoming) {
  return [...existing, ...incoming];
}`,
      exportNames: ["mergeFeedPages"],
      hints: [`Store items in a <code>Map</code> keyed by <code>id</code>: insert <code>existing</code> first, then overwrite with <code>incoming</code>.`],
      solutionNote: `Matches exact offline Room upsert + immutable StateFlow list replacement.`,
      solutionCode: `function mergeFeedPages(existing, incoming) {
  const byId = new Map();
  for (const p of existing) byId.set(p.id, { ...p });
  for (const p of incoming) byId.set(p.id, { ...p });
  return Array.from(byId.values()).sort(
    (a, b) => b.createdAtMs - a.createdAtMs || (b.id < a.id ? -1 : b.id > a.id ? 1 : 0)
  );
}`,
      tests: [
        { name: "Deduplicates by id (incoming wins) and sorts newest first", run: ({ mergeFeedPages }, { assertEq }) => assertEq(mergeFeedPages([{ id: "1", createdAtMs: 100, liked: false }], [{ id: "1", createdAtMs: 100, liked: true }, { id: "2", createdAtMs: 200, liked: false }]), [{ id: "2", createdAtMs: 200, liked: false }, { id: "1", createdAtMs: 100, liked: true }]) },
        { name: "Does not mutate input arrays", run: ({ mergeFeedPages }, { assertEq }) => {
          const ex = [{ id: "1", createdAtMs: 100 }];
          mergeFeedPages(ex, [{ id: "2", createdAtMs: 200 }]);
          assertEq(ex.length, 1);
        }},
      ],
    },
    grill: [
      { title: "Grill 1 · Compose Keys", q: `"Why must LazyColumn use key = { it.id } when prepending new posts on pull-to-refresh?"` },
      { title: "Grill 2 · Cancellation", q: `"What happens if you catch Exception around repo.fetchPage() inside viewModelScope.launch?"` },
    ],
    quizzes: [
      {
        id: "m01-q1",
        tag: "Android StateFlow",
        prompt: "Why did `_items.value.addAll(fresh)` fail to trigger Jetpack Compose recomposition?",
        correctIndex: 2,
        summary: "StateFlow conflates emissions using structural equality on the same reference.",
        options: [
          { text: "MutableStateFlow drops every list larger than ten items", why: "StateFlow has no item-count limit; reference equality prevents emission." },
          { text: "Compose forbids displaying lists fetched from remote servers", why: "Compose renders any immutable state snapshot regardless of origin." },
          { text: "Mutating same list reference leaves equality check unchanged", why: "Emit a brand-new immutable copy via `_state.update { it.copy(...) }` so StateFlow dispatches." },
          { text: "LazyColumn updates only after restarting the whole activity", why: "Compose recomposes immediately once a new distinct state object is emitted." },
        ],
      },
    ],
    rubric: STD_RUBRIC,
  },

  // ===================== M02 =====================
  {
    id: "mock-02",
    code: "M02",
    slug: "m02-android-senior-sync-engine",
    track: "Android · Kotlin",
    levelLabel: "Senior L5/E5",
    companyStyle: "Google / Meta / DoorDash Senior Android",
    title: "Background Sync Engine & Conflict Resolution",
    lead: "Audit an AI-generated WorkManager + Coroutines sync engine with swallowed cancellation, duplicate upload races, and missing exponential backoff.",
    localPath: "practice-repo/mocks/m02_android_sync/",
    localCmd: "Open SyncEngine.kt & review concurrent queue contract",
    rules: "Senior bar: narrate lifecycle, battery, network flakiness, and idempotency trade-offs BEFORE prompting or writing code.",
    phase1Html: `<p>Audit this AI-generated sync worker. Identify <strong>all 4 defects</strong>: concurrency race, swallowed cancellation, non-idempotent retry, and unbounded retry storm.</p>`,
    phase1Tabs: {
      kotlin: `class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
  override suspend fun doWork(): Result {
    return try {
      val pending = dao.getPending() // BUG: two workers can pick same rows!
      pending.forEach { op -> api.upload(op) } // BUG: no idempotency key; partial fail re-uploads!
      dao.deleteAll(pending)
      Result.success()
    } catch (e: Exception) { // BUG: swallows CancellationException!
      Result.retry() // BUG: retries permanent 4xx errors forever!
    }
  }
}`,
    },
    phase2Html: `<p>Design an <strong>at-least-once offline mutation queue</strong> with idempotency keys (<code>clientOpId</code>), per-item status transitions (<code>PENDING → IN_FLIGHT → SYNCED | FAILED_PERMANENT</code>), and classification separating retryable (5xx/IO) from permanent (4xx validation) failures.</p>`,
    phase3Html: `<p><strong>Scale &amp; Curveball:</strong> User edits the same note offline on Phone A and Tablet B. Server rejects Phone A's stale <code>baseVersion = 4</code> with <code>409 Conflict</code> (server is at version 5). Walk through Last-Write-Wins vs. Merge UI vs. Operational Transform / CRDT and pick the right product trade-off.</p>`,
    lab: {
      id: "m02-lab-sync-batch",
      title: "Browser Checkpoint: Classify Sync Queue Outcomes Safely",
      badge: "M02 Senior Audit",
      badgeClass: "badge-plum",
      filename: "syncQueue.js",
      promptHtml: `<p>Implement <code>processSyncBatch(ops, sendFn)</code> where each op is <code>{ opId, payload }</code> and <code>sendFn(op)</code> returns <code>{ status: 200|400|409|500|503 }</code>. Return <code>{ synced: string[], retry: string[], permanentFail: string[], conflict: string[] }</code> without aborting remaining ops when one fails!</p>`,
      starterCode: `function processSyncBatch(ops, sendFn) {
  return { synced: [], retry: [], permanentFail: [], conflict: [] };
}`,
      exportNames: ["processSyncBatch"],
      hints: [`2xx → <code>synced</code>, 409 → <code>conflict</code>, 4xx (other than 409/429) → <code>permanentFail</code>, 429 or 5xx → <code>retry</code>.`],
      solutionNote: `Separating 409 conflicts, 429/5xx retries, and 4xx permanent failures eliminates infinite WorkManager retry storms.`,
      solutionCode: `function processSyncBatch(ops, sendFn) {
  const res = { synced: [], retry: [], permanentFail: [], conflict: [] };
  for (const op of ops) {
    const { status } = sendFn(op);
    if (status >= 200 && status < 300) res.synced.push(op.opId);
    else if (status === 409) res.conflict.push(op.opId);
    else if (status === 429 || status >= 500) res.retry.push(op.opId);
    else res.permanentFail.push(op.opId);
  }
  return res;
}`,
      tests: [
        { name: "Classifies 2xx, 409, 429, 5xx, and 4xx independently", run: ({ processSyncBatch }, { assertEq }) => {
          const map = { a: 200, b: 409, c: 429, d: 503, e: 400 };
          assertEq(processSyncBatch([{ opId: "a" }, { opId: "b" }, { opId: "c" }, { opId: "d" }, { opId: "e" }], (op) => ({ status: map[op.opId] })), { synced: ["a"], retry: ["c", "d"], permanentFail: ["e"], conflict: ["b"] });
        }},
      ],
    },
    grill: [
      { title: "Grill 1 · Doze & Battery", q: `"How do WorkManager constraints (CONNECTED, BACKOFF_EXPONENTIAL) protect user battery?"` },
      { title: "Grill 2 · Partial Batch", q: `"If 3 of 5 uploads succeed before app kill, why does clientOpId prevent duplicate server records?"` },
    ],
    quizzes: [
      {
        id: "m02-q1",
        tag: "Coroutines",
        prompt: "What breaks when a Kotlin `CoroutineWorker` writes `catch (e: Exception) { return Result.retry() }`?",
        correctIndex: 0,
        summary: "Swallowing CancellationException breaks cooperative cancellation.",
        options: [
          { text: "Swallowed cancellation exception prevents prompt worker shutdown cleanly", why: "Always rethrow `CancellationException` before handling retryable I/O errors." },
          { text: "Kotlin refuses compiling try catch blocks inside coroutines", why: "It compiles silently, hiding both cancellation leaks and infinite 4xx retries." },
          { text: "WorkManager instantly uninstalls the entire mobile application package", why: "Nothing that dramatic—it leaks work, wastes battery, and retries permanent failures." },
          { text: "Room databases automatically drop every synced table row", why: "Database state is unaffected by the catch block itself." },
        ],
      },
    ],
    rubric: STD_RUBRIC,
  },

  // ===================== M03 =====================
  {
    id: "mock-03",
    code: "M03",
    slug: "m03-springboot-mid-booking-api",
    track: "Spring Boot · Java (+ Kotlin snippet)",
    levelLabel: "Mid L4/E4",
    companyStyle: "LinkedIn / Atlassian / Coinbase Mid Backend",
    title: "Booking & Discount Rules API",
    lead: "Fix a Spring Boot overlap + BigDecimal bug, add a validated DTO coupon endpoint, and explain @Transactional boundaries clearly.",
    localPath: "practice-repo/mocks/m03_springboot_booking/",
    localCmd: "cd practice-repo/mocks/m03_springboot_booking && javac *.java && java BookingMockTest",
    rules: "Run the local Java test class right after auditing Phase 1! Use the Kotlin tab to compare concise data class equivalents.",
    phase1Html: `<p>Inspect <code>BookingService.java</code> in <code>practice-repo/mocks/m03_springboot_booking/</code>. Find and fix the <strong>overlap boundary bug</strong>, <strong>BigDecimal scale bug</strong>, and <strong>in-place list mutation bug</strong>.</p>`,
    phase1Tabs: {
      java: `// Buggy AI draft inside BookingService.java
public List<Booking> findConflicts(List<Booking> existing, Booking candidate) {
  existing.sort(Comparator.comparingLong(Booking::startEpoch)); // mutates caller!
  return existing.stream()
      .filter(b -> candidate.startEpoch() <= b.endEpoch() && candidate.endEpoch() >= b.startEpoch())
      .toList();
}`,
      kotlin: `// Kotlin side snippet: immutable sortedBy + strict half-open bounds
fun findConflicts(existing: List<Booking>, c: Booking): List<Booking> =
  existing.filter { c.startEpoch < it.endEpoch && c.endEpoch > it.startEpoch }
    .sortedWith(compareBy({ it.startEpoch }, { it.endEpoch }))`,
    },
    phase2Html: `<p>Extend <code>BookingService</code> with integer-cent coupon pricing (<code>applyCoupon(subtotalCents, pctOff, maxOffCents)</code>) returning a Java <code>record BookingQuote</code> (never leaking JPA entities!). Write slice/unit tests for <code>0%</code>, <code>100%</code>, floor rounding, and invalid negative inputs.</p>`,
    phase3Html: `<p><strong>Curveball:</strong> Two users click "Book Room A 10:00–11:00" at the exact same millisecond on 2 Spring Boot pods. Explain why an in-memory Java <code>synchronized</code> block is NOT enough and name the database-level fix (Postgres exclusion constraint <code>EXCLUDE USING gist</code> or pessimistic lock on the room row).</p>`,
    lab: {
      id: "m03-lab-quote",
      title: "Browser Checkpoint: Conflict Check + Integer Coupon Quote",
      badge: "M03 Core Logic",
      badgeClass: "badge-teal",
      filename: "bookingQuote.js",
      promptHtml: `<p>Implement <code>quoteBooking(existing, candidate, baseCents, pctOff)</code>: throw <code>"conflict"</code> if any half-open overlap exists (touching is allowed!); otherwise return <code>{ booked: true, finalCents }</code> using integer floor discount math.</p>`,
      starterCode: `function quoteBooking(existing, candidate, baseCents, pctOff) {
  return { booked: true, finalCents: baseCents };
}`,
      exportNames: ["quoteBooking"],
      hints: [`Check <code>existing.some((s) =&gt; candidate.start &lt; s.end &amp;&amp; candidate.end &gt; s.start)</code>.`],
      solutionNote: `Combines Phase 1 half-open invariant + Phase 2 integer money math cleanly.`,
      solutionCode: `function quoteBooking(existing, candidate, baseCents, pctOff) {
  if (candidate.end <= candidate.start || baseCents < 0 || pctOff < 0 || pctOff > 100) {
    throw new Error("Invalid booking input");
  }
  const hasConflict = existing.some((s) => candidate.start < s.end && candidate.end > s.start);
  if (hasConflict) throw new Error("Conflict with existing booking");
  const discount = Math.floor((baseCents * pctOff) / 100);
  return { booked: true, finalCents: baseCents - discount };
}`,
      tests: [
        { name: "Allows touching slot and floors discount", run: ({ quoteBooking }, { assertEq }) => assertEq(quoteBooking([{ start: 9, end: 10 }], { start: 10, end: 11 }, 1999, 15), { booked: true, finalCents: 1700 }) },
        { name: "Throws conflict on true overlap", run: ({ quoteBooking }, { assertThrows }) => assertThrows(() => quoteBooking([{ start: 9, end: 11 }], { start: 10, end: 12 }, 1000, 0), "conflict") },
      ],
    },
    grill: [
      { title: "Grill 1 · Multi-Pod Booking", q: `"Why does synchronized on BookingService fail when Kubernetes runs 3 replicas?"` },
      { title: "Grill 2 · DTO Boundary", q: `"What breaks if you serialize a JPA @Entity directly from a @RestController?"` },
    ],
    rubric: STD_RUBRIC,
  },

  // ===================== M04 =====================
  {
    id: "mock-04",
    code: "M04",
    slug: "m04-springboot-senior-n1-race",
    track: "Spring Boot · Java (+ Kotlin snippet)",
    levelLabel: "Senior L5/E5",
    companyStyle: "Stripe / Coinbase / Netflix / Amazon Senior Backend",
    title: "N+1 Query Storm & Double-Charge Race Condition",
    lead: "Diagnose a broken @Transactional self-invocation, Hibernate N+1 query storm, and lost-update balance race under concurrent retries.",
    localPath: "practice-repo/mocks/m04_springboot_ledger/",
    localCmd: "cd practice-repo/mocks/m04_springboot_ledger && javac *.java && java LedgerMockTest",
    rules: "Senior bar: state isolation level, atomic SQL vs @Version optimistic lock trade-offs, and p99 latency impact clearly.",
    phase1Html: `<p>Production alerts fired during a flash sale: <strong>101 queries per order listing</strong> AND <strong>two customers overdrew their wallets</strong> when retrying payments. Audit the snippet below and fix all 3 root causes.</p>`,
    phase1Tabs: {
      java: `@Service
public class WalletService {
  public Receipt checkout(String reqKey, String acctId, long amt) {
    return this.debit(acctId, amt); // BUG 1: self-invocation bypasses @Transactional!
  }
  @Transactional
  public Receipt debit(String acctId, long amt) {
    Account a = repo.findById(acctId).orElseThrow(); // BUG 2: read-modify-write race!
    if (a.getBalance() < amt) throw new InsufficientFundsException();
    a.setBalance(a.getBalance() - amt); // BUG 3: no idempotency key!
    return new Receipt(a.getBalance());
  }
}`,
      kotlin: `// Kotlin side snippet: atomic conditional UPDATE + unique (tenant, idempotencyKey)
@Modifying
@Query("UPDATE Account a SET a.balance = a.balance - :amt WHERE a.id = :id AND a.balance >= :amt")
fun tryDebit(id: String, amt: Long): Int`,
    },
    phase2Html: `<p>Implement an <strong>idempotent atomic debit + outbox event</strong> pattern inside one database transaction: write the ledger debit row, conditional balance update, and <code>outbox_events</code> row atomically so a webhook worker can publish reliably even if Kafka/HTTP goes down right after commit.</p>`,
    phase3Html: `<p><strong>Curveball:</strong> Under 1,000 concurrent requests hitting a single hot merchant wallet, <code>@Version</code> optimistic locking causes a 40% retry storm. How do you redesign hot-account contention? <em>(Hint: sharded sub-accounts, serialized single-partition queue, or conditional SQL UPDATE without entity read-modify-write.)</em></p>`,
    lab: {
      id: "m04-lab-ledger-conservation",
      title: "Browser Checkpoint: Atomic Double-Entry Transfer + Conservation Law",
      badge: "M04 Senior Fintech",
      badgeClass: "badge-plum",
      filename: "transfer.js",
      promptHtml: `<p>Implement <code>transferAtomic(balancesMap, { key, from, to, amountCents }, seenKeys)</code>: reject <code>from === to</code> or <code>amountCents &lt;= 0</code> (<code>"invalid"</code>); return cached result with <code>replayed: true</code> on duplicate <code>key</code>; fail with <code>{ ok: false }</code> if insufficient funds; otherwise move exact cents atomically so <code>∑balances</code> never changes!</p>`,
      starterCode: `function transferAtomic(balances, tx, seen) {
  return { ok: false, replayed: false };
}`,
      exportNames: ["transferAtomic"],
      hints: [`Check <code>seen.has(tx.key)</code> first. On insufficient balance do NOT modify either account, and memoize the result.`],
      solutionNote: `Matches the exact core invariant inside the <code>LedgerFlow</code> capstone.`,
      solutionCode: `function transferAtomic(balances, tx, seen) {
  const { key, from, to, amountCents } = tx;
  if (!key || !from || !to || from === to || !Number.isSafeInteger(amountCents) || amountCents <= 0) {
    throw new Error("Invalid transfer request");
  }
  if (seen.has(key)) {
    const prev = seen.get(key);
    if (prev.from !== from || prev.to !== to || prev.amountCents !== amountCents) {
      throw new Error("Conflict: key reused with different transfer payload");
    }
    return { ...prev.res, replayed: true };
  }
  const fromBal = balances.get(from) || 0;
  let res;
  if (fromBal < amountCents) {
    res = { ok: false, reason: "insufficient", replayed: false };
  } else {
    balances.set(from, fromBal - amountCents);
    balances.set(to, (balances.get(to) || 0) + amountCents);
    res = { ok: true, amountCents, replayed: false };
  }
  seen.set(key, { from, to, amountCents, res });
  return { ...res };
}`,
      tests: [
        { name: "Conserves total money across transfers and duplicate retries", run: ({ transferAtomic }, { assertEq }) => {
          const b = new Map([["a", 1000], ["b", 500]]);
          const s = new Map();
          const r1 = transferAtomic(b, { key: "k1", from: "a", to: "b", amountCents: 400 }, s);
          const r2 = transferAtomic(b, { key: "k1", from: "a", to: "b", amountCents: 400 }, s);
          assertEq(r1.ok, true); assertEq(r2.replayed, true);
          assertEq(b.get("a"), 600); assertEq(b.get("b"), 900);
          assertEq(b.get("a") + b.get("b"), 1500);
        }},
        { name: "Rejects key reuse with mutated amount", run: ({ transferAtomic }, { assertThrows }) => {
          const b = new Map([["a", 1000], ["b", 0]]);
          const s = new Map();
          transferAtomic(b, { key: "k1", from: "a", to: "b", amountCents: 100 }, s);
          assertThrows(() => transferAtomic(b, { key: "k1", from: "a", to: "b", amountCents: 200 }, s), "conflict");
        }},
      ],
    },
    grill: [
      { title: "Grill 1 · Outbox Pattern", q: `"Why is writing to Postgres and calling Kafka directly inside @Transactional unsafe?"` },
      { title: "Grill 2 · Isolation", q: `"Does READ COMMITTED prevent double-spend with a plain SELECT then UPDATE?"` },
    ],
    rubric: STD_RUBRIC,
  },

  // ===================== M05 =====================
  {
    id: "mock-05",
    code: "M05",
    slug: "m05-python-mid-log-limiter",
    track: "Python · Core / API",
    levelLabel: "Mid L4/E4",
    companyStyle: "Stripe / Datadog / Shopify Python Practical",
    title: "Log Parser, Deduplication & Sliding-Window Rate Limiter",
    lead: "Debug mutable default args and off-by-one window checks, parse malformed log lines safely, and optimize per-tenant counting to O(n).",
    localPath: "practice-repo/mocks/m05_python_logs/",
    localCmd: "python3 -m unittest discover -s practice-repo/mocks/m05_python_logs",
    rules: "Run the real Python unit test suite in your terminal after auditing the planted bugs!",
    phase1Html: `<p>Your Python log utility crashes on malformed lines, leaks error lists across requests via a mutable default arg, and lets 1 extra request past the rate limiter. Open <code>practice-repo/mocks/m05_python_logs/log_limiter.py</code> and run <code>python3 -m unittest</code>.</p>`,
    phase1Tabs: {
      python: `def collect_errors(lines, out=[]): # BUG: mutable default leaks across calls!
    for line in lines:
        ts, level, tenant = line.split(",") # BUG: crashes on malformed line!
        if level == "ERROR":
            out.append((int(ts), tenant))
    return out`,
    },
    phase2Html: `<p>Implement <code>TenantRateLimiter(limit, window_ms)</code> using <code>collections.deque</code> per tenant with strict boundary eviction (<code>now_ms - ts &gt;= window_ms</code>). Support an injected clock parameter so tests never call <code>time.sleep()</code>.</p>`,
    phase3Html: `<p><strong>Curveball:</strong> Tenants spike to 500,000 unique IDs sending 1 request each, then never returning. Your <code>dict[tenant, deque]</code> runs out of RAM. Discuss idle-key TTL eviction, approximate sliding-window counters, and Redis TTL keys.</p>`,
    lab: {
      id: "m05-lab-log-stats",
      title: "Browser Checkpoint: Safe Log Parsing + Per-Tenant Error Count",
      badge: "M05 Python Logic",
      badgeClass: "badge-teal",
      filename: "logParser.js",
      promptHtml: `<p>Implement <code>summarizeErrors(lines)</code> returning <code>{ parsed, skipped, counts }</code> (plain object mapping <code>tenant -&gt; errorCount</code>). Each valid line is <code>"ts,LEVEL,tenant"</code> where <code>ts</code> is numeric integer and <code>tenant</code> non-empty. Skip malformed lines gracefully (increment <code>skipped</code>) and count only <code>LEVEL === "ERROR"</code>.</p>`,
      starterCode: `function summarizeErrors(lines) {
  return { parsed: 0, skipped: 0, counts: {} };
}`,
      exportNames: ["summarizeErrors"],
      hints: [`Split on <code>","</code>, ensure <code>parts.length === 3</code>, trim fields, and validate integer timestamp via <code>/^\\d+$/.test(ts)</code>.`],
      solutionNote: `Defends cleanly against corrupt lines, whitespace, and prototype keys.`,
      solutionCode: `function summarizeErrors(lines) {
  const counts = Object.create(null);
  let parsed = 0;
  let skipped = 0;
  for (const raw of lines) {
    if (typeof raw !== "string") { skipped++; continue; }
    const parts = raw.split(",");
    if (parts.length !== 3) { skipped++; continue; }
    const ts = parts[0].trim();
    const level = parts[1].trim().toUpperCase();
    const tenant = parts[2].trim();
    if (!/^\\d+$/.test(ts) || !level || !tenant) { skipped++; continue; }
    parsed++;
    if (level === "ERROR") counts[tenant] = (counts[tenant] || 0) + 1;
  }
  return { parsed, skipped, counts };
}`,
      tests: [
        { name: "Parses valid lines, skips malformed ones, counts ERROR only", run: ({ summarizeErrors }, { assertEq }) => {
          const r = summarizeErrors(["100,ERROR,acme", "bad line", "105,INFO,acme", "110,error,acme", "abc,ERROR,beta"]);
          assertEq(r.parsed, 3);
          assertEq(r.skipped, 2);
          assertEq(r.counts["acme"], 2);
          assertEq(r.counts["beta"], undefined);
        }},
      ],
    },
    grill: [
      { title: "Grill 1 · Deque Complexity", q: `"Why is collections.deque O(1) for evicting old timestamps whereas list.pop(0) is O(n)?"` },
      { title: "Grill 2 · Memory Bound", q: `"How would you bound memory if 500k inactive tenant IDs hit the limiter once?"` },
    ],
    rubric: STD_RUBRIC,
  },

  // ===================== M06 =====================
  {
    id: "mock-06",
    code: "M06",
    slug: "m06-senior-cross-stack-grill",
    track: "Cross-Stack · Senior Hybrid",
    levelLabel: "Senior L5/E5",
    companyStyle: "Meta / Google / Canva Full-Loop Simulator",
    title: "Cross-Stack Webhook & Mobile Retry Audit (3 Planted Bugs)",
    lead: "The capstone mock: unfamiliar API + Android contract with 3 planted semantic & security bugs, a live requirement curveball, and Staff-level follow-up grilling.",
    localPath: "practice-repo/ledgerflow/",
    localCmd: "python3 -m unittest discover -s practice-repo/ledgerflow/evals",
    rules: "Treat this like your final onsite round! Spend 4 full minutes reading every contract before writing code, narrate out loud, and score yourself honestly afterward.",
    phase1Html: `<p>Your team ships a mobile checkout flow backed by Spring Boot webhooks. Users report: (1) <strong>spoofed webhooks</strong> accepted, (2) <strong>duplicate notifications</strong> pushed to Android on timeout retry, and (3) <strong>tenant A sees tenant B's receipt</strong> when guessing <code>receiptId</code>.</p>`,
    phase2Html: `<p>Propose and implement the minimal contract across all 3 layers: (a) <strong>Spring Boot</strong> HMAC-SHA256 constant-time signature + timestamp freshness check + tenant-scoped query, (b) <strong>Outbox/Dedup table</strong> keyed by <code>eventId</code>, and (c) <strong>Android</strong> idempotent push handler deduplicating notifications by <code>eventId</code>.</p>`,
    phase3Html: `<p><strong>Curveball:</strong> Webhook delivery succeeds on our server, but the downstream merchant endpoint hangs for 30 seconds and exhausts Tomcat worker threads. Redesign the relay with bounded timeouts, exponential backoff + jitter, circuit breaking, and a dead-letter queue (DLQ) with manual replay.</p>`,
    lab: {
      id: "m06-lab-webhook-verify",
      title: "Browser Checkpoint: Webhook Replay & Freshness Guard",
      badge: "M06 Cross-Stack",
      badgeClass: "badge-rust",
      filename: "webhookGuard.js",
      promptHtml: `<p>Implement <code>validateWebhook({ eventId, tsSec, sig }, { nowSec, maxSkewSec, expectedSig, seenEvents })</code> returning <code>{ accepted, reason }</code>:</p>
        <ul>
          <li>Check timestamp freshness: <code>Math.abs(nowSec - tsSec) &gt; maxSkewSec</code> → <code>{ accepted: false, reason: "stale_timestamp" }</code>.</li>
          <li>Check signature using constant-time byte XOR comparison → mismatch returns <code>{ accepted: false, reason: "bad_signature" }</code>.</li>
          <li>Check duplicate <code>eventId</code> in <code>seenEvents</code> Set → duplicate returns <code>{ accepted: false, reason: "duplicate_event" }</code>.</li>
          <li>Otherwise add <code>eventId</code> to <code>seenEvents</code> and return <code>{ accepted: true, reason: "ok" }</code>.</li>
        </ul>`,
      starterCode: `function validateWebhook(evt, ctx) {
  return { accepted: false, reason: "unimplemented" };
}`,
      exportNames: ["validateWebhook"],
      hints: [`Always verify freshness + constant-time signature <strong>before</strong> mutating <code>seenEvents</code>—otherwise spoofed events can poison the dedup cache!`],
      solutionNote: `Order of checks is a classic Senior security insight: never mutate dedup state for an unauthenticated request!`,
      solutionCode: `function constantTimeEq(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

function validateWebhook(evt, ctx) {
  const { eventId, tsSec, sig } = evt;
  const { nowSec, maxSkewSec, expectedSig, seenEvents } = ctx;
  if (!Number.isFinite(tsSec) || Math.abs(nowSec - tsSec) > maxSkewSec) {
    return { accepted: false, reason: "stale_timestamp" };
  }
  if (!constantTimeEq(sig, expectedSig)) {
    return { accepted: false, reason: "bad_signature" };
  }
  if (!eventId || seenEvents.has(eventId)) {
    return { accepted: false, reason: "duplicate_event" };
  }
  seenEvents.add(eventId);
  return { accepted: true, reason: "ok" };
}`,
      tests: [
        { name: "Accepts fresh signed unique webhook once and blocks replay", run: ({ validateWebhook }, { assertEq }) => {
          const seen = new Set();
          const ctx = { nowSec: 1000, maxSkewSec: 300, expectedSig: "deadbeef", seenEvents: seen };
          assertEq(validateWebhook({ eventId: "e1", tsSec: 950, sig: "deadbeef" }, ctx), { accepted: true, reason: "ok" });
          assertEq(validateWebhook({ eventId: "e1", tsSec: 950, sig: "deadbeef" }, ctx), { accepted: false, reason: "duplicate_event" });
        }},
        { name: "Spoofed signature does NOT poison seenEvents cache", run: ({ validateWebhook }, { assertEq }) => {
          const seen = new Set();
          const ctx = { nowSec: 1000, maxSkewSec: 300, expectedSig: "real", seenEvents: seen };
          assertEq(validateWebhook({ eventId: "e2", tsSec: 990, sig: "fake" }, ctx), { accepted: false, reason: "bad_signature" });
          assertEq(seen.has("e2"), false);
          assertEq(validateWebhook({ eventId: "e2", tsSec: 990, sig: "real" }, ctx), { accepted: true, reason: "ok" });
        }},
        { name: "Rejects stale timestamps outside skew window", run: ({ validateWebhook }, { assertEq }) => {
          assertEq(validateWebhook({ eventId: "e3", tsSec: 100, sig: "real" }, { nowSec: 1000, maxSkewSec: 300, expectedSig: "real", seenEvents: new Set() }), { accepted: false, reason: "stale_timestamp" });
        }},
      ],
    },
    grill: [
      { title: "Grill 1 · Cache Poisoning", q: `"Why must signature verification happen BEFORE checking or inserting eventId into seenEvents?"` },
      { title: "Grill 2 · Thread Starvation", q: `"Why do unbounded outbound webhook HTTP calls take down unrelated Spring Boot endpoints?"` },
    ],
    rubric: STD_RUBRIC,
  },
];
