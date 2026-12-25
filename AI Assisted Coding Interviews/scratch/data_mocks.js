/* 8 Dedicated Timed Mock Interviews (M01-M08):
   - M01-M06: 60-Min AI-Assisted Practical Mocks (Android Kotlin, Spring Boot Java/Kotlin, Python, Cross-Stack)
   - M07: 45-Min AI-Free Hybrid Coding Speed Round (2 Cold Mediums, Zero AI)
   - M08: 45-Min Mobile & Cross-Stack System Design Simulator (RADIO) */

const STD_RUBRIC = [
  { title: "1. Triage & Scoping", criteria: "Read files/tests before prompting; clarified invariants & non-goals." },
  { title: "2. AI Orchestration", criteria: "Used Ask/Plan before Edit; concise C-I-C-N prompts; no one-shot dumping." },
  { title: "3. Bug Audit Rigor", criteria: "Spotted semantic, concurrency, lifecycle, or security bugs before relying on tests." },
  { title: "4. Verification & Tests", criteria: "Verified edge cases, empty/null/tie states, and avoided tautological tests." },
  { title: "5. Live Defense & Scale", criteria: "Defended complexity, trade-offs, and handled Phase 3 curveball smoothly." },
];

const AI_FREE_RUBRIC = [
  { title: "1. Clarification & Edge Cases", criteria: "Confirmed empty inputs, quarantine bounds, duplicates, and return conventions in under 2 minutes." },
  { title: "2. Optimal Data Structure Choice", criteria: "Chose monotonic deques O(n) and queue-based BFS O(V+E) upfront before writing loops." },
  { title: "3. Bug-Free Cold Coding Speed", criteria: "Wrote clean, idiomatic code cold within 20 minutes per problem with zero AI autocomplete." },
  { title: "4. Manual Dry-Run Before Executing", criteria: "Traced indices, deque heads, and visited-on-enqueue states by hand before clicking Run." },
  { title: "5. Exact Big-O Defense", criteria: "Proved amortized O(n) deque operations and O(V+E) time / O(V) space crisply under follow-up." },
];

const SYSDESIGN_RUBRIC = [
  { title: "1. Requirements & Mobile Constraints", criteria: "Scoped offline UX, flaky cellular budgets, battery limits, and collaboration scale within 8 minutes." },
  { title: "2. Room SSOT & State Boundaries", criteria: "Modeled Room Flow as Single Source of Truth, file URIs on disk (never SQLite BLOBs), and outbox tables." },
  { title: "3. Sync/Transport & Conflict Rigor", criteria: "Separated metadata push from chunked resumable media, opaque cursor delta pull, and 409 conflict rules." },
  { title: "4. Memory/Battery/Old-APK Resilience", criteria: "Solved 2GB-RAM bitmap OOMs, subway signal-flapping battery drain, and 6-month-old APK forward compatibility." },
  { title: "5. Trade-Off Ownership & Pacing", criteria: "Drove R-A-D-I-O proactively across all 45 minutes and defended trade-offs like an L5 owner." },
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
)

// Guard against duplicate scroll triggers & rethrow CancellationException!
fun loadNextPage() {
  if (_uiState.value.isLoading || _uiState.value.nextCursor == null) return
  viewModelScope.launch {
    _uiState.update { it.copy(isLoading = true, error = null) }
    runCatching { repo.fetchPage(_uiState.value.nextCursor) }
      .onFailure { e -> if (e is CancellationException) throw e }
  }
}`,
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
      {
        id: "m01-q2",
        tag: "Optimistic Offline Merge",
        prompt: "How should pull-to-refresh protect an offline pending like on post #42 from stale server pages?",
        correctIndex: 1,
        summary: "Overlay unacknowledged local outbox mutations onto incoming server rows before updating Room.",
        options: [
          { text: "Block every network refresh while pending mutations exist", why: "Blocking feed refreshes degrades offline-first UX unnecessarily." },
          { text: "Overlay pending outbox mutations onto incoming server posts", why: "Keeping local pending mutations in an outbox preserves user intent until acknowledged." },
          { text: "Overwrite local database tables directly with network lists", why: "Blindly overwriting Room rows erases unacknowledged offline likes." },
          { text: "Retry failed likes inside GlobalScope without local storage", why: "In-memory GlobalScope coroutines vanish on process death and leak lifecycles." },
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
    phase2Tabs: {
      kotlin: `@Entity(tableName = "mutation_outbox")
data class OutboxOp(
  @PrimaryKey val clientOpId: String, // stable UUID sent as Idempotency-Key
  val entityId: String,
  val baseVersion: Long,
  val payloadJson: String,
  val status: SyncStatus = SyncStatus.PENDING,
  val attemptCount: Int = 0
)

// Schedule via UniqueWork so two workers never race on the same queue:
workManager.enqueueUniqueWork("outbox-sync", ExistingWorkPolicy.KEEP, request)`,
    },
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
        summary: "Swallowing CancellationException breaks cooperative cancellation and retries permanent 4xx errors forever.",
        options: [
          { text: "Catching CancellationException breaks worker stop and loops forever", why: "Always rethrow `CancellationException` first and classify 4xx vs 5xx before retrying." },
          { text: "Kotlin compilers reject generic exception blocks inside coroutines", why: "It compiles without warning, silently hiding cancellation leaks in production." },
          { text: "WorkManager erases local package data after failed retries", why: "WorkManager never wipes app data; instead it wastes battery re-running poison jobs." },
          { text: "Room databases delete synced records during worker retries", why: "Room preserves rows unless explicitly deleted, though missing idempotency duplicates remote writes." },
        ],
      },
      {
        id: "m02-q2",
        tag: "Idempotent Outbox",
        prompt: "Why must each queued offline mutation carry a stable UUID `clientOpId` across WorkManager retries?",
        correctIndex: 2,
        summary: "A client-generated idempotency key lets the server deduplicate retries when responses drop mid-flight.",
        options: [
          { text: "WorkManager requires random UUID strings before scheduling tasks", why: "WorkManager assigns its own WorkRequest IDs unrelated to HTTP payload idempotency." },
          { text: "Room primary keys cannot increment integers while offline", why: "SQLite auto-increment works offline, though client UUIDs avoid server key collisions." },
          { text: "Servers deduplicate retried writes after lost network responses", why: "If the server committed the write before the socket dropped, replaying the same `clientOpId` returns the cached success." },
          { text: "Android blocks background HTTP requests lacking custom headers", why: "OkHttp imposes no such rule; idempotency headers are an application-level safety contract." },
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
    phase2Tabs: {
      kotlin: `data class BookingQuote(val subtotalCents: Long, val discountCents: Long, val finalCents: Long)

fun applyCoupon(subtotalCents: Long, pctOff: Int, maxOffCents: Long): BookingQuote {
  require(subtotalCents >= 0 && pctOff in 0..100 && maxOffCents >= 0)
  val rawDiscount = (subtotalCents * pctOff) / 100L
  val discount = minOf(rawDiscount, maxOffCents, subtotalCents)
  return BookingQuote(subtotalCents, discount, subtotalCents - discount)
}`,
      java: `public record BookingQuote(long subtotalCents, long discountCents, long finalCents) {}

public BookingQuote applyCoupon(long subtotalCents, int pctOff, long maxOffCents) {
  if (subtotalCents < 0 || pctOff < 0 || pctOff > 100 || maxOffCents < 0) {
    throw new IllegalArgumentException("Invalid pricing arguments");
  }
  long discount = Math.min((subtotalCents * pctOff) / 100L, Math.min(maxOffCents, subtotalCents));
  return new BookingQuote(subtotalCents, discount, subtotalCents - discount);
}`,
    },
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
    quizzes: [
      {
        id: "m03-q1",
        tag: "Half-Open Intervals",
        prompt: "Why does a half-open booking check use `startA < endB && endA > startB` instead of `<=` and `>=`?",
        correctIndex: 0,
        summary: "Half-open intervals [start, end) allow back-to-back bookings like 09:00-10:00 and 10:00-11:00 without false conflicts.",
        options: [
          { text: "Back-to-back slots sharing a boundary timestamp never conflict", why: "When booking A ends at 10:00 and booking B starts at 10:00, strict `<` and `>` properly allow both." },
          { text: "Strict operators execute twice faster inside JVM bytecode", why: "Comparison opcodes have identical CPU cost; the bug is semantic, not performance." },
          { text: "Inclusive bounds trigger integer overflow errors during sorting", why: "Epoch timestamps do not overflow from `<=`; inclusive bounds falsely reject adjacent bookings." },
          { text: "Java streams reject inclusive operators inside lambda predicates", why: "Java lambdas accept any boolean expression." },
        ],
      },
      {
        id: "m03-q2",
        tag: "Distributed Concurrency",
        prompt: "Why cannot a Java `synchronized` block prevent double-booking across three Spring Boot replicas?",
        correctIndex: 3,
        summary: "JVM monitors only coordinate threads inside a single process; database locks or exclusion constraints coordinate replicas.",
        options: [
          { text: "Virtual threads bypass every monitor lock inside Tomcat", why: "JVM monitors still enforce mutual exclusion within a single JVM even with virtual threads." },
          { text: "Spring proxies strip synchronized keywords during bean startup", why: "CGLIB proxies do not erase method modifiers on the target instance." },
          { text: "Kubernetes restarts pods whenever threads acquire object locks", why: "Pod scheduling has no awareness of internal JVM object monitors." },
          { text: "JVM monitors coordinate threads inside one process only", why: "Requests hitting Pod A and Pod B run in separate JVMs; enforce uniqueness in Postgres via `SELECT FOR UPDATE` or `EXCLUDE USING gist`." },
        ],
      },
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
    phase2Tabs: {
      kotlin: `@Transactional
fun debitIdempotent(tenantId: String, reqKey: String, acctId: String, amt: Long): Receipt {
  ledgerRepo.findByTenantAndKey(tenantId, reqKey)?.let { return it.toReceipt(replayed = true) }
  val updated = accountRepo.tryDebit(acctId, amt)
  if (updated == 0) throw InsufficientFundsException()
  val entry = ledgerRepo.save(LedgerEntry(tenantId = tenantId, reqKey = reqKey, acctId = acctId, amt = amt))
  outboxRepo.save(OutboxEvent(aggregateId = acctId, type = "WALLET_DEBITED", payload = entry.toJson()))
  return entry.toReceipt(replayed = false)
}`,
    },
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
    quizzes: [
      {
        id: "m04-q1",
        tag: "Spring AOP Proxies",
        prompt: "Why did calling `this.debit(acctId, amt)` inside `WalletService.checkout()` bypass `@Transactional`?",
        correctIndex: 1,
        summary: "Direct self-invocation bypasses the Spring AOP proxy that opens and commits the database transaction.",
        options: [
          { text: "Private fields disable database connection pooling at runtime", why: "HikariCP pooling is unaffected by field visibility inside `@Service` beans." },
          { text: "Direct this calls bypass Spring transaction proxy interception", why: "Spring wraps beans in a proxy; calling `this.debit()` invokes the raw target method without TransactionInterceptor." },
          { text: "Hibernate commits changes only when methods return void", why: "Transactional methods commit regardless of non-void return types like `Receipt`." },
          { text: "Postgres drops transactions opened inside regular service methods", why: "Postgres has no awareness of Java class layers; no transaction was opened at all." },
        ],
      },
      {
        id: "m04-q2",
        tag: "Transactional Outbox",
        prompt: "Why is publishing directly to Kafka inside a database `@Transactional` method dangerous?",
        correctIndex: 2,
        summary: "Network calls inside DB transactions hold connections open and create dual-write inconsistency on rollback or crash.",
        options: [
          { text: "Kafka brokers reject messages sent from transactional threads", why: "Kafka producers have no knowledge of local JDBC thread-bound transactions." },
          { text: "Spring rolls back commits whenever network sockets open", why: "Spring allows socket I/O inside `@Transactional`, which is precisely why slow I/O starves HikariCP pools." },
          { text: "Rollbacks or crashes cause dual-write drift and lockouts", why: "If Kafka succeeds and DB commit fails (or vice versa), ledger state and downstream events diverge permanently." },
          { text: "JDBC drivers block serialization of JSON event payloads", why: "JSON serialization happens in memory and is unrelated to JDBC driver calls." },
        ],
      },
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
    phase2Tabs: {
      python: `from collections import defaultdict, deque

class TenantRateLimiter:
    def __init__(self, limit: int, window_ms: int, clock=None):
        self.limit = limit
        self.window_ms = window_ms
        self._clock = clock
        self._hits: dict[str, deque[int]] = defaultdict(deque)

    def allow(self, tenant: str, now_ms: int | None = None) -> bool:
        now = self._clock() if now_ms is None else now_ms
        q = self._hits[tenant]
        while q and now - q[0] >= self.window_ms:
            q.popleft()
        if len(q) >= self.limit:
            return False
        q.append(now)
        return True`,
      kotlin: `class TenantRateLimiter(private val limit: Int, private val windowMs: Long) {
  private val hits = HashMap<String, ArrayDeque<Long>>()
  fun allow(tenant: String, nowMs: Long): Boolean {
    val q = hits.getOrPut(tenant) { ArrayDeque() }
    while (q.isNotEmpty() && nowMs - q.first() >= windowMs) q.removeFirst()
    if (q.size >= limit) return false
    q.addLast(nowMs)
    return true
  }
}`,
    },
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
    quizzes: [
      {
        id: "m05-q1",
        tag: "Python Semantics",
        prompt: "Why does `def collect_errors(lines, out=[])` leak error entries across unrelated requests?",
        correctIndex: 0,
        summary: "Python evaluates default argument expressions once at function definition time, sharing the same list object.",
        options: [
          { text: "Default list evaluates once and persists across calls", why: "Use `out=None` and initialize `out = [] if out is None else out` inside the function body." },
          { text: "Python caches every return value inside global memory", why: "Python does not memoize functions automatically unless decorated with `lru_cache`." },
          { text: "Tuple unpacking mutates caller lists in place silently", why: "`line.split(',')` returns a fresh list without mutating `lines`." },
          { text: "Garbage collectors ignore lists holding parsed string tuples", why: "Reference counting frees any unreachable list regardless of tuple element types." },
        ],
      },
      {
        id: "m05-q2",
        tag: "Sliding Window Boundary",
        prompt: "If `window_ms` is 1000 and an event arrived at `t=0`, why evict when `now - ts >= window_ms`?",
        correctIndex: 3,
        summary: "At t=1000, the half-open window [0, 1000) has elapsed, so t=0 must expire before counting the new request.",
        options: [
          { text: "Strict checks create negative values inside deque buffers", why: "Monotonic timestamps keep `now - ts` non-negative; the bug with `>` is off-by-one retention at `now - ts == 1000`." },
          { text: "Python deques crash whenever zero deltas remain present", why: "`deque` stores arbitrary integers safely." },
          { text: "Inclusive checks double memory usage for active tenants", why: "Using `>=` actually evicts earlier at the exact window boundary." },
          { text: "Requests from timestamp zero expire at exact boundary", why: "A 1000ms window starting at `t=0` covers `[0, 999]`; at `t=1000`, `1000 - 0 >= 1000` properly evicts `t=0`." },
        ],
      },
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
    phase1Html: `<p>Your team ships a mobile checkout flow backed by Spring Boot webhooks and a Python relay worker. Users report: (1) <strong>spoofed webhooks</strong> accepted, (2) <strong>duplicate notifications</strong> pushed to Android on timeout retry, and (3) <strong>tenant A sees tenant B's receipt</strong> when guessing <code>receiptId</code>. Audit all 3 planted defects below:</p>`,
    phase1Tabs: {
      kotlin: `// BUG 2 (Android FCM Handler): posts duplicate system notifications when server retries push!
class ReceiptPushService : FirebaseMessagingService() {
  override fun onMessageReceived(msg: RemoteMessage) {
    val receiptId = msg.data["receiptId"] ?: return
    // Missing eventId dedup check & random notification ID spawns duplicates!
    notificationManager.notify(Random.nextInt(), buildReceiptNotification(receiptId))
  }
}`,
      java: `// BUG 1 & BUG 3 (Spring Boot Webhook + Receipt Controller):
@PostMapping("/webhooks/payment")
public ResponseEntity<Void> onWebhook(@RequestHeader("X-Sig") String sig, @RequestBody WebhookDto dto) {
  seenEvents.add(dto.eventId()); // BUG 1a: poisons dedup cache BEFORE verifying HMAC & freshness!
  if (!expectedHmac(dto).equals(sig)) return ResponseEntity.status(401).build(); // BUG 1b: non-constant-time!
  pushRelay.enqueue(dto);
  return ResponseEntity.ok().build();
}

@GetMapping("/receipts/{receiptId}")
public ReceiptDto getReceipt(@PathVariable String receiptId, @AuthenticationPrincipal Jwt jwt) {
  return receiptRepo.findById(receiptId).orElseThrow().toDto(); // BUG 3: IDOR! Ignores jwt tenantId!
}`,
      python: `# BUG (Python Relay Worker): unbounded outbound request blocks worker pool & lacks replay window!
def verify_and_forward(raw_body: bytes, header_sig: str, merchant_url: str, secret: bytes) -> bool:
    digest = hmac.new(secret, raw_body, hashlib.sha256).hexdigest()
    if digest == header_sig:  # BUG: timing-unsafe == and zero timestamp skew check!
        requests.post(merchant_url, data=raw_body)  # BUG: timeout=None hangs worker forever!
        return True
    return False`,
    },
    phase2Html: `<p>Propose and implement the minimal contract across all 3 layers: (a) <strong>Spring Boot</strong> HMAC-SHA256 constant-time signature + timestamp freshness check + tenant-scoped query, (b) <strong>Outbox/Dedup table</strong> keyed by <code>eventId</code> inserted <em>after</em> signature verification, and (c) <strong>Android</strong> idempotent push handler deduplicating notifications by <code>eventId</code>.</p>`,
    phase2Tabs: {
      kotlin: `// Hardened Android FCM Handler: Room/DataStore eventId dedup + deterministic notification tag
suspend fun handlePushIdempotent(eventId: String, receiptId: String) {
  if (!pushDedupDao.tryInsert(SeenPushEntity(eventId, System.currentTimeMillis()))) return
  notificationManager.notify(receiptId, RECEIPT_NOTIF_ID, buildReceiptNotification(receiptId))
}`,
      java: `// Hardened Spring Boot Webhook + Tenant-Scoped Receipt Query
if (Math.abs(clock.instant().getEpochSecond() - tsSec) > 300) return ResponseEntity.status(401).build();
if (!MessageDigest.isEqual(expectedSigBytes, providedSigBytes)) return ResponseEntity.status(401).build();
if (!dedupRepo.tryClaimEvent(dto.eventId())) return ResponseEntity.ok().build(); // idempotent 200

// Tenant-isolated receipt lookup (404 prevents cross-tenant existence oracle):
return receiptRepo.findByIdAndTenantId(receiptId, jwt.getClaimAsString("tenant_id"))
    .map(Receipt::toDto)
    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));`,
      python: `# Hardened Python Verifier + Bounded-Timeout Relay
def verify_and_forward_safe(raw_body: bytes, ts_sec: int, sig: str, url: str, secret: bytes) -> bool:
    if abs(int(time.time()) - ts_sec) > 300:
        return False
    signed_payload = f"{ts_sec}.".encode() + raw_body
    expected = hmac.new(secret, signed_payload, hashlib.sha256).hexdigest()
    if not hmac.compare_digest(expected, sig):
        return False
    requests.post(url, data=raw_body, timeout=(2.0, 5.0))
    return True`,
    },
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
    quizzes: [
      {
        id: "m06-q1",
        tag: "Webhook Security",
        prompt: "Why must HMAC signature verification run BEFORE checking or inserting `eventId` in the dedup store?",
        correctIndex: 1,
        summary: "Recording unauthenticated eventIds lets an attacker pre-poison the dedup set and drop legitimate webhooks.",
        options: [
          { text: "Hashing algorithms fail once database transactions begin running", why: "In-memory SHA-256 HMAC computation is completely independent of database transactions." },
          { text: "Unverified inserts let attackers pre-poison legitimate event IDs", why: "An attacker sending a fake signature with `evt_123` could mark `evt_123` seen and cause the real webhook to be dropped." },
          { text: "Database lookups expose secret signing keys over network", why: "Checking `eventId` does not transmit the HMAC secret, though unauthenticated DB hits also waste IOPS." },
          { text: "Spring filters reject database reads before reading headers", why: "Spring controllers can query repositories at any time; check order is a security invariant you must enforce." },
        ],
      },
      {
        id: "m06-q2",
        tag: "Tenant Isolation (IDOR)",
        prompt: "How do you fix an IDOR bug where Tenant A fetches Tenant B's receipt by guessing `receiptId`?",
        correctIndex: 2,
        summary: "Scope every repository query by both resource ID and the authenticated principal's tenantId.",
        options: [
          { text: "Encode sequential integer receipt IDs using Base64 strings", why: "Base64 is reversible encoding, not authorization—attackers decode and increment IDs trivially." },
          { text: "Hide receipt endpoint paths behind mobile client obfuscation", why: "R8/ProGuard obfuscation never protects server endpoints from direct curl or proxy requests." },
          { text: "Scope queries by authenticated tenant ID and receiptId", why: "Enforce `findByIdAndTenantId(receiptId, jwtTenantId)` on the server and return `404` when absent." },
          { text: "Cache every receipt globally without checking user tokens", why: "Global unauthenticated caching worsens cross-tenant data leakage." },
        ],
      },
    ],
    rubric: STD_RUBRIC,
  },

  // ===================== M07 =====================
  {
    id: "mock-07",
    code: "M07",
    slug: "m07-hybrid-ai-free-kotlin-dsa-speed",
    track: "AI-Free Hybrid · Kotlin / Java / Python",
    levelLabel: "Mid L4 + Senior L5",
    minutes: 45,
    arcLabel: "AI-Free 2-Problem Speed Round",
    companyStyle: "Meta / Google / Uber / Apple AI-Free Onsite Round",
    title: "AI-Free Speed Round: Two Mediums in 45 Minutes (Zero AI)",
    lead: "Even in 2027 hybrid loops, Meta, Google, Uber, and Apple pair AI-assisted practicals with at least one strict zero-AI coding round. Prove you can clarify invariants, pick optimal data structures, code two mediums cold in 40 minutes, and dry-run edge cases in the final 5 minutes.",
    localPath: "Browser-native timed simulation",
    localCmd: "Close ALL AI panels & autocomplete — solve both labs cold in 45 min",
    rules: "STRICT ZERO-AI RULES: Close Copilot, Cursor, Claude, and Gemini before starting the 45-minute clock. Spend < 2 minutes stating constraints and target Big-O on Problem 1, finish Lab 1 by Minute 20, unlock Phase 2 for Problem 2 (Min 20–40), and reserve Minutes 40–45 for a verbal dry-run + complexity defense!",
    phases: [
      { startMin: 0, endMin: 20, label: "Problem 1 · Sliding Window / Deque (Min 0–20 · NO AI)" },
      { startMin: 20, endMin: 40, label: "Problem 2 · Graph BFS / Dependency Blast (Min 20–40 · NO AI)" },
      { startMin: 40, endMin: 45, label: "Dry-Run Edge Cases & State Exact Time/Space Complexity (Min 40–45)" },
    ],
    phase1Title: "Problem 1 · Bounded Jitter Frame Window (Min 0–20 · Zero AI)",
    phase1Html: `<p><strong>Scenario:</strong> Android's frame-metrics collector records consecutive frame render durations <code>nums</code> (in milliseconds). A contiguous window of frames is considered <em>jitter-stable</em> if <code>max(window) - min(window) &lt;= limit</code>.</p>
      <p><strong>Task:</strong> Return the length of the longest contiguous jitter-stable subarray in <strong><code>O(n)</code> time</strong> and <code>O(n)</code> space. Return <code>0</code> if <code>nums</code> is empty or <code>limit &lt; 0</code>. State why rescanning <code>min</code>/<code>max</code> from scratch on shrink degrades to <code>O(n^2)</code>, then implement the two-monotonic-deque solution cold in Lab 1 below (and translate to your primary interview language using the starter signature).</p>`,
    phase1Tabs: {
      kotlin: `// Kotlin Cold-Coding Starter Signature (solve without IDE autocomplete!)
fun longestStableWindow(nums: IntArray, limit: Int): Int {
  // Hint target: two ArrayDeque<Int> storing monotonic indices (decreasing maxQ, increasing minQ)
  TODO("Implement in O(n) time and O(n) space")
}`,
      java: `// Java Cold-Coding Starter Signature
public int longestStableWindow(int[] nums, int limit) {
  // Maintain ArrayDeque<Integer> maxDeque and minDeque of indices
  throw new UnsupportedOperationException("Implement in O(n) time");
}`,
      python: `# Python Cold-Coding Starter Signature
from collections import deque

def longest_stable_window(nums: list[int], limit: int) -> int:
    # Maintain decreasing max_q and increasing min_q of indices
    raise NotImplementedError`,
    },
    phase2Title: "Problem 2 · Minimum Service Hops With Blocked Nodes (Min 20–40 · Zero AI)",
    phase2Html: `<p><strong>Scenario:</strong> During an incident, several microservices (or mobile navigation graph nodes) are placed into a <code>quarantined</code> list. Given an unweighted adjacency list <code>graph</code>, a <code>start</code> node, a <code>target</code> node, and <code>quarantined</code> node IDs, return the <strong>minimum number of hops</strong> from <code>start</code> to <code>target</code> that never touches a quarantined node.</p>
      <p><strong>Edge Invariants:</strong> Return <code>0</code> if <code>start == target</code> and <code>start</code> is healthy. Return <code>-1</code> if <code>start</code> or <code>target</code> is quarantined, or if no safe path exists. Watch out for cycles and mark nodes <code>visited</code> <strong>on enqueue</strong> so your frontier stays strictly <code>O(V + E)</code>!</p>`,
    phase2Tabs: {
      kotlin: `// Kotlin Cold-Coding Starter Signature
fun shortestSafePath(
  graph: Map<String, List<String>>,
  start: String,
  target: String,
  quarantined: Set<String>
): Int {
  // O(V + E) BFS using ArrayDeque<Pair<String, Int>> + visited HashSet marked on enqueue
  TODO("Implement cold in < 15 minutes")
}`,
      java: `// Java Cold-Coding Starter Signature
public int shortestSafePath(
    Map<String, List<String>> graph, String start, String target, Set<String> quarantined) {
  throw new UnsupportedOperationException("Implement O(V + E) BFS");
}`,
      python: `# Python Cold-Coding Starter Signature
from collections import deque

def shortest_safe_path(
    graph: dict[str, list[str]], start: str, target: str, quarantined: list[str]
) -> int:
    raise NotImplementedError`,
    },
    phase3Title: "Final 5 Minutes · Manual Trace & Follow-Up Curveball (Min 40–45)",
    phase3Html: `<p><strong>1. Mandatory Manual Trace (Min 40–42):</strong> Walk out loud through <code>nums = [8, 2, 4, 7], limit = 4</code> on Problem 1 and verify <code>start == target</code> + quarantined <code>start</code> + a 3-node cycle on Problem 2.</p>
      <p><strong>2. Senior Follow-Up Curveballs (Min 42–45):</strong></p>
      <ul>
        <li><em>Problem 1 Twist:</em> What if frames arrive as an unbounded live stream <code>(timestampMs, durationMs)</code> where windows cover the last <code>5,000ms</code> rather than fixed indices? <em>(Evict from front of both monotonic deques whenever <code>nowMs - entry.ts &gt; 5000</code>—still <code>O(1)</code> amortized per frame!)</em></li>
        <li><em>Problem 2 Twist:</em> What if in-process hops cost <code>0</code> and cross-service RPC hops cost <code>1</code>? <em>(Use <strong>0-1 BFS</strong> with a deque: push <code>0</code>-cost neighbors to the front and <code>1</code>-cost neighbors to the back, preserving <code>O(V + E)</code> without Dijkstra's <code>O((V + E) log V)</code> priority queue!)</em></li>
      </ul>`,
    labs: [
      {
        id: "m07-lab-1-jitter-window",
        title: "Problem 1 Checkpoint (Min 0–20): Bounded Jitter Frame Window — O(n)",
        badge: "M07 AI-Free #1",
        badgeClass: "badge-rust",
        filename: "jitterWindow.js",
        promptHtml: `<p>Implement <code>longestStableWindow(nums, limit)</code> returning the maximum length of a contiguous subarray of <code>nums</code> where <code>max(subarray) - min(subarray) &lt;= limit</code> in <code>O(n)</code> time (return <code>0</code> if <code>nums</code> is empty or <code>limit &lt; 0</code>).</p>`,
        starterCode: `function longestStableWindow(nums, limit) {
  // Solve COLD without AI! Maintain decreasing max indices & increasing min indices.
  return 0;
}`,
        exportNames: ["longestStableWindow"],
        hints: [
          `Keep two index queues <code>maxQ</code> (values decreasing) and <code>minQ</code> (values increasing) with head pointers <code>maxHead</code> / <code>minHead</code> so front eviction stays <code>O(1)</code>.`,
        ],
        solutionNote: `Each index is pushed once and popped/advanced at most once per deque -> strict O(n) time even on 2,000+ frames.`,
        solutionCode: `function longestStableWindow(nums, limit) {
  if (!Array.isArray(nums) || nums.length === 0 || limit < 0) return 0;
  const maxQ = [];
  const minQ = [];
  let maxHead = 0;
  let minHead = 0;
  let left = 0;
  let best = 0;

  for (let right = 0; right < nums.length; right++) {
    const val = nums[right];
    while (maxQ.length > maxHead && nums[maxQ[maxQ.length - 1]] < val) maxQ.pop();
    maxQ.push(right);
    while (minQ.length > minHead && nums[minQ[minQ.length - 1]] > val) minQ.pop();
    minQ.push(right);

    while (nums[maxQ[maxHead]] - nums[minQ[minHead]] > limit) {
      if (maxQ[maxHead] === left) maxHead++;
      if (minQ[minHead] === left) minHead++;
      left++;
    }
    const span = right - left + 1;
    if (span > best) best = span;
  }
  return best;
}`,
        tests: [
          {
            name: "Finds longest bounded-jitter windows across spikes and plateaus",
            run: ({ longestStableWindow }, { assertEq }) => {
              assertEq(longestStableWindow([8, 2, 4, 7], 4), 2);
              assertEq(longestStableWindow([10, 1, 2, 4, 7, 2], 5), 4);
              assertEq(longestStableWindow([4, 2, 2, 2, 4, 4, 2, 2], 0), 3);
            },
          },
          {
            name: "Handles empty input, single frame, and negative limit cleanly",
            run: ({ longestStableWindow }, { assertEq }) => {
              assertEq(longestStableWindow([], 5), 0);
              assertEq(longestStableWindow([16], 0), 1);
              assertEq(longestStableWindow([16, 16], -1), 0);
            },
          },
          {
            name: "Scales cleanly in O(n) on a 2,000-frame telemetry trace",
            run: ({ longestStableWindow }, { assertEq }) => {
              const frames = Array.from({ length: 2000 }, (_, i) => (i === 999 ? 120 : 16 + (i % 4)));
              assertEq(longestStableWindow(frames, 3), 1000);
            },
          },
        ],
      },
      {
        id: "m07-lab-2-shortest-hops",
        title: "Problem 2 Checkpoint (Min 20–40): Minimum Safe Service Hops — O(V + E) BFS",
        badge: "M07 AI-Free #2",
        badgeClass: "badge-plum",
        filename: "shortestHops.js",
        promptHtml: `<p>Implement <code>shortestSafePath(graph, start, target, quarantined)</code> where <code>graph</code> is <code>Record&lt;string, string[]&gt;</code> and <code>quarantined</code> is <code>string[]</code>. Return shortest hop count avoiding all quarantined nodes (<code>0</code> if <code>start === target</code> and not quarantined; <code>-1</code> if unreachable or if <code>start</code>/<code>target</code> is quarantined).</p>`,
        starterCode: `function shortestSafePath(graph, start, target, quarantined = []) {
  // Solve COLD without AI using O(V + E) BFS!
  return -1;
}`,
        exportNames: ["shortestSafePath"],
        hints: [
          `Convert <code>quarantined</code> into a <code>Set</code>, check <code>blocked.has(start) || blocked.has(target)</code> upfront, and add neighbors to <code>visited</code> immediately when pushing onto the BFS queue.`,
        ],
        solutionNote: `Marking visited on enqueue prevents cyclic frontier explosion and guarantees O(V + E) runtime.`,
        solutionCode: `function shortestSafePath(graph, start, target, quarantined = []) {
  if (!graph || !start || !target) return -1;
  const blocked = new Set(quarantined || []);
  if (blocked.has(start) || blocked.has(target)) return -1;
  if (start === target) return 0;

  const visited = new Set([start]);
  const queue = [[start, 0]];
  let head = 0;

  while (head < queue.length) {
    const [node, hops] = queue[head++];
    const neighbors = graph[node] || [];
    for (const next of neighbors) {
      if (blocked.has(next) || visited.has(next)) continue;
      if (next === target) return hops + 1;
      visited.add(next);
      queue.push([next, hops + 1]);
    }
  }
  return -1;
}`,
        tests: [
          {
            name: "Routes around quarantined services in a cyclic dependency graph",
            run: ({ shortestSafePath }, { assertEq }) => {
              const g = {
                gateway: ["auth", "feed"],
                auth: ["gateway", "ledger"],
                feed: ["cache", "auth"],
                cache: ["ledger"],
                ledger: ["gateway"],
              };
              assertEq(shortestSafePath(g, "gateway", "ledger", ["auth"]), 3);
              assertEq(shortestSafePath(g, "gateway", "ledger", []), 2);
            },
          },
          {
            name: "Handles start === target and quarantined endpoints accurately",
            run: ({ shortestSafePath }, { assertEq }) => {
              const g = { a: ["b"], b: ["a"] };
              assertEq(shortestSafePath(g, "a", "a", []), 0);
              assertEq(shortestSafePath(g, "a", "a", ["a"]), -1);
              assertEq(shortestSafePath(g, "a", "b", ["b"]), -1);
            },
          },
          {
            name: "Terminates cleanly with -1 when cycles isolate the target",
            run: ({ shortestSafePath }, { assertEq }) => {
              const g = { a: ["b", "c"], b: ["c", "d"], c: ["a", "b"], d: ["e"], e: [] };
              assertEq(shortestSafePath(g, "a", "e", ["d"]), -1);
            },
          },
        ],
      },
    ],
    grill: [
      { title: "Grill 1 · Amortized O(n) Proof", q: `"Why do the inner pop loops in longestStableWindow still execute O(n) operations total rather than O(n^2)?"` },
      { title: "Grill 2 · Visited on Enqueue", q: `"In shortestSafePath, what breaks on dense cyclic graphs if you mark nodes visited on dequeue instead of on enqueue?"` },
    ],
    quizzes: [
      {
        id: "m07-q1",
        tag: "Amortized Complexity",
        prompt: "Why do two monotonic deques maintain `O(n)` total time in `longestStableWindow` despite nested `while` loops?",
        correctIndex: 2,
        summary: "Every array index enters and exits each deque at most once, bounding total deque operations at 4n.",
        options: [
          { text: "Deques sort every window slice via binary search", why: "Binary search per step would cost `O(n log n)`; monotonic deques avoid sorting entirely." },
          { text: "Windows never shrink past one element per step", why: "A single extreme spike can shrink `left` across many elements in one step, which is amortized over earlier pushes." },
          { text: "Every element enters and leaves each deque once", why: "Across all `n` iterations, `maxQ` and `minQ` each perform at most `n` pushes and `n` pops total." },
          { text: "VMs cache subarray bounds inside hidden object headers", why: "JS/JVM engines do not memoize arbitrary range extrema automatically." },
        ],
      },
      {
        id: "m07-q2",
        tag: "Graph BFS Invariant",
        prompt: "What happens in unweighted BFS if you mark nodes `visited` on dequeue instead of on enqueue?",
        correctIndex: 0,
        summary: "Unvisited neighbors get pushed repeatedly by multiple frontier nodes before being popped, causing queue blowup.",
        options: [
          { text: "Duplicate frontier entries cause queue memory blowups quickly", why: "Many nodes on level `k` can push the same neighbor on level `k+1` before it is dequeued, inflating time and memory." },
          { text: "Computed shortest hop distances double across acyclic trees", why: "Trees have unique paths so distances stay intact, whereas dense graphs suffer duplicate queue entries." },
          { text: "Level traversal reverses into depth-first postorder node visits", why: "A FIFO queue still explores level-by-level, just with redundant duplicate vertices." },
          { text: "Disconnected target vertices return zero instead of negative", why: "Unreachable targets still exhaust the queue and return `-1`." },
        ],
      },
    ],
    rubric: AI_FREE_RUBRIC,
  },

  // ===================== M08 =====================
  {
    id: "mock-08",
    code: "M08",
    slug: "m08-mobile-system-design-radio-live",
    track: "Mobile & Cross-Stack System Design",
    levelLabel: "Senior L5/E5 ( & Strong Mid L4)",
    minutes: 45,
    arcLabel: "45-Min RADIO System Design",
    companyStyle: "Meta / Google / Uber / DoorDash Mobile System Design",
    title: "Design an Offline-First Collaborative Field-Inspection & Media App",
    lead: "Run a realistic 45-minute RADIO Mobile & Cross-Stack System Design round: scope mobile constraints, architect a Room Single Source of Truth (SSOT) + split metadata/media outbox, specify delta sync & 409 conflict APIs, and survive a 2GB-RAM + subway-offline + old-APK curveball.",
    localPath: "reference/system-design-cheat-sheet.html",
    localCmd: "Keep RADIO Cheat Sheet closed during the 45-min run; audit afterward",
    rules: "Open a blank scratchpad or diagram canvas, start the 45-minute timer, and speak out loud continuously. Drive transitions across R → A → D → I → O yourself before the phase markers hit—never wait for the interviewer to rescue pacing!",
    phases: [
      { startMin: 0, endMin: 8, label: "R · Requirements, Scale, Network & Battery Constraints (Min 0–8)" },
      { startMin: 8, endMin: 20, label: "A + D · Client Architecture, Room SSOT & Outbox Schema (Min 8–20)" },
      { startMin: 20, endMin: 35, label: "I · Delta Sync API, Chunked Media Upload & 409 Conflicts (Min 20–35)" },
      { startMin: 35, endMin: 45, label: "O · Memory/OOM, Old-APK Compat, Rollout & Curveball (Min 35–45)" },
    ],
    phase1Title: "Phase 1 (R + A) · Scope Constraints & High-Level Client Architecture (Min 0–20)",
    phase1Html: `<p><strong>Prompt:</strong> Design an offline-first <strong>Collaborative Field-Inspection &amp; Media App</strong> used by 200,000 daily field engineers inspecting basements, tunnels, and cell towers. Multiple inspectors collaborate on shared site reports containing 100+ checklist items and high-resolution 12MP–50MB annotated photos.</p>
      <ul>
        <li><strong>R · Requirements &amp; Mobile Constraints (Min 0–8):</strong> Pin down instant <code>&lt; 50ms</code> local UI writes with zero data loss on process death, strict separation between tiny checklist edits and heavy photo uploads on metered cellular plans, multi-device collaboration semantics, and 6-month-old APK support.</li>
        <li><strong>A · Client &amp; Cross-Stack Architecture (Min 8–20):</strong> Draw unidirectional data flow (<code>Compose UI ← ViewModel StateFlow ← Repository ← Room Flow SSOT</code>) paired with <strong>two decoupled WorkManager pipelines</strong>: an urgent <em>Metadata Outbox Worker</em> (any connected network) and a metered-policy <em>Chunked Media Upload Worker</em> (presigned resumable object-store URLs), poked via lightweight FCM data messages.</li>
      </ul>`,
    phase1Tabs: {
      kotlin: `// Client Architecture Boundary: UI observes ONLY Room Flow SSOT (never raw network DTOs!)
class InspectionRepository(
  private val db: InspectionDatabase,
  private val workManager: WorkManager
) {
  fun observeInspection(id: String): Flow<InspectionUiModel> =
    combine(db.inspectionDao().observeById(id), db.outboxDao().observePendingFor(id)) { entity, pending ->
      entity.overlayPendingMutations(pending) // local unacked edits always win in UI!
    }

  suspend fun saveChecklistField(id: String, fieldKey: String, value: String) {
    db.withTransaction {
      db.inspectionDao().applyLocalPatch(id, fieldKey, value)
      db.outboxDao().insert(MutationOutboxEntity(clientOpId = UUID.randomUUID().toString(), entityId = id, fieldKey = fieldKey, value = value))
    }
    workManager.enqueueUniqueWork("meta-sync", ExistingWorkPolicy.KEEP, buildConnectedMetaWork())
  }
}`,
      java: `// Backend Sync & Media Session Coordinator (Spring Boot)
// 1. Metadata mutations hit stateless API -> Postgres (optimistic version + idempotency key)
// 2. Large 50MB photos bypass app-server heap via presigned resumable GCS/S3 chunk URLs!
public record MediaUploadSessionResponse(
    String mediaId,
    String uploadSessionUrl,
    int chunkSizeBytes,
    long resumeOffsetBytes) {}`,
    },
    phase2Title: "Phase 2 (D + I) · Room SSOT Schema, Delta Sync & Resumable Media Uploads (Min 20–35)",
    phase2Html: `<p>Specify your concrete <strong>Data Model (D)</strong> and <strong>Wire Interfaces (I)</strong> before moving to optimizations:</p>
      <ul>
        <li><strong>Room Schema Rules:</strong> Separate <code>inspections</code> (server snapshot + <code>serverVersion</code>), <code>mutation_outbox</code> (<code>clientOpId</code>, <code>baseVersion</code>, field patch, <code>retries</code>, <code>status</code>), and <code>media_uploads</code> (app-scoped file URI, SHA-256 checksum, <code>uploadedOffsetBytes</code>, <code>sizeBytes</code>—<strong>never</strong> raw multi-MB <code>ByteArray</code> BLOBs in SQLite!).</li>
        <li><strong>Delta Pull + Metadata Push + 409 Resolution:</strong> Pull via opaque cursor <code>GET /v1/inspections/delta?cursor={token}&amp;limit=100</code>. Push field-level patches with <code>Idempotency-Key: {clientOpId}</code>; auto-merge disjoint checklist fields on the server and return <code>409 Conflict</code> with <code>{ serverValue, serverAuthor, serverVersion }</code> only when two inspectors modified the exact same field concurrently.</li>
        <li><strong>Resumable Chunked Media:</strong> Upload 2MB chunks via <code>PATCH</code> with <code>Upload-Offset</code>; checklist metadata commits immediately with a <code>pendingMediaId</code> placeholder so teammates see progress even while Wi-Fi upload is deferred.</li>
      </ul>`,
    phase2Tabs: {
      kotlin: `@Entity(tableName = "media_uploads")
data class MediaUploadEntity(
  @PrimaryKey val mediaId: String,
  val inspectionId: String,
  val localFileUri: String,      // App filesDir URI; avoids 2MB SQLite CursorWindow crash!
  val sha256Hex: String,
  val totalBytes: Long,
  val uploadedOffsetBytes: Long, // Resumes from exact chunk boundary after tunnel drop
  val retries: Int = 0,
  val state: UploadState = UploadState.QUEUED
)

data class DeltaSyncResponse(
  val upserts: List<InspectionDto>,
  val tombstones: List<String>,
  val nextCursor: String,        // Opaque server watermark (never client device clock!)
  val hasMore: Boolean
)`,
    },
    phase3Title: "Phase 3 (O) · Senior Curveball: Subway Offline Edits + 50MB Photos + 2GB RAM Low-End Android (Min 35–45)",
    phase3Html: `<p><strong>Interviewer Pressure-Test:</strong> Three failure modes strike simultaneously during pilot rollout on budget <code>2GB RAM</code> Android devices:</p>
      <ol>
        <li><strong>OOM Crashes in 200-Photo Grid &amp; Upload Worker:</strong> Explain why decoding full 4000×3000 ARGB_8888 bitmaps consumes ~48MB per image, how Coil/<code>BitmapFactory.Options.inSampleSize</code> downsamples to target viewport pixels, and why chunk uploads must stream a <code>64KB</code> buffer from <code>FileInputStream</code> instead of calling <code>File.readBytes()</code>.</li>
        <li><strong>Subway Signal Flapping Drain:</strong> Connectivity flickers for 3 seconds at each station. Prevent radio wake-lock thrashing with WorkManager exponential backoff + jitter, batching mutations, and reserving foreground sync services (<code>FOREGROUND_SERVICE_TYPE_DATA_SYNC</code>) strictly for user-initiated "Sync Before Leaving Site".</li>
        <li><strong>6-Month-Old APK Forward Compatibility:</strong> Newer clients add a <code>THERMAL_SCAN</code> checklist block type. Older APKs must deserialize unknown discriminators into an <code>UnknownBlock(rawJson)</code> sealed subtype, render a graceful "Update app to view thermal scan" card, and preserve <code>rawJson</code> untouched so edits never delete newer teammates' blocks!</li>
      </ol>`,
    lab: {
      id: "m08-lab-sync-planner",
      title: "Browser Checkpoint: Offline Outbox & Metered Media Upload Planner",
      badge: "M08 RADIO Engine",
      badgeClass: "badge-teal",
      filename: "syncPlanner.js",
      promptHtml: `<p>Implement <code>planUploadExecution(ops, device)</code> partitioning queued ops <code>{ id, type: "meta"|"photo", sizeBytes, retries }</code> given <code>device = { network: "offline"|"cellular"|"wifi", freeDiskBytes, maxCellularPhotoBytes }</code> into <code>{ immediate: string[], deferredWifi: string[], dropPermanent: string[] }</code> using these exact rules:</p>
        <ol>
          <li><strong>Poison-pill quarantine:</strong> If <code>op.retries &gt;= 5</code> or <code>op.sizeBytes &lt;= 0</code>, place <code>op.id</code> in <code>dropPermanent</code> (even when offline).</li>
          <li><strong>Offline hold:</strong> Otherwise, if <code>device.network === "offline"</code>, place <code>op.id</code> in <code>deferredWifi</code>.</li>
          <li><strong>Disk staging guard:</strong> Otherwise, if <code>op.type === "photo"</code> and <code>op.sizeBytes &gt; device.freeDiskBytes</code>, place <code>op.id</code> in <code>deferredWifi</code>.</li>
          <li><strong>Cellular policy:</strong> On <code>"cellular"</code>, all surviving <code>"meta"</code> ops go to <code>immediate</code>; surviving <code>"photo"</code> ops go to <code>immediate</code> only if <code>op.sizeBytes &lt;= device.maxCellularPhotoBytes</code>, else <code>deferredWifi</code>.</li>
          <li><strong>Wi-Fi &amp; Metadata-First Ordering:</strong> On <code>"wifi"</code>, all surviving ops (passing disk guard) go to <code>immediate</code>. In <code>immediate</code>, <strong>all <code>"meta"</code> IDs must appear before all <code>"photo"</code> IDs</strong> (preserving relative order within each type). <code>deferredWifi</code> and <code>dropPermanent</code> preserve input order.</li>
        </ol>`,
      starterCode: `function planUploadExecution(ops, device) {
  return { immediate: [], deferredWifi: [], dropPermanent: [] };
}`,
      exportNames: ["planUploadExecution"],
      hints: [
        `Collect surviving immediate candidates into two buckets—<code>immediateMeta</code> and <code>immediatePhoto</code>—then return <code>immediate: [...immediateMeta, ...immediatePhoto]</code> so server checklist records exist before photo attachments bind!`,
      ],
      solutionNote: `Mirrors production split-queue WorkManager scheduling: quarantine poison ops, respect cellular/disk budgets, and commit metadata before media blobs.`,
      solutionCode: `function planUploadExecution(ops, device) {
  const immediateMeta = [];
  const immediatePhoto = [];
  const deferredWifi = [];
  const dropPermanent = [];

  for (const op of ops) {
    if (!op || op.retries >= 5 || op.sizeBytes <= 0) {
      if (op && op.id) dropPermanent.push(op.id);
      continue;
    }
    if (device.network === "offline") {
      deferredWifi.push(op.id);
      continue;
    }
    if (op.type === "photo" && op.sizeBytes > device.freeDiskBytes) {
      deferredWifi.push(op.id);
      continue;
    }
    if (op.type === "meta") {
      immediateMeta.push(op.id);
    } else if (
      device.network === "wifi" ||
      (device.network === "cellular" && op.sizeBytes <= device.maxCellularPhotoBytes)
    ) {
      immediatePhoto.push(op.id);
    } else {
      deferredWifi.push(op.id);
    }
  }

  return {
    immediate: [...immediateMeta, ...immediatePhoto],
    deferredWifi,
    dropPermanent,
  };
}`,
      tests: [
        {
          name: "Cellular: drops poison ops, orders metadata before small photos, defers heavy photos",
          run: ({ planUploadExecution }, { assertEq }) => {
            const ops = [
              { id: "p-small", type: "photo", sizeBytes: 1_500_000, retries: 0 },
              { id: "p-huge", type: "photo", sizeBytes: 25_000_000, retries: 1 },
              { id: "m-1", type: "meta", sizeBytes: 1_200, retries: 2 },
              { id: "m-poison", type: "meta", sizeBytes: 900, retries: 5 },
              { id: "m-2", type: "meta", sizeBytes: 800, retries: 0 },
            ];
            assertEq(
              planUploadExecution(ops, {
                network: "cellular",
                freeDiskBytes: 100_000_000,
                maxCellularPhotoBytes: 2_000_000,
              }),
              {
                immediate: ["m-1", "m-2", "p-small"],
                deferredWifi: ["p-huge"],
                dropPermanent: ["m-poison"],
              }
            );
          },
        },
        {
          name: "Wi-Fi: runs metadata-first immediate uploads while guarding low free disk space",
          run: ({ planUploadExecution }, { assertEq }) => {
            const ops = [
              { id: "p-ok", type: "photo", sizeBytes: 10_000_000, retries: 0 },
              { id: "p-disk-tight", type: "photo", sizeBytes: 50_000_000, retries: 0 },
              { id: "m-check", type: "meta", sizeBytes: 2_000, retries: 1 },
            ];
            assertEq(
              planUploadExecution(ops, {
                network: "wifi",
                freeDiskBytes: 20_000_000,
                maxCellularPhotoBytes: 2_000_000,
              }),
              {
                immediate: ["m-check", "p-ok"],
                deferredWifi: ["p-disk-tight"],
                dropPermanent: [],
              }
            );
          },
        },
        {
          name: "Offline: quarantines permanent poison ops and holds all valid ops safely",
          run: ({ planUploadExecution }, { assertEq }) => {
            const ops = [
              { id: "m-1", type: "meta", sizeBytes: 500, retries: 0 },
              { id: "p-bad", type: "photo", sizeBytes: 0, retries: 0 },
              { id: "p-1", type: "photo", sizeBytes: 4_000_000, retries: 4 },
            ];
            assertEq(
              planUploadExecution(ops, {
                network: "offline",
                freeDiskBytes: 500_000_000,
                maxCellularPhotoBytes: 2_000_000,
              }),
              {
                immediate: [],
                deferredWifi: ["m-1", "p-1"],
                dropPermanent: ["p-bad"],
              }
            );
          },
        },
      ],
    },
    grill: [
      { title: "Grill 1 · Room SQLite CursorWindow", q: `"What exact Android runtime failure occurs if an engineer stores 15MB inspection photos directly inside a Room BLOB column instead of file URIs?"` },
      { title: "Grill 2 · Six-Month-Old APK Safety", q: `"When APK v2.4 adds a THERMAL_SCAN block, how do you prevent a collaborator on APK v2.1 from wiping that block when saving an offline edit?"` },
    ],
    quizzes: [
      {
        id: "m08-q1",
        tag: "Android Storage & OOM",
        prompt: "Why must high-resolution inspection photos live on app file storage with only URIs stored in Room?",
        correctIndex: 1,
        summary: "Android SQLite CursorWindow enforces a ~2MB row buffer cap; large BLOBs throw SQLiteBlobTooBigException and thrash memory.",
        options: [
          { text: "Room forbids storing string columns alongside binary columns", why: "Room supports `ByteArray` columns syntactically, which makes large BLOBs a silent production trap." },
          { text: "SQLite CursorWindow caps rows near two megabytes strictly", why: "Reading rows larger than `CursorWindow` (~2MB) crashes with `SQLiteBlobTooBigException` and causes GC thrashing." },
          { text: "WorkManager deletes database files after every reboot cycle", why: "Room SQLite files persist across reboots inside internal app storage." },
          { text: "Jetpack Compose blocks rendering images loaded from disk", why: "Image loaders like Coil stream and downsample file URIs from disk efficiently." },
        ],
      },
      {
        id: "m08-q2",
        tag: "Forward Compatibility",
        prompt: "How should a six-month-old Android APK deserialize an unrecognized checklist block type from newer clients?",
        correctIndex: 3,
        summary: "Preserve unknown payloads verbatim in a fallback sealed subtype and send field-level patches so unknown blocks are never erased.",
        options: [
          { text: "Throw strict parsing exceptions and wipe local cache", why: "Crashing or wiping local Room tables locks older clients out of shared inspections." },
          { text: "Delete unrecognized server blocks during next mutation push", why: "Dropping unknown fields silently destroys data authored by teammates on newer APKs." },
          { text: "Block application startup until Play Store forces updates", why: "Field inspectors working offline in basements cannot download a 60MB APK update mid-shift." },
          { text: "Preserve raw unknown JSON intact with fallback cards", why: "Round-trip unknown enum variants safely and patch individual fields rather than overwriting full documents." },
        ],
      },
      {
        id: "m08-q3",
        tag: "Split Sync Queues",
        prompt: "Why decouple lightweight checklist metadata sync from multi-megabyte photo uploads on flaky cellular networks?",
        correctIndex: 0,
        summary: "Small JSON patches commit in milliseconds over weak signal without head-of-line blocking behind stalled 50MB photo uploads.",
        options: [
          { text: "Large photos never block urgent checklist state updates", why: "Splitting queues avoids head-of-line blocking so teammates see text edits immediately while blobs wait for Wi-Fi or chunk retries." },
          { text: "HTTP protocols forbid sending JSON alongside binary headers", why: "Multipart HTTP supports mixed content, though monolithic multipart uploads fail badly on flaky mobile links." },
          { text: "Cellular modems drop packets smaller than ten kilobytes", why: "Small packets actually succeed far more reliably during brief signal windows." },
          { text: "Android terminates apps running one shared background queue", why: "Android does not forbid single queues; head-of-line blocking and metered data budgets motivate separating them." },
        ],
      },
    ],
    rubric: SYSDESIGN_RUBRIC,
  },
];
