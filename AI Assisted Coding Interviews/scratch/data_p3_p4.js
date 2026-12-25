/* Phase 3 (L11-L14), Phase 4 (L15-L17) */
module.exports = [
  // ===================== L11 =====================
  {
    id: "lesson-11",
    num: "11",
    slug: "0011-boundary-and-input-validation-audits",
    phaseLabel: "Phase 3 · Auditing AI Code",
    title: "Boundary, Off-by-One & Input Validation Audits",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Build a 60-second reflex for catching empty collections, falsy zeroes, nullable DTO traps, silent invalid coercion, and off-by-one pagination bounds in every AI diff.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Universal 8-Point Audit Checklist</a>`,
    conceptHtml: `
      <p>LLMs optimize for the <strong>happy path</strong>: non-empty lists, present JSON keys, positive integers, and interior loop indices. In 2027 AI-enabled interviews, automated grading suites deliberately hammer your code with boundary payloads—<code>0</code> retries, <code>0%</code> discounts, whitespace-only handles, empty pages, and exact last-page offsets—to separate engineers who actively audit diffs from candidates who trust green sample tests.</p>
      <p>For an Android developer bridging to Mid (L4/E4) and Senior (L5/E5), boundary rigor starts at the <strong>trust perimeter</strong>: Retrofit/Kotlin Serialization DTO mappers, DeepLink <code>Uri</code> query parsers, Spring Boot <code>@RequestBody</code> records, and Python API handlers. Validate and normalize once at ingress with <code>require(...)</code> and <code>takeIf { it.isNotBlank() }</code> so interior ViewModels and domain services never rely on <code>!!</code> or cluttered null checks.</p>
      <ul>
        <li><strong>Empty &amp; whitespace-only inputs:</strong> Test <code>[]</code>, <code>""</code>, and <code>"   "</code> (use Kotlin <code>isNotBlank()</code>, not just <code>isNotEmpty()</code>).</li>
        <li><strong>Single-element &amp; exact upper bounds:</strong> Check <code>size == 1</code>, index <code>0</code>, index <code>n - 1</code>, and strict <code>&lt;</code> vs. inclusive <code>&lt;=</code> (e.g., <code>hasNext = page &lt; totalPages</code>).</li>
        <li><strong>Falsy valid business values:</strong> <code>0</code>, <code>0L</code>, <code>""</code>, and <code>false</code> are valid data—never use Python <code>val or default</code>, JS <code>val || default</code>, or <code>.filter(Boolean)</code> when zero is legal.</li>
        <li><strong>Nullable DTO fields without <code>!!</code>:</strong> Malformed backend payloads turn <code>dto.email!!</code> into production crashes; normalize with <code>dto.email?.trim()?.takeIf { it.isNotEmpty() }</code>.</li>
        <li><strong>Fail fast vs. silent coercion:</strong> Silently rewriting <code>page = 0</code> or <code>pageSize = -5</code> to <code>1</code> masks caller bugs; throw <code>IllegalArgumentException</code> / return <code>400 Bad Request</code>.</li>
        <li><strong>Numeric extremes:</strong> Guard against <code>NaN</code>, <code>Infinity</code>, and 32-bit <code>Int</code> overflow on <code>(page - 1) * pageSize</code> or retry backoff math.</li>
      </ul>`,
    workedDiffHtml: `
      <p>Compare an AI-generated Android DTO mapper + <code>PagingSource</code> boundary helper against a production-safe Kotlin audit:</p>
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">FeedPageMapper.kt · Boundary &amp; Falsy-Zero Audit</span>
          <span class="badge badge-rust">3 Hidden Defects</span>
        </div>
        <pre><code><span class="tok-cmt">// AI first draft: crashes on null JSON, drops 0-badge counts, loops forever on last page</span>
<span class="tok-bad">fun mapFeedPage(dto: FeedPageDto, reqPage: Int): FeedPage {</span>
<span class="tok-bad">  val p = if (reqPage &lt;= 0) 1 else reqPage               // Bug 1: silently coerces invalid page=0</span>
<span class="tok-bad">  val author = dto.authorHandle!!                        // Bug 2: NPE crash on missing JSON field</span>
<span class="tok-bad">  val nextKey = if (p &lt;= dto.totalPages) p + 1 else null // Bug 3: off-by-one fetches empty page N+1!</span>
<span class="tok-bad">  return FeedPage(author, dto.unreadCount ?: 1, nextKey)</span>
<span class="tok-bad">}</span>

<span class="tok-cmt">// Production-safe audit: fail fast at ingress, preserve 0, strict &lt; upper bound</span>
<span class="tok-good">fun mapFeedPage(dto: FeedPageDto, reqPage: Int): Result&lt;FeedPage&gt; = runCatching {</span>
<span class="tok-good">  require(reqPage &gt;= 1) { "reqPage must be &gt;= 1, got $reqPage" }</span>
<span class="tok-good">  require(dto.totalPages &gt;= 0) { "totalPages cannot be negative" }</span>
<span class="tok-good">  val author = dto.authorHandle?.trim()?.takeIf { it.isNotEmpty() }</span>
<span class="tok-good">      ?: throw IllegalArgumentException("authorHandle required")</span>
<span class="tok-good">  val unread = (dto.unreadCount ?: 0).also { require(it &gt;= 0) }</span>
<span class="tok-good">  val nextKey = if (reqPage &lt; dto.totalPages) reqPage + 1 else null</span>
<span class="tok-good">  FeedPage(author = author, unreadCount = unread, nextKey = nextKey)</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Why this matters on Android &amp; Backend:</strong> In Jetpack Paging 3, <code>p &lt;= totalPages</code> returns a non-null <code>nextKey</code> on the final page (and even when <code>totalPages == 0</code> if <code>p == 0</code>!), triggering unnecessary network fetches at the bottom of a <code>LazyColumn</code>. Replacing <code>!!</code> and silent coercion with explicit boundary preconditions isolates bad payloads immediately.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Kotlin / Android: validate at the DTO boundary without !!; preserve valid 0 values
data class PageSlice<T>(
    val data: List<T>,
    val page: Int,
    val pageSize: Int,
    val totalPages: Int,
    val hasNext: Boolean,
)

fun <T> paginate(items: List<T>, page: Int, pageSize: Int): PageSlice<T> {
    require(page >= 1) { "page must be >= 1" }
    require(pageSize in 1..100) { "pageSize must be in 1..100" }
    val totalPages = if (items.isEmpty()) 0 else (items.size + pageSize - 1) / pageSize
    val start = ((page - 1).toLong() * pageSize).coerceAtMost(items.size.toLong()).toInt()
    val end = (start.toLong() + pageSize).coerceAtMost(items.size.toLong()).toInt()
    return PageSlice(
        data = items.subList(start, end).toList(),
        page = page,
        pageSize = pageSize,
        totalPages = totalPages,
        hasNext = page < totalPages, // strict '<' prevents empty N+1 fetch
    )
}`,
      java: `// Java 21 / Spring Boot: fail fast in record compact constructor & avoid Optional.get()
public record PageQuery(int page, int pageSize) {
  public PageQuery {
    if (page < 1 || pageSize < 1 || pageSize > 100) {
      throw new IllegalArgumentException("Invalid pagination bounds");
    }
  }
}

Order order = orderRepo.findById(orderId)
    .orElseThrow(() -> new OrderNotFoundException(orderId));`,
      python: `# Python: check identity against None so valid 0 is never overwritten!
# Note: in Python isinstance(True, int) is True, so reject bool explicitly!
def resolve_retries(retries: int | None, default: int = 3) -> int:
    if retries is None:
        return default
    if isinstance(retries, bool) or not isinstance(retries, int) or retries < 0:
        raise ValueError("retries must be a non-negative integer")
    return retries`,
    },
    juniorTrap: `"Slapping !! onto a nullable Retrofit DTO field or accepting AI's page || 1 fallback because the happy-path JSON sample test passed."`,
    midSay: `"Before moving to Part 2, let me check empty lists, whitespace strings, valid zero values, and the exact last-page boundary."`,
    seniorSay: `"I see three boundary defects in the AI diff: falsy-zero coercion masks invalid page=0 inputs, filter(Boolean) strips valid zero items, and page <= totalPages causes an extra empty fetch on the final page. I'll enforce strict preconditions at ingress."`,
    labs: [
      {
        id: "l11-lab-1-paginate",
        title: "Lab 1: Audit & Fix an AI-Generated Pagination Helper",
        badge: "Boundary Audit",
        badgeClass: "badge-rust",
        filename: "paginate.js",
        promptHtml: `<p>The AI wrote <code>getPage(items, page, pageSize)</code> (1-indexed <code>page</code>) with subtle falsy-zero and boundary bugs. Fix it so:</p>
          <ul>
            <li>Throw <code>"invalid"</code> if <code>!Array.isArray(items)</code>, <code>!Number.isSafeInteger(page) || page &lt; 1</code>, or <code>!Number.isSafeInteger(pageSize) || pageSize &lt; 1</code>.</li>
            <li>Return <code>{ data, page, pageSize, total, totalPages, hasNext }</code>. For empty <code>items</code>, <code>totalPages = 0</code> and <code>hasNext = false</code>.</li>
            <li>Valid falsy items inside <code>items</code> (like <code>0</code>, <code>""</code>, <code>false</code>) MUST be preserved!</li>
          </ul>`,
        starterCode: `function getPage(items, page, pageSize) {
  const p = page || 1;
  const s = pageSize || 10;
  const start = (p - 1) * s;
  const data = items.slice(start, start + s).filter(Boolean);
  const totalPages = Math.ceil(items.length / s);
  return { data, page: p, pageSize: s, total: items.length, totalPages, hasNext: p <= totalPages };
}`,
        exportNames: ["getPage"],
        hints: [
          `Notice <code>page || 1</code> turns invalid <code>0</code> into <code>1</code> silently, <code>.filter(Boolean)</code> deletes valid <code>0</code>/<code>""</code>/<code>false</code>, and <code>p &lt;= totalPages</code> is off-by-one!`,
          `Use <code>hasNext: page &lt; totalPages</code> (strict less-than).`,
        ],
        solutionNote: `Three real-world bugs caught in one helper: silent invalid coercion, falsy-item stripping, and off-by-one <code>hasNext</code>.`,
        solutionCode: `function getPage(items, page, pageSize) {
  if (
    !Array.isArray(items) ||
    !Number.isSafeInteger(page) || page < 1 ||
    !Number.isSafeInteger(pageSize) || pageSize < 1
  ) {
    throw new Error("Invalid pagination arguments");
  }
  const total = items.length;
  const totalPages = total === 0 ? 0 : Math.ceil(total / pageSize);
  const start = (page - 1) * pageSize;
  const data = start >= total ? [] : items.slice(start, start + pageSize);
  return { data, page, pageSize, total, totalPages, hasNext: page < totalPages };
}`,
        tests: [
          { name: "Preserves falsy values 0, '', false inside data", run: ({ getPage }, { assertEq }) => assertEq(getPage([0, "", false, 1], 1, 3), { data: [0, "", false], page: 1, pageSize: 3, total: 4, totalPages: 2, hasNext: true }) },
          { name: "Last page sets hasNext to false (not off-by-one)", run: ({ getPage }, { assertEq }) => assertEq(getPage([1, 2, 3, 4], 2, 2), { data: [3, 4], page: 2, pageSize: 2, total: 4, totalPages: 2, hasNext: false }) },
          { name: "Empty list yields totalPages 0 and hasNext false", run: ({ getPage }, { assertEq }) => assertEq(getPage([], 1, 10), { data: [], page: 1, pageSize: 10, total: 0, totalPages: 0, hasNext: false }) },
          { name: "Out-of-range page beyond totalPages returns empty slice safely", run: ({ getPage }, { assertEq }) => assertEq(getPage([10, 20], 5, 2), { data: [], page: 5, pageSize: 2, total: 2, totalPages: 1, hasNext: false }) },
          { name: "Throws on page 0 or pageSize 0 (does not silently coerce)", run: ({ getPage }, { assertThrows }) => {
            assertThrows(() => getPage([1], 0, 5), "invalid");
            assertThrows(() => getPage([1], 1, 0), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l11-q1",
        tag: "Python · Falsy Zero",
        prompt: "What happens when a Python caller passes `retries=0` into this AI-generated helper?",
        code: `def fetch_user(user_id, retries=None):
    retries = retries or 3
    return run_with_retries(user_id, retries)`,
        correctIndex: 1,
        summary: "`or` tests truthiness rather than identity against `None`, clobbering valid `0`.",
        options: [
          { text: "Zero retries executes once with no extra attempts", why: "False—0 is falsy in Python, so `0 or 3` evaluates to 3 instead of 0." },
          { text: "Zero is falsy so Python silently uses three", why: "Correct—always check `if retries is None:` whenever 0 is a valid domain input." },
          { text: "Python raises a TypeError comparing zero with None", why: "Boolean `or` never raises a TypeError on `int` and `int`; it silently falls back." },
          { text: "The helper loops forever inside the retry wrapper", why: "It runs 3 retries instead of 0—a silent semantic bug, not an infinite loop." },
        ],
      },
      {
        id: "l11-q2",
        tag: "Kotlin · DTO Boundary",
        prompt: "A Retrofit DTO arrives with `email = \"   \"` (three spaces) or `null`. Which Kotlin boundary validation safely rejects both without risking a `NullPointerException`?",
        code: `data class SignupDto(val email: String?)`,
        correctIndex: 2,
        summary: "Combine safe-call trimming with `takeIf { it.isNotBlank() }` at the trust perimeter.",
        options: [
          { text: "Use dto.email!! first and check length greater zero", why: "`!!` throws an immediate NullPointerException whenever `email` is missing from JSON." },
          { text: "Check dto.email != null and forward raw whitespace", why: "A non-null check lets `\"   \"` slip past validation and corrupt downstream records." },
          { text: "Trim nullable input and require takeIf isNotBlank passes", why: "Correct—`dto.email?.trim()?.takeIf { it.isNotBlank() }` cleanly handles both `null` and spaces." },
          { text: "Catch runtime crashes inside Compose UI text rendering", why: "Validation belongs at the data boundary, never by catching NPEs inside UI composables." },
        ],
      },
      {
        id: "l11-q3",
        tag: "Android · Paging Off-by-One",
        prompt: "An AI-generated Android `PagingSource` computes `nextKey = if (page <= totalPages) page + 1 else null`. What happens when the user reaches `page == totalPages`?",
        correctIndex: 0,
        summary: "`<=` treats the final valid page as still having another page after it.",
        options: [
          { text: "It fires one extra network fetch for empty items", why: "Correct—when `page == totalPages`, `<=` evaluates true and requests nonexistent `totalPages + 1`." },
          { text: "It drops the final page of valid server records", why: "That happens when `<` is accidentally written as `page < totalPages - 1`, the opposite off-by-one." },
          { text: "It crashes Room immediately with a negative offset error", why: "`totalPages + 1` is positive; the bug is a wasted empty round-trip, not a negative offset." },
          { text: "It resets LazyColumn scroll state back to page one", why: "Returning `totalPages + 1` appends an empty page end-of-pagination response rather than resetting to 1." },
        ],
      },
      {
        id: "l11-q4",
        tag: "Spring Boot · Fail Fast",
        prompt: "Why is silently clamping `pageSize = 0` to `10` inside a Spring Boot REST controller usually worse than rejecting with `400 Bad Request`?",
        correctIndex: 3,
        summary: "Silent coercion hides broken caller math behind plausible-looking 200 OK payloads.",
        options: [
          { text: "Java records crash whenever positive integers replace zero", why: "Java allows assigning `10`; the flaw is API contract semantics, not JVM mechanics." },
          { text: "Clamping integers consumes gigabytes of extra JVM heap", why: "Primitive `int` clamping uses zero heap memory." },
          { text: "Databases reject SQL queries whenever LIMIT equals ten", why: "`LIMIT 10` is completely valid SQL in every relational engine." },
          { text: "Silent coercion hides client bugs behind plausible responses", why: "Correct—failing fast with 400 surfaces broken mobile/frontend pagination math during testing." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Fail Fast vs. Coerce", q: `"When an Android client sends page=0 to your Spring Boot API, why is returning 400 Bad Request better than silently defaulting to page=1?"` },
      { title: "Probe 2 · Kotlin Nullability Perimeter", q: `"Why can Gson/Retrofit deserialize a null into a Kotlin non-null String if you omit Kotlin Serialization or boundary validation, and how do you defend against it?"` },
    ],
  },

  // ===================== L12 =====================
  {
    id: "lesson-12",
    num: "12",
    slug: "0012-hidden-mutation-and-aliasing-traps",
    phaseLabel: "Phase 3 · Auditing AI Code",
    title: "Hidden Mutation, Aliasing & Closure Capture Traps",
    levelLabel: "Mid L4 + Senior L5",
    lead: "In-place sorts, mutated `StateFlow` lists in Jetpack Compose, uncopied Java DTO collections, shared mutable defaults in Python, and late-binding loop closures silently corrupt state.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Audit Sheet: Mutation &amp; Aliasing Traps</a>`,
    conceptHtml: `
      <p>Hidden mutation is one of the deadliest categories of <strong>Confidently Wrong Output</strong> because a function's return value looks accurate in a single-call test while caller-owned collections or reactive UI streams break two layers away. LLMs routinely call in-place <code>.sort()</code>, reuse module-level or default-argument containers, and mutate nested objects without allocating a new snapshot reference.</p>
      <p>On Android, this hits hardest in <strong>Jetpack Compose + <code>MutableStateFlow&lt;UiState&gt;</code></strong>. <code>StateFlow</code> enforces built-in <code>distinctUntilChanged</code> conflation via <code>Any.equals()</code>. If your <code>UiState</code> holds a <code>MutableList</code> and you call <code>items.add(newItem)</code> before emitting, both the previous value and the new value point to the <em>exact same mutated heap list</em>—<code>old == new</code> evaluates to <code>true</code>, <code>StateFlow</code> drops the emission, and your <code>LazyColumn</code> never recomposes!</p>
      <ul>
        <li><strong>Kotlin / Compose <code>StateFlow</code>:</strong> Keep every <code>UiState</code> property deeply immutable (<code>val items: List&lt;Item&gt;</code>) and transition state atomically via <code>_ui.update { it.copy(items = it.items + newItem) }</code>.</li>
        <li><strong>Java Spring Boot DTOs &amp; Caches:</strong> Use <code>List.copyOf(input)</code> inside record compact constructors and getters so callers cannot mutate cached collections in place.</li>
        <li><strong>Python Mutable Default Arguments:</strong> <code>def add(x, buf=[]):</code> allocates one list at function definition time and shares it across every request forever; always default to <code>None</code>.</li>
        <li><strong>Late-Binding Loop Closures:</strong> Lambdas created inside a loop that capture a mutated loop variable all observe its <em>final</em> value unless bound early (e.g., Python <code>lambda x, i=i: ...</code>).</li>
      </ul>`,
    workedDiffHtml: `
      <p>Inspect why this AI-generated Android <code>CartViewModel</code> freezes the Compose UI and races across threads—and how atomic immutable updates fix both:</p>
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">CartViewModel.kt · StateFlow Aliasing vs. Immutable Snapshot</span>
          <span class="badge badge-rust">Compose Frozen UI Bug</span>
        </div>
        <pre><code><span class="tok-cmt">// AI first draft: mutates shared MutableList in place -&gt; StateFlow conflates &amp; skips UI update!</span>
<span class="tok-bad">data class CartUiState(val items: MutableList&lt;CartItem&gt; = mutableListOf())</span>
<span class="tok-bad">fun onAddClicked(item: CartItem) {</span>
<span class="tok-bad">  val list = _uiState.value.items</span>
<span class="tok-bad">  list.add(item)                                // Mutates existing backing list on heap!</span>
<span class="tok-bad">  _uiState.value = _uiState.value.copy(items = list) // old.items === new.items -&gt; equals() is true!</span>
<span class="tok-bad">}</span>

<span class="tok-cmt">// Production-safe audit: immutable List + atomic CAS _uiState.update + item copy</span>
<span class="tok-good">data class CartUiState(val items: List&lt;CartItem&gt; = emptyList())</span>
<span class="tok-good">fun onAddClicked(item: CartItem) {</span>
<span class="tok-good">  _uiState.update { state -&gt;</span>
<span class="tok-good">    val exists = state.items.any { it.sku == item.sku }</span>
<span class="tok-good">    val next = if (exists) {</span>
<span class="tok-good">      state.items.map { if (it.sku == item.sku) it.copy(qty = it.qty + item.qty) else it }</span>
<span class="tok-good">    } else state.items + item</span>
<span class="tok-good">    state.copy(items = next)</span>
<span class="tok-good">  }</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Root cause in one sentence:</strong> Because <code>oldState.items</code> and <code>newState.items</code> point to the exact same mutated <code>ArrayList</code> instance, <code>oldState == newState</code> compares the list against itself (always <code>true</code>!), causing <code>MutableStateFlow</code> to suppress emission and Compose to skip recomposition.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Android StateFlow: atomic CAS update + fresh immutable List & data class copies
data class CartItem(val sku: String, val qty: Int)
data class CartUiState(val items: List<CartItem> = emptyList())

private val _ui = MutableStateFlow(CartUiState())
val ui: StateFlow<CartUiState> = _ui.asStateFlow()

fun addItem(incoming: CartItem) {
    _ui.update { current ->
        val hit = current.items.any { it.sku == incoming.sku }
        val updated = if (hit) {
            current.items.map {
                if (it.sku == incoming.sku) it.copy(qty = it.qty + incoming.qty) else it
            }
        } else {
            current.items + incoming
        }
        current.copy(items = updated)
    }
}`,
      java: `// Java 21 / Spring Boot: defensive immutable snapshot in record constructor
public record CartSnapshot(List<CartItem> items) {
  public CartSnapshot {
    items = List.copyOf(items); // blocks external caller .sort() or .add() mutation
  }
}`,
      python: `# Python: fix BOTH mutable default args AND late-binding loop closures
def append_audit(event: str, buf: list[str] | None = None) -> list[str]:
    target = [] if buf is None else list(buf)  # defensive copy of caller list
    target.append(event)
    return target

# Bind i=i at definition time so all 3 lambdas don't return 2!
multipliers = [lambda x, factor=i: x * factor for i in range(3)]`,
    },
    juniorTrap: `"Putting a MutableList inside a Compose UiState data class, calling list.add(), and burning 20 interview minutes wondering why LazyColumn never updates."`,
    midSay: `"I'll allocate a fresh list and clone updated item objects instead of mutating caller inputs or reusing a shared default."`,
    seniorSay: `"In-place mutation breaks StateFlow's equals-based conflation in Compose, corrupts shared caches in Spring, and leaks cross-request state via Python default args. Enforcing immutable snapshots at state boundaries eliminates all three."`,
    labs: [
      {
        id: "l12-lab-1-immutable-cart",
        title: "Lab 1: Fix Shared-Reference Cart Corruption",
        badge: "Aliasing Audit",
        badgeClass: "badge-rust",
        filename: "cart.js",
        promptHtml: `<p>Fix <code>addItemImmutable(cart, item)</code> so adding an item (or incrementing qty for an existing <code>item.sku</code>) returns a <strong>completely independent snapshot</strong> without mutating <code>cart</code>, <code>cart.items</code>, the passed-in <code>item</code> reference, or any existing item object inside <code>cart.items</code>.</p>`,
        starterCode: `const DEFAULT_CART = { items: [] };
function addItemImmutable(cart = DEFAULT_CART, item) {
  const existing = cart.items.find((i) => i.sku === item.sku);
  if (existing) {
    existing.qty += item.qty;
  } else {
    cart.items.push(item);
  }
  return cart;
}`,
        exportNames: ["addItemImmutable"],
        hints: [
          `Never reuse a module-level mutable <code>DEFAULT_CART</code>; default to <code>{ items: [] }</code> inline or create fresh objects.`,
          `Use <code>.map((i) =&gt; i.sku === item.sku ? { ...i, qty: i.qty + item.qty } : { ...i })</code> and push <code>{ ...item }</code> when adding a new SKU.`,
        ],
        solutionNote: `Clean structural copying prevents cross-request leaks (Python default bug), caller aliasing corruption, and skipped UI updates (Android StateFlow bug).`,
        solutionCode: `function addItemImmutable(cart = { items: [] }, item) {
  const sourceItems = cart && Array.isArray(cart.items) ? cart.items : [];
  let found = false;
  const nextItems = sourceItems.map((entry) => {
    if (entry.sku === item.sku) {
      found = true;
      return { ...entry, qty: entry.qty + item.qty };
    }
    return { ...entry };
  });
  if (!found) nextItems.push({ ...item });
  return { ...cart, items: nextItems };
}`,
        tests: [
          { name: "Two default calls do NOT leak items across carts", run: ({ addItemImmutable }, { assertEq }) => {
            const c1 = addItemImmutable(undefined, { sku: "A", qty: 1 });
            const c2 = addItemImmutable(undefined, { sku: "B", qty: 2 });
            assertEq(c1.items, [{ sku: "A", qty: 1 }]);
            assertEq(c2.items, [{ sku: "B", qty: 2 }]);
          }},
          { name: "Incrementing qty does NOT mutate original cart or item object", run: ({ addItemImmutable }, { assertEq }) => {
            const origItem = { sku: "X", qty: 1 };
            const orig = { items: [origItem] };
            const updated = addItemImmutable(orig, { sku: "X", qty: 3 });
            assertEq(updated.items, [{ sku: "X", qty: 4 }]);
            assertEq(origItem.qty, 1);
            assertEq(orig.items.length, 1);
          }},
          { name: "Mutating incoming item after call does NOT corrupt stored cart", run: ({ addItemImmutable }, { assertEq }) => {
            const incoming = { sku: "Z", qty: 2 };
            const snap = addItemImmutable({ items: [] }, incoming);
            incoming.qty = 999;
            assertEq(snap.items, [{ sku: "Z", qty: 2 }]);
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l12-q1",
        tag: "Android · Compose StateFlow",
        prompt: "In an Android `ViewModel`, `UiState` holds `val items: MutableList<String>`. You run `_ui.value.items.add(\"new\")` and `_ui.value = _ui.value.copy()`. Why does Jetpack Compose skip recomposition?",
        correctIndex: 1,
        summary: "`StateFlow` drops emissions when `old == new`; aliasing one mutated `MutableList` makes `equals()` compare the list to itself.",
        options: [
          { text: "Compose blocks all UI updates triggered from inside ViewModels", why: "ViewModels are the standard state holder for Compose; the bug is aliased mutation, not ViewModel architecture." },
          { text: "Both snapshots share one mutated list so equals passes", why: "Correct—`old.items` and `new.items` reference the exact same mutated list, so `StateFlow` conflates the emission." },
          { text: "Kotlin data class copy clears every list element automatically", why: "`copy()` performs a shallow field copy preserving the exact list reference and its elements." },
          { text: "StateFlow throws an exception whenever copy receives a list", why: "No exception is thrown—which is why this bug fails silently without a stack trace." },
        ],
      },
      {
        id: "l12-q2",
        tag: "Python · Mutable Default",
        prompt: "What does this Python snippet print on the second call?",
        code: `def add_tag(tag, tags=[]):
    tags.append(tag)
    return tags

add_tag("java")
print(add_tag("kotlin"))`,
        correctIndex: 2,
        summary: "Default parameter objects are evaluated once when `def` executes, not per call.",
        options: [
          { text: "Prints only kotlin inside a brand new list", why: "False—Python reuses the single default list created at function definition time." },
          { text: "Raises a ValueError for mutating a default list", why: "Python permits mutating default containers silently with zero runtime errors." },
          { text: "Prints both java and kotlin in same list", why: "Correct—both invocations append to the exact same shared list object." },
          { text: "Prints an empty list because return drops values", why: "`tags` is returned directly containing both accumulated elements." },
        ],
      },
      {
        id: "l12-q3",
        tag: "Java · Defensive Copy",
        prompt: "Why should a Java 21 `record OrderDto(List<String> tags)` execute `tags = List.copyOf(tags);` inside its compact constructor?",
        correctIndex: 0,
        summary: "`record` fields are `final` references, not deeply immutable collections unless defensively copied.",
        options: [
          { text: "Callers cannot mutate internal state through original list", why: "Correct—`List.copyOf` creates an unmodifiable defensive snapshot decoupled from the caller's `ArrayList`." },
          { text: "Java records fail compilation without calling List.copyOf first", why: "Records compile fine with raw `List` fields, leaving them vulnerable to caller aliasing." },
          { text: "List.copyOf automatically sorts every string in ascending order", why: "`List.copyOf` preserves exact iteration order without sorting." },
          { text: "Spring Jackson refuses serializing any standard ArrayList field", why: "Jackson serializes `ArrayList` and unmodifiable lists identically." },
        ],
      },
      {
        id: "l12-q4",
        tag: "Closures · Late Binding",
        prompt: "In Python, `fns = [lambda: i for i in range(3)]` builds three zero-arg callbacks. What does `[f() for f in fns]` evaluate to?",
        correctIndex: 3,
        summary: "Python closures bind variable names dynamically (late binding), reading `i` after the loop finishes at `2`.",
        options: [
          { text: "Returns zero one two in strict ascending order", why: "To capture `0, 1, 2`, you must bind default argument `lambda i=i: i` at creation time." },
          { text: "Raises a NameError because loop variable leaves scope", why: "Comprehension scope retains `i = 2` inside the closure cell." },
          { text: "Returns three None values because lambdas omit return", why: "Python lambdas implicitly return the evaluated expression `i`." },
          { text: "Returns two two two from late closure binding", why: "Correct—all three lambdas reference the same cell `i`, whose final value after the loop is `2`." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · StateFlow Thread Safety", q: `"Why is _uiState.update { ... } safer than _uiState.value = _uiState.value.copy(...) when two coroutines on Dispatchers.IO update screen state concurrently?"` },
      { title: "Probe 2 · Compose Stability & Performance", q: `"Beyond avoiding silent UI freezes, how do immutable Kotlin Lists (or kotlinx.collections.immutable) help the Compose compiler skip unnecessary child recompositions?"` },
    ],
  },

  // ===================== L13 =====================
  {
    id: "lesson-13",
    num: "13",
    slug: "0013-async-concurrency-and-idempotency",
    phaseLabel: "Phase 3 · Auditing AI Code",
    title: "Async, Concurrency, Race Conditions & Idempotency",
    levelLabel: "Senior L5 Focus",
    lead: "The #1 Senior mobile & backend differentiator: catch check-then-act races, broken retry idempotency, Spring `@Transactional` proxy bypasses, and swallowed Kotlin `CancellationException`s.",
    sourceHtml: `<a href="../capstone/ledgerflow.html">Applied directly in LedgerFlow Capstone</a>`,
    conceptHtml: `
      <p><strong>Check-then-act</strong> (<code>if (balance &gt;= amt) balance -= amt</code>) looks completely innocent in single-threaded unit tests and blows up the instant two cellular retries, two double-tapped Android "Pay" clicks, or two Spring Boot worker threads overlap. Both requests read the old balance before either write commits—producing lost updates, negative balances, or double charges.</p>
      <p>At the Senior L5 bar across Android and backend, concurrency correctness connects client and server into one contract. The Android client generates a deterministic or pre-allocated <code>Idempotency-Key</code> <em>outside</em> the retry loop, prevents duplicate UI taps via single-flight state or <code>Mutex</code>, and preserves Kotlin <strong>structured concurrency</strong> when screens cancel. The backend enforces atomicity at the database layer—never an unsynchronized per-pod <code>HashMap</code>—via unique <code>(tenant_id, idempotency_key)</code> constraints, payload-mismatch conflict checks, and conditional SQL updates.</p>
      <ul>
        <li><strong>Kotlin Coroutines Structured Cancellation:</strong> Wrapping <code>suspend</code> calls in <code>catch (e: Exception)</code> or careless <code>runCatching</code> catches <code>CancellationException</code>! Always rethrow <code>if (e is CancellationException) throw e</code> so cancelled <code>viewModelScope</code> jobs stop immediately instead of running as zombie writers.</li>
        <li><strong>Tenant-Scoped Idempotency + Payload Hash:</strong> Scope keys as <code>(tenant_id, idempotency_key)</code>. Same key + same payload replays the stored response; same key + <em>different</em> amount/currency must fail with <code>409 Conflict</code>.</li>
        <li><strong>Atomic Database Writes:</strong> Replace read-modify-write in JVM/Python memory with conditional SQL (<code>UPDATE accounts SET balance = balance - :amt WHERE id = :id AND balance &gt;= :amt</code>) or <code>@Version</code> optimistic locking.</li>
        <li><strong>Spring <code>@Transactional</code> Self-Invocation Trap:</strong> Calling <code>this.debitWallet()</code> inside the same bean bypasses Spring's AOP proxy—no transaction starts and exceptions do not roll back!</li>
      </ul>`,
    workedDiffHtml: `
      <p>Audit an AI-generated Android payment repository that attempts automatic retries—spot the two classic Senior-level coroutine and idempotency bugs:</p>
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">PaymentRepository.kt · Retry Idempotency &amp; Cancellation Audit</span>
          <span class="badge badge-rust">Double-Charge + Zombie Coroutine</span>
        </div>
        <pre><code><span class="tok-cmt">// AI first draft: fresh UUID per retry double-charges; catch(Exception) eats cancellation!</span>
<span class="tok-bad">suspend fun payWithRetry(amountCents: Long): Result&lt;Receipt&gt; {</span>
<span class="tok-bad">  repeat(3) {</span>
<span class="tok-bad">    try {</span>
<span class="tok-bad">      val key = UUID.randomUUID().toString() // Bug 1: new key on every retry defeats idempotency!</span>
<span class="tok-bad">      return Result.success(api.charge(key, amountCents))</span>
<span class="tok-bad">    } catch (e: Exception) {                 // Bug 2: swallows CancellationException &amp; retries!</span>
<span class="tok-bad">      delay(200)</span>
<span class="tok-bad">    }</span>
<span class="tok-bad">  }</span>
<span class="tok-bad">  return Result.failure(IOException("exhausted"))</span>
<span class="tok-bad">}</span>

<span class="tok-cmt">// Production-safe audit: stable caller key across attempts + explicit CancellationException rethrow</span>
<span class="tok-good">suspend fun payWithRetry(idempotencyKey: String, amountCents: Long): Result&lt;Receipt&gt; {</span>
<span class="tok-good">  require(idempotencyKey.isNotBlank() &amp;&amp; amountCents &gt; 0)</span>
<span class="tok-good">  var lastError: IOException? = null</span>
<span class="tok-good">  repeat(3) { attempt -&gt;</span>
<span class="tok-good">    try {</span>
<span class="tok-good">      return Result.success(api.charge(idempotencyKey, amountCents))</span>
<span class="tok-good">    } catch (e: CancellationException) {</span>
<span class="tok-good">      throw e // preserve structured cancellation immediately!</span>
<span class="tok-good">    } catch (e: IOException) {</span>
<span class="tok-good">      lastError = e</span>
<span class="tok-good">      if (attempt &lt; 2) delay(150L * (attempt + 1))</span>
<span class="tok-good">    }</span>
<span class="tok-good">  }</span>
<span class="tok-good">  return Result.failure(lastError ?: IOException("charge failed"))</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Double impact:</strong> If attempt 1 succeeded on the server but timed out over cellular radio, generating a fresh <code>UUID.randomUUID()</code> inside the loop charges the user's card a second time. Worse, catching generic <code>Exception</code> traps <code>CancellationException</code> when the user leaves the checkout screen!
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Kotlin Coroutines: ALWAYS rethrow CancellationException & keep idempotencyKey stable
suspend fun executeIdempotentCharge(
    idempotencyKey: String,
    amountCents: Long,
): Result<ChargeDto> {
    return try {
        val dto = paymentApi.charge(
            headerKey = idempotencyKey,
            body = ChargeRequest(amountCents = amountCents),
        )
        Result.success(dto)
    } catch (e: CancellationException) {
        throw e // never swallow coroutine cancellation!
    } catch (e: IOException) {
        Result.failure(e)
    }
}`,
      java: `// Spring Boot: atomic conditional SQL debit avoids check-then-act race across pods!
@Modifying
@Query("UPDATE Account a SET a.balanceCents = a.balanceCents - :amt " +
       "WHERE a.id = :id AND a.tenantId = :tenant AND a.balanceCents >= :amt")
int tryAtomicDebit(
    @Param("tenant") String tenantId,
    @Param("id") String accountId,
    @Param("amt") long amountCents); // returns 0 rows if insufficient funds`,
      python: `# Python / Backend: tenant-scoped idempotency with 409 payload-conflict check
def record_or_replay(store: dict, tenant_id: str, idem_key: str, amount_cents: int):
    scoped_key = (tenant_id, idem_key)
    if scoped_key in store:
        saved_amt, saved_resp = store[scoped_key]
        if saved_amt != amount_cents:
            raise ValueError("409 Conflict: idempotency key payload mismatch")
        return {**saved_resp, "replayed": True}
    resp = {"ok": True, "amount_cents": amount_cents, "replayed": False}
    store[scoped_key] = (amount_cents, resp)
    return resp`,
    },
    juniorTrap: `"Generating UUID.randomUUID() inside the network retry loop and wrapping suspend calls in catch (e: Exception) without rethrowing CancellationException."`,
    midSay: `"I'll attach a stable idempotency key generated before the retry loop so duplicate timeouts replay the original charge response."`,
    seniorSay: `"Check-then-act in app memory races across pods. We need a unique (tenant_id, idempotency_key) constraint with 409 payload-mismatch detection, an atomic conditional SQL UPDATE for balance debits, and explicit CancellationException rethrow in Kotlin coroutines."`,
    labs: [
      {
        id: "l13-lab-1-idempotent-charge",
        title: "Lab 1: Build an Idempotent Charge Processor (Safe Retries + Payload Conflict)",
        badge: "Concurrency / Fintech",
        badgeClass: "badge-plum",
        filename: "ledger.js",
        promptHtml: `<p>Implement <code>createChargeProcessor()</code> returning <code>{ charge({ tenantId, idempotencyKey, amountCents }), getBalance(tenantId) }</code> (starting balance <code>10000</code> cents per tenant).</p>
          <ul>
            <li>Throw <code>"invalid"</code> if <code>amountCents &lt;= 0</code> or missing key/tenant.</li>
            <li>If the same <code>(tenantId, idempotencyKey)</code> repeats with the <strong>same</strong> <code>amountCents</code>, return the original result with <code>replayed: true</code> and do <strong>NOT</strong> debit again!</li>
            <li>If the same <code>(tenantId, idempotencyKey)</code> repeats with a <strong>different</strong> <code>amountCents</code>, throw <code>"conflict"</code>!</li>
            <li>If balance &lt; <code>amountCents</code>, return <code>{ ok: false, reason: "insufficient", replayed: false }</code> (and memoize that outcome too!).</li>
          </ul>`,
        starterCode: `function createChargeProcessor() {
  const balances = new Map();
  return {
    getBalance(tenantId) { return balances.has(tenantId) ? balances.get(tenantId) : 10000; },
    charge({ tenantId, idempotencyKey, amountCents }) {
      // Implement idempotency, conflict detection, and safe debit!
      return { ok: true, amountCents, replayed: false };
    }
  };
}`,
        exportNames: ["createChargeProcessor"],
        hints: [
          `Nested <code>Map&lt;tenantId, Map&lt;key, { amountCents, result }&gt;&gt;</code> prevents delimiter collision completely (unlike naive string concatenation)!`,
          `Return shallow copies (<code>{ ...saved.result, replayed: true }</code>) so callers cannot mutate your stored idempotency ledger.`,
        ],
        solutionNote: `This exact pattern—tenant-scoped idempotency + payload-hash conflict check—is the core of Stripe, Square, and LedgerFlow interviews.`,
        solutionCode: `function createChargeProcessor() {
  const balances = new Map();
  const records = new Map();

  function getBalance(tenantId) {
    return balances.has(tenantId) ? balances.get(tenantId) : 10000;
  }

  function charge({ tenantId, idempotencyKey, amountCents }) {
    if (!tenantId || !idempotencyKey || !Number.isSafeInteger(amountCents) || amountCents <= 0) {
      throw new Error("Invalid charge request");
    }
    if (!records.has(tenantId)) records.set(tenantId, new Map());
    const tenantRecs = records.get(tenantId);

    if (tenantRecs.has(idempotencyKey)) {
      const saved = tenantRecs.get(idempotencyKey);
      if (saved.amountCents !== amountCents) {
        throw new Error("Conflict: idempotency key reused with different amount");
      }
      return { ...saved.result, replayed: true };
    }

    const bal = getBalance(tenantId);
    let result;
    if (bal < amountCents) {
      result = { ok: false, reason: "insufficient", balanceAfter: bal, replayed: false };
    } else {
      const next = bal - amountCents;
      balances.set(tenantId, next);
      result = { ok: true, amountCents, balanceAfter: next, replayed: false };
    }
    tenantRecs.set(idempotencyKey, { amountCents, result });
    return { ...result };
  }

  return { charge, getBalance };
}`,
        tests: [
          { name: "Retries with same key debit only once and flag replayed", run: ({ createChargeProcessor }, { assertEq }) => {
            const p = createChargeProcessor();
            const r1 = p.charge({ tenantId: "t1", idempotencyKey: "k1", amountCents: 3000 });
            const r2 = p.charge({ tenantId: "t1", idempotencyKey: "k1", amountCents: 3000 });
            assertEq(r1.replayed, false);
            assertEq(r2.replayed, true);
            assertEq(p.getBalance("t1"), 7000);
          }},
          { name: "Same key with different amount throws conflict", run: ({ createChargeProcessor }, { assertThrows }) => {
            const p = createChargeProcessor();
            p.charge({ tenantId: "t1", idempotencyKey: "k1", amountCents: 1000 });
            assertThrows(() => p.charge({ tenantId: "t1", idempotencyKey: "k1", amountCents: 2000 }), "conflict");
          }},
          { name: "Keys are isolated across different tenants", run: ({ createChargeProcessor }, { assertEq }) => {
            const p = createChargeProcessor();
            p.charge({ tenantId: "t1", idempotencyKey: "k1", amountCents: 4000 });
            p.charge({ tenantId: "t2", idempotencyKey: "k1", amountCents: 5000 });
            assertEq(p.getBalance("t1"), 6000);
            assertEq(p.getBalance("t2"), 5000);
          }},
          { name: "Insufficient funds does not reduce balance and replays deterministically", run: ({ createChargeProcessor }, { assertEq }) => {
            const p = createChargeProcessor();
            const r1 = p.charge({ tenantId: "t1", idempotencyKey: "big", amountCents: 50000 });
            const r2 = p.charge({ tenantId: "t1", idempotencyKey: "big", amountCents: 50000 });
            assertEq(r1.ok, false);
            assertEq(r2.replayed, true);
            assertEq(p.getBalance("t1"), 10000);
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l13-q1",
        tag: "Kotlin · Coroutine Cancellation",
        prompt: "Why is `try { api.pay() } catch (e: Exception) { log(e) }` a high-severity defect inside a Kotlin `suspend` function on Android?",
        correctIndex: 2,
        summary: "`CancellationException` inherits from `IllegalStateException` (`Exception`); swallowing it breaks structured concurrency.",
        options: [
          { text: "Kotlin compilers forbid try blocks inside suspend functions", why: "`try/catch` compiles cleanly inside `suspend` functions, making this a silent runtime trap." },
          { text: "Catching Exception forces Retrofit onto the main thread", why: "Catch clauses do not switch coroutine dispatchers." },
          { text: "It swallows CancellationException so cancelled jobs keep running", why: "Correct—always rethrow `CancellationException` so parent scope cancellation propagates immediately." },
          { text: "Logging inside catch blocks corrupts Room database indexes", why: "Logging does not corrupt SQLite indexes; broken cancellation propagation is the defect." },
        ],
      },
      {
        id: "l13-q2",
        tag: "Spring · @Transactional Proxy",
        prompt: "In Spring Boot, `placeOrder()` calls `this.debitWallet()` inside the same service class, where only `debitWallet()` has `@Transactional`. What happens when an exception fires mid-debit?",
        correctIndex: 0,
        summary: "Self-invocation via `this.` bypasses Spring's AOP proxy wrapper completely.",
        options: [
          { text: "Proxy is bypassed so no new transaction starts", why: "Correct—calls via `this.` skip the Spring AOP proxy; extract a collaborator bean or annotate the entry method." },
          { text: "Spring rolls back every table across all databases", why: "Without an active transaction interceptor, automatic rollback never triggers." },
          { text: "Hibernate upgrades the query to serializable lock mode", why: "Spring never silently escalates isolation levels on self-invocation." },
          { text: "The Java compiler rejects methods calling same class", why: "It compiles without warning, making proxy bypass a notorious backend interview trap." },
        ],
      },
      {
        id: "l13-q3",
        tag: "Concurrency · Lost Update",
        prompt: "Two concurrent requests read `balance = 100` from SQL, check `balance >= 60` in JVM memory, and write `balance - 60`. Which pattern prevents double-spending across pods?",
        correctIndex: 1,
        summary: "Push the balance guard and subtraction into a single atomic database statement (or locked row transaction).",
        options: [
          { text: "Read balance twice in memory before saving entity", why: "Two non-atomic reads still suffer the exact same check-then-act race window." },
          { text: "Execute atomic UPDATE checking balance inside WHERE clause", why: "Correct—the database serializes row updates so at most one debit of 60 succeeds from 100." },
          { text: "Sleep fifty milliseconds between reading and writing rows", why: "Delays widen the race window rather than enforcing mutual exclusion." },
          { text: "Store wallet balances inside an unsynchronized static field", why: "Per-JVM static memory loses state on restart, races across threads, and diverges across pods." },
        ],
      },
      {
        id: "l13-q4",
        tag: "Fintech · Idempotency Conflict",
        prompt: "A client sends `Idempotency-Key: k9` for `1500` cents, then accidentally reuses `k9` with `4000` cents under the same tenant. How must a safe payment API respond?",
        correctIndex: 3,
        summary: "Reusing an idempotency key with mutated request parameters must fail explicitly with `409 Conflict` / `422`.",
        options: [
          { text: "Charge four thousand cents and overwrite old history", why: "Violates idempotency guarantees and causes unexpected duplicate charges." },
          { text: "Silently return success for four thousand without charging", why: "Lies to the caller that 4000 cents was collected when only 1500 cents settled." },
          { text: "Delete the original charge and refund fifteen hundred", why: "Accidental client key reuse must never silently reverse a settled transaction." },
          { text: "Reject mismatched payload reuse with 409 Conflict error", why: "Correct—comparing request payload fingerprints catches client key-reuse bugs immediately." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Multi-Pod In-Flight Race", q: `"Suppose two identical retry requests hit two different Spring Boot pods at the exact same millisecond before either commits. How does your SQL schema prevent both from executing?"` },
      { title: "Probe 2 · Android Offline Queue + Idempotency", q: `"If an Android WorkManager job retries an offline transfer 3 hours later, where and when must the idempotency key be persisted in Room?"` },
    ],
  },

  // ===================== L14 =====================
  {
    id: "lesson-14",
    num: "14",
    slug: "0014-security-and-trust-boundary-audits",
    phaseLabel: "Phase 3 · Auditing AI Code",
    title: "Security & Trust-Boundary Audits (Auth, IDOR, Injection)",
    levelLabel: "Senior L5 Focus",
    lead: "LLMs optimize for making features run—routinely hallucinating deprecated Android crypto wrappers, mutable PendingIntents, unscoped `findById` IDOR leaks, and timing-vulnerable webhook checks.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Audit Sheet: 2027 Mobile &amp; Backend Security Traps</a>`,
    stageGateNote: `Completed Phase 3! Now test your audit reflexes under a 60-min clock with <a href='../mocks/m05-python-mid-log-limiter.html'>Mock M05 (Python)</a> or <a href='../mocks/m03-springboot-mid-booking-api.html'>Mock M03 (Spring Boot)</a>.`,
    conceptHtml: `
      <p>Because LLM training data heavily weights older StackOverflow answers and quickstart demos, AI assistants consistently emit <strong>outdated or insecure trust-boundary code</strong>. On Android, models still suggest <code>androidx.security:security-crypto</code> (the legacy encrypted <code>SharedPreferences</code> wrapper), even though Google officially <strong>deprecated</strong> <code>security-crypto</code> due to synchronous main-thread disk/crypto I/O (triggering production ANRs) and unrecoverable OEM Keystore keyset corruption after backup/restore or OS upgrades.</p>
      <p>In a 2027 Mid/Senior interview, immediately flagging deprecated <code>security-crypto</code> and replacing it with <strong>Jetpack DataStore + Google Tink</strong> (an async <code>Aead</code> <code>Serializer</code> backed by Android Keystore <code>android-keystore://</code> master keys plus a <code>ReplaceFileCorruptionHandler</code>) is a standout Android signal. Pair that mobile depth with backend tenant-isolation and cryptographic boundary checks so every layer enforces zero-trust defaults:</p>
      <ul>
        <li><strong>Android Storage &amp; Crypto (2027 Standard):</strong> Use async <strong>Jetpack DataStore + Google Tink (<code>datastore-tink</code> / <code>Aead</code> <code>Serializer</code>)</strong> with Keystore-backed keysets and explicit corruption recovery—never plain prefs or deprecated <code>androidx.security:security-crypto</code>.</li>
        <li><strong>Android Platform &amp; Network Hardening:</strong> Always specify <code>PendingIntent.FLAG_IMMUTABLE</code> (blocking malicious apps from hijacking mutable intent extras), enforce <code>cleartextTrafficPermitted="false"</code> + pinning/trust anchors in <code>network_security_config.xml</code>, and strip OkHttp <code>BODY</code> logs in release builds.</li>
        <li><strong>Backend IDOR (Insecure Direct Object Reference):</strong> Never call <code>repo.findById(orderId)</code> alone! Push caller ownership into the query (<code>findByIdAndTenantId(orderId, principal.tenantId())</code>) and return <code>404</code> on mismatch so attackers cannot enumerate valid IDs.</li>
        <li><strong>Injection &amp; Webhook Spoofing:</strong> Use bound SQL/JPQL parameters (never string interpolation) and verify webhook HMAC-SHA256 digests with constant-time <code>hmac.compare_digest</code> / <code>MessageDigest.isEqual</code> plus a bounded timestamp replay window.</li>
      </ul>`,
    workedDiffHtml: `
      <p>Contrast an AI-generated pre-2025 Android session store + Spring lookup against a 2027 Staff-level security audit:</p>
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">AuthSessionStore.kt &amp; OrderRepo.java · 2027 Trust-Boundary Audit</span>
          <span class="badge badge-rust">Deprecated Crypto + IDOR</span>
        </div>
        <pre><code><span class="tok-cmt">// AI first draft: deprecated security-crypto blocks main thread; mutable PendingIntent; IDOR!</span>
<span class="tok-bad">// 1) Android: androidx.security:security-crypto synchronous prefs -&gt; ANRs &amp; Keystore bricking</span>
<span class="tok-bad">val legacyPrefs = createLegacySecurityCryptoPrefs(context) // DEPRECATED library!</span>
<span class="tok-bad">val pi = PendingIntent.getActivity(ctx, 0, intent, PendingIntent.FLAG_MUTABLE)</span>
<span class="tok-bad">// 2) Spring Boot: unscoped lookup leaks any tenant's order when UUID is guessed!</span>
<span class="tok-bad">Order order = orderRepo.findById(orderId).orElseThrow();</span>

<span class="tok-cmt">// 2027 Production-safe audit: Jetpack DataStore + Tink Aead + FLAG_IMMUTABLE + Tenant Query</span>
<span class="tok-good">// 1) Android: async DataStore&lt;ByteArray&gt; encrypted via Google Tink Aead + CorruptionHandler</span>
<span class="tok-good">val sessionStore = DataStoreFactory.create(</span>
<span class="tok-good">    serializer = TinkAeadSerializer(aead), // backed by android-keystore:// master key</span>
<span class="tok-good">    corruptionHandler = ReplaceFileCorruptionHandler { ByteArray(0) },</span>
<span class="tok-good">    produceFile = { context.dataStoreFile("session.pb.enc") }</span>
<span class="tok-good">)</span>
<span class="tok-good">val pi = PendingIntent.getActivity(ctx, 0, intent, PendingIntent.FLAG_IMMUTABLE)</span>
<span class="tok-good">// 2) Spring Boot: enforce caller tenantId inside the SQL query &amp; return 404 on mismatch</span>
<span class="tok-good">Order order = orderRepo.findByIdAndTenantId(orderId, principal.tenantId())</span>
<span class="tok-good">    .orElseThrow(() -&gt; new ResponseStatusException(HttpStatus.NOT_FOUND));</span></code></pre>
        <div class="code-caption">
          <strong>2027 Interview Differentiator:</strong> Explaining <em>why</em> <code>androidx.security:security-crypto</code> was deprecated (main-thread disk blocks + OEM Keystore corruption crashes without a recovery hook) and showing how <code>DataStore + Tink</code> solves both asynchronously immediately signals modern Android production experience.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// 2027 Android Standard: Jetpack DataStore + Google Tink AeadSerializer (Android Keystore)
class TinkAeadSerializer(private val aead: Aead) : Serializer<ByteArray> {
    override val defaultValue: ByteArray = ByteArray(0)

    override suspend fun readFrom(input: InputStream): ByteArray {
        val cipher = input.readBytes()
        if (cipher.isEmpty()) return defaultValue
        try {
            return aead.decrypt(cipher, ASSOCIATED_DATA)
        } catch (e: GeneralSecurityException) {
            throw CorruptionException("Keystore/Tink decryption failed", e)
        }
    }

    override suspend fun writeTo(t: ByteArray, output: OutputStream) {
        output.write(aead.encrypt(t, ASSOCIATED_DATA))
    }

    companion object {
        private val ASSOCIATED_DATA = "session_v1".encodeToByteArray()
    }
}
// Also enforce: PendingIntent.FLAG_IMMUTABLE + network_security_config cleartextTrafficPermitted="false"`,
      java: `// Spring Boot: enforce tenant isolation inside the repository query (zero IDOR path)
public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {
  Optional<OrderEntity> findByIdAndTenantId(UUID id, String tenantId);
}

// Constant-time webhook HMAC check in Java
boolean valid = MessageDigest.isEqual(
    expectedHex.getBytes(StandardCharsets.UTF_8),
    headerSig.getBytes(StandardCharsets.UTF_8));`,
      python: `# Python: constant-time HMAC-SHA256 + 5-minute timestamp window blocks spoofing & replay
import hmac, hashlib, time

def verify_webhook(secret: bytes, raw_body: bytes, ts_header: str, sig_header: str) -> bool:
    try:
        ts = int(ts_header)
    except ValueError:
        return False
    if abs(int(time.time()) - ts) > 300:
        return False
    signed = f"{ts}.".encode() + raw_body
    expected = hmac.new(secret, signed, hashlib.sha256).hexdigest()
    return hmac.compare_digest(expected, sig_header)`,
    },
    juniorTrap: `"Accepting AI's deprecated androidx.security:security-crypto snippet, leaving OkHttp BODY logging active in release, or fetching findById(id) without scoping by authenticated tenantId."`,
    midSay: `"I'll scope the lookup by authenticated tenantId, verify webhook HMACs in constant time, and persist Android tokens asynchronously with Jetpack DataStore and Tink."`,
    seniorSay: `"Deprecated security-crypto blocks the main thread and bricks on OEM Keystore corruption—I'll pair DataStore with a Tink AeadSerializer and ReplaceFileCorruptionHandler, enforce PendingIntent.FLAG_IMMUTABLE and cleartext-off network config, and push tenant ownership into the SQL WHERE clause."`,
    labs: [
      {
        id: "l14-lab-1-idor-guard",
        title: "Lab 1: Patch an AI-Generated Multi-Tenant Order Lookup (IDOR + Timing)",
        badge: "Security Audit",
        badgeClass: "badge-rust",
        filename: "authGuard.js",
        promptHtml: `<p>Implement two clean security guards:</p>
          <ul>
            <li><code>getOrderAuthorized(orders, callerTenantId, orderId)</code> — returns the matching order only if <code>order.tenantId === callerTenantId</code>; otherwise returns <code>null</code> (do NOT leak whether the order exists for another tenant!).</li>
            <li><code>constantTimeEqual(a, b)</code> — returns <code>true</code> only if strings <code>a</code> and <code>b</code> are equal, comparing every character position via XOR accumulation without early exit on character mismatch.</li>
          </ul>`,
        starterCode: `function getOrderAuthorized(orders, callerTenantId, orderId) {
  return orders.find((o) => o.id === orderId) || null;
}

function constantTimeEqual(a, b) {
  return a === b;
}`,
        exportNames: ["getOrderAuthorized", "constantTimeEqual"],
        hints: [
          `Filter by both <code>o.id === orderId &amp;&amp; o.tenantId === callerTenantId</code> and return <code>null</code> when either <code>callerTenantId</code> or <code>orderId</code> is missing.`,
          `In <code>constantTimeEqual</code>: reject non-strings or differing lengths, then accumulate <code>diff |= a.charCodeAt(i) ^ b.charCodeAt(i)</code> across all indices and return <code>diff === 0</code>.`,
        ],
        solutionNote: `Returning <code>null</code> (mapped to HTTP 404, not 403) prevents cross-tenant attackers from enumerating valid resource IDs.`,
        solutionCode: `function getOrderAuthorized(orders, callerTenantId, orderId) {
  if (!Array.isArray(orders) || !callerTenantId || !orderId) return null;
  const match = orders.find((o) => o.id === orderId && o.tenantId === callerTenantId);
  return match || null;
}

function constantTimeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string") return false;
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}`,
        tests: [
          { name: "Allows owner tenant to access their order", run: ({ getOrderAuthorized }, { assertEq }) => assertEq(getOrderAuthorized([{ id: "o1", tenantId: "t1" }], "t1", "o1"), { id: "o1", tenantId: "t1" }) },
          { name: "Blocks cross-tenant IDOR read (returns null)", run: ({ getOrderAuthorized }, { assertEq }) => assertEq(getOrderAuthorized([{ id: "o1", tenantId: "t1" }], "t2", "o1"), null) },
          { name: "Rejects missing callerTenantId even if order bears empty tenant", run: ({ getOrderAuthorized }, { assertEq }) => assertEq(getOrderAuthorized([{ id: "o1", tenantId: "" }], "", "o1"), null) },
          { name: "constantTimeEqual matches identically and rejects differences safely", run: ({ constantTimeEqual }, { assertEq }) => {
            assertEq(constantTimeEqual("abc123", "abc123"), true);
            assertEq(constantTimeEqual("abc123", "abc124"), false);
            assertEq(constantTimeEqual("abc", "abcd"), false);
            assertEq(constantTimeEqual(null, null), false);
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l14-q1",
        tag: "Android 2027 · DataStore + Tink",
        prompt: "Why do 2027 Android architectures replace deprecated `androidx.security:security-crypto` encrypted `SharedPreferences` with Jetpack DataStore plus Google Tink `Aead`?",
        correctIndex: 1,
        summary: "Async DataStore + Tink eliminates synchronous main-thread disk/crypto ANRs and recovers cleanly from OEM Keystore corruption via `ReplaceFileCorruptionHandler`.",
        options: [
          { text: "DataStore bypasses Android Keystore hardware keys during boot", why: "False—Tink `AndroidKeysetManager` still wraps its keyset with hardware-backed Android Keystore master keys." },
          { text: "Async I/O avoids main-thread ANRs and handles corruption", why: "Correct—DataStore runs off the UI thread on coroutines and pairs Tink `CorruptionException` with `ReplaceFileCorruptionHandler`." },
          { text: "Google Tink writes plaintext bearer tokens into logcat", why: "Never log secrets; Tink encrypts serialized bytes with authenticated AES-GCM (`Aead`)." },
          { text: "Old SharedPreferences drops strings longer than twenty bytes", why: "Size limits were not the deprecation driver; main-thread blocking and unrecoverable keyset corruption were." },
        ],
      },
      {
        id: "l14-q2",
        tag: "Android · PendingIntent & Network",
        prompt: "An AI diff creates a notification `PendingIntent` with `FLAG_MUTABLE` and enables cleartext traffic in `network_security_config.xml`. What is the right audit fix?",
        correctIndex: 0,
        summary: "Default to `PendingIntent.FLAG_IMMUTABLE` and `cleartextTrafficPermitted=\"false\"` across production configurations.",
        options: [
          { text: "Use FLAG_IMMUTABLE and disable cleartext traffic in config", why: "Correct—blocks third-party apps from mutating wrapped intents and prevents unencrypted HTTP downgrade/MITM leaks." },
          { text: "Broadcast bearer tokens inside implicit Android system intents", why: "Implicit broadcasts expose sensitive extras to any app registered for that action." },
          { text: "Trust all self-signed TLS certificates in production builds", why: "Trust-all `X509TrustManager` stubs allow trivial man-in-the-middle interception and trigger Play Store rejection." },
          { text: "Log full Authorization headers using OkHttp BODY level", why: "Release `BODY`/`HEADERS` logging leaks live bearer tokens and PII into shared device logs." },
        ],
      },
      {
        id: "l14-q3",
        tag: "Spring Boot · IDOR Defense",
        prompt: "Which Spring Data design prevents cross-tenant data leakage even when an attacker obtains a valid order UUID?",
        correctIndex: 2,
        summary: "Bind the authenticated caller's `tenantId` directly into the repository query predicate.",
        options: [
          { text: "Switch primary keys from integers to random strings", why: "UUIDs leaked via support links, webhooks, or browser history still expose data without authorization checks." },
          { text: "Hide the delete button inside the Android screen", why: "Attackers invoke backend REST endpoints directly with `curl`, bypassing client UI visibility rules." },
          { text: "Scope query by both orderId and authenticated tenantId", why: "Correct—`findByIdAndTenantId` enforces tenant isolation at the persistence boundary and maps cleanly to 404." },
          { text: "Log the caller email after returning the record", why: "Audit logging aids forensics after a breach but fails to block unauthorized cross-tenant disclosure." },
        ],
      },
      {
        id: "l14-q4",
        tag: "Python · Webhook Timing & Replay",
        prompt: "Why does a hardened Python webhook receiver pair `hmac.compare_digest(expected, sig)` with a signed timestamp-age check?",
        correctIndex: 3,
        summary: "Constant-time compare eliminates byte-by-byte timing leaks, while signing and bounding the timestamp stops captured packet replay.",
        options: [
          { text: "String equality crashes whenever hex digests differ early", why: "`==` does not crash; it short-circuits on the first mismatched byte, leaking timing side-channel information." },
          { text: "Compare digest compresses large JSON webhook request bodies", why: "`hmac.compare_digest` performs constant-time byte/string comparison, not payload compression." },
          { text: "Timestamps replace HMAC secrets so keys become optional", why: "Unsigned timestamps are trivially forged; the timestamp itself must be covered by the HMAC secret." },
          { text: "It blocks timing side-channels and old webhook replays", why: "Correct—`compare_digest` prevents timing oracle attacks and the signed timestamp window rejects stale replays." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · OEM Keystore Corruption Recovery", q: `"When a user restores an Android app onto a new phone and the Keystore master key cannot decrypt DataStore's Tink ciphertext, what exact UX and code flow should happen instead of crashing on startup?"` },
      { title: "Probe 2 · 404 vs. 403 on Cross-Tenant IDs", q: `"When tenant B requests an orderId owned by tenant A, why do security-conscious APIs return 404 Not Found rather than 403 Forbidden?"` },
    ],
  },

  // ===================== L15 =====================
  {
    id: "lesson-15",
    num: "15",
    slug: "0015-test-first-guardrails",
    phaseLabel: "Phase 4 · Verification Harnesses",
    title: "Test-First (TDD) Guardrails for AI-Generated Edits",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Tests are your executable contract with the AI. Lock down fast, deterministic failing assertions first—and audit AI-authored tests for tautologies and flaky `Thread.sleep` calls.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Verification Loop &amp; Anti-Tautology Guide</a>`,
    conceptHtml: `
      <p>Asking an LLM to generate <em>both</em> production logic and unit tests in a single prompt is one of the quietest traps in AI-assisted interviews. Because both artifacts come from the same probability pass, the model routinely produces <strong>tautological tests</strong>—copying the exact off-by-one expression into the assertion or stubbing mocks to return whatever the buggy method expects—giving you a wall of green checkmarks over broken behavior.</p>
      <p>Staff-bar engineers flip the loop: write 2–3 surgical boundary assertions with <strong>hand-computed literal expected values</strong> first, watch them fail for the right reason (<strong>Red → Green</strong>), and then steer the AI to pass them. On Android, pair <code>kotlinx.coroutines.test.runTest</code> (virtual coroutine time) with a 15-line in-memory <code>FakeRepository</code> instead of slow <code>Thread.sleep(...)</code> delays or fragile MockK chains that break on every internal refactor.</p>
      <ul>
        <li><strong>Hand-Computed Oracles:</strong> Assert exact concrete outputs (<code>assertEquals(90L, netCents)</code>), never mirrored formulas (<code>assertEquals(100 * 0.9, netCents)</code>).</li>
        <li><strong>Watch Red Before Green:</strong> Always run a new regression test <em>before</em> applying the fix—if it passes immediately, your test is hitting the wrong branch or asserting a tautology.</li>
        <li><strong>Virtual Time over Wall-Clock Sleeps:</strong> Use Kotlin <code>runTest</code> + <code>advanceTimeBy()</code> so 300ms debounce or retry backoff tests finish deterministically in 4ms.</li>
        <li><strong>Lightweight Fakes over Deep Mocks:</strong> An interface-backed <code>FakeFeedRepository</code> exercises real <code>StateFlow</code> emissions and error transitions without coupling tests to private call order.</li>
      </ul>`,
    workedDiffHtml: `
      <p>Compare a flaky, tautological AI-generated Android <code>ViewModel</code> test against a deterministic <code>runTest</code> + <code>FakeRepository</code> harness:</p>
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">FeedViewModelTest.kt · Flaky Tautology vs. Virtual-Time Fake</span>
          <span class="badge badge-sage">TDD Guardrail</span>
        </div>
        <pre><code><span class="tok-cmt">// AI first draft: flaky Thread.sleep + tautological math assertion + zero error coverage!</span>
<span class="tok-bad">@Test fun testDiscountedFeed() {</span>
<span class="tok-bad">  val vm = FeedViewModel(realNetworkRepo)</span>
<span class="tok-bad">  Thread.sleep(500) // Flaky on CI &amp; burns interview clock!</span>
<span class="tok-bad">  assertEquals(vm.rawPrice * 90 / 100, vm.ui.value.finalPrice) // Tautology mirrors code!</span>
<span class="tok-bad">}</span>

<span class="tok-cmt">// Production-safe harness: runTest virtual clock + FakeRepo + literal expected oracles</span>
<span class="tok-good">@Test fun emitsDiscountedPriceAndOfflineErrorDeterministically() = runTest {</span>
<span class="tok-good">  val fakeRepo = FakeFeedRepository(nextResult = Result.success(Item(priceCents = 1000L)))</span>
<span class="tok-good">  val vm = FeedViewModel(fakeRepo, dispatcher = StandardTestDispatcher(testScheduler))</span>
<span class="tok-good">  advanceUntilIdle()</span>
<span class="tok-good">  assertEquals(900L, (vm.ui.value as FeedUiState.Ready).finalPriceCents) // literal oracle</span>
<span class="tok-good"></span>
<span class="tok-good">  fakeRepo.nextResult = Result.failure(IOException("offline"))</span>
<span class="tok-good">  vm.refresh()</span>
<span class="tok-good">  advanceUntilIdle()</span>
<span class="tok-good">  assertTrue(vm.ui.value is FeedUiState.Error)</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Why interviewers reward this immediately:</strong> Injecting a <code>TestDispatcher</code> inside <code>runTest</code> eliminates non-deterministic thread sleeps, while literal hand-calculated values (<code>900L</code>) guarantee an AI math bug cannot masquerade as a passing test.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Kotlin / Android: deterministic ViewModel TDD with runTest + in-memory FakeRepository
class FakeFeedRepo(var response: Result<List<String>>) : FeedRepository {
    override suspend fun fetchItems(): Result<List<String>> = response
}

@Test
fun emitsErrorStateWhenRepositoryFails() = runTest {
    val repo = FakeFeedRepo(Result.failure(IOException("timeout")))
    val vm = FeedViewModel(repo, StandardTestDispatcher(testScheduler))
    vm.load()
    advanceUntilIdle() // virtual time: 0ms real wall-clock wait!
    assertIs<FeedUiState.Error>(vm.ui.value)
}`,
      java: `// Java / Spring Boot: pure JUnit 5 domain test runs in 15ms (skip slow @SpringBootTest!)
@Test
void rejectsOverlappingSlotAndAllowsBackToBackAdjacentSlot() {
  var existing = List.of(new Slot(9, 10));
  assertTrue(scheduler.findConflicts(existing, new Slot(10, 12)).isEmpty());
  assertEquals(1, scheduler.findConflicts(existing, new Slot(9, 11)).size());
}`,
      python: `# Python: parametrize independent literal expected values (zero mirrored math!)
import pytest

@pytest.mark.parametrize("subtotal,pct,cap,expected", [
    (1000, 15, 500, 850),   # normal 15% off
    (1000, 50, 200, 800),   # capped at 200 cents
    (1000, 0,  200, 1000),  # 0% falsy boundary preserved
])
def test_apply_coupon_boundaries(subtotal, pct, cap, expected):
    assert apply_coupon(subtotal, pct, cap) == expected`,
    },
    juniorTrap: `"Asking AI to generate both the implementation and unit tests in one prompt, seeing green checkmarks, and never verifying the tests actually fail when the bug is present."`,
    midSay: `"I'll write two boundary tests with hand-computed outputs first, confirm they fail, and then let AI implement the minimal pass."`,
    seniorSay: `"AI-written tests frequently mirror the implementation defect. I'll lock down literal expected oracles first, watch Red-to-Green, and use runTest with an in-memory FakeRepository instead of flaky sleeps or brittle deep mocks."`,
    labs: [
      {
        id: "l15-lab-1-dedupe-window",
        title: "Lab 1: Write Characterization Fix for Out-of-Order Event Dedup",
        badge: "Verification",
        badgeClass: "badge-sage",
        filename: "dedupe.js",
        promptHtml: `<p>Implement <code>dedupeLatestByKey(events)</code>: given <code>{ id, version, value }</code> entries possibly arriving out of order, keep the record with the <strong>highest <code>version</code></strong> per <code>id</code> (on equal-version tie, keep the later entry in the input array). Return independent cloned objects sorted ascending by <code>id</code>.</p>`,
        starterCode: `function dedupeLatestByKey(events) {
  const seen = new Set();
  return events.filter((e) => !seen.has(e.id) && seen.add(e.id));
}`,
        exportNames: ["dedupeLatestByKey"],
        hints: [
          `Use a <code>Map&lt;id, event&gt;</code>; replace when <code>!map.has(e.id) || e.version &gt;= map.get(e.id).version</code>.`,
          `Sort the resulting values ascending with <code>a.id &lt; b.id ? -1 : a.id &gt; b.id ? 1 : 0</code>.`,
        ],
        solutionNote: `Using <code>&gt;=</code> cleanly satisfies equal-version tie-breaking (latest arrival wins) without mutating the input array.`,
        solutionCode: `function dedupeLatestByKey(events) {
  const best = new Map();
  for (const e of events) {
    if (!best.has(e.id) || e.version >= best.get(e.id).version) {
      best.set(e.id, { ...e });
    }
  }
  return Array.from(best.values()).sort((a, b) =>
    a.id < b.id ? -1 : a.id > b.id ? 1 : 0
  );
}`,
        tests: [
          { name: "Keeps highest version even when arriving first", run: ({ dedupeLatestByKey }, { assertEq }) => assertEq(dedupeLatestByKey([{ id: "b", version: 3, value: "new" }, { id: "b", version: 1, value: "old" }]), [{ id: "b", version: 3, value: "new" }]) },
          { name: "Tie-breaks equal version by keeping later record", run: ({ dedupeLatestByKey }, { assertEq }) => assertEq(dedupeLatestByKey([{ id: "a", version: 2, value: "v1" }, { id: "a", version: 2, value: "v2" }]), [{ id: "a", version: 2, value: "v2" }]) },
          { name: "Returns results sorted ascending by id", run: ({ dedupeLatestByKey }, { assertEq }) => assertEq(dedupeLatestByKey([{ id: "z", version: 1, value: 1 }, { id: "a", version: 1, value: 2 }]).map((x) => x.id), ["a", "z"]) },
          { name: "Handles empty input cleanly without mutating caller array", run: ({ dedupeLatestByKey }, { assertEq }) => assertEq(dedupeLatestByKey([]), []) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l15-q1",
        tag: "TDD · Tautology Trap",
        prompt: "Why is prompting an AI assistant to write both `calcTax()` and `test_calc_tax()` in a single turn risky?",
        correctIndex: 1,
        summary: "Co-generated tests routinely duplicate the exact formula or boundary mistake inside the assertion.",
        options: [
          { text: "Unit tests execute slower when written by language models", why: "Execution speed is identical; logical independence of the expected oracle is what suffers." },
          { text: "Generated tests may mirror the bug and pass falsely", why: "Correct—hand-computed literal expectations break tautologies and prove real domain correctness." },
          { text: "JUnit skips test files that import any helper functions", why: "JUnit executes all `@Test` methods regardless of helper imports or authorship." },
          { text: "Automated tests always hide syntax errors from the compiler", why: "Compilers catch syntax errors immediately; semantic tautologies are what slip past unnoticed." },
        ],
      },
      {
        id: "l15-q2",
        tag: "Android · Coroutines runTest",
        prompt: "Why should Android `ViewModel` coroutine tests pair `kotlinx.coroutines.test.runTest` with a `FakeRepository` instead of `Thread.sleep(500)`?",
        correctIndex: 0,
        summary: "`runTest` controls virtual coroutine time deterministically, turning flaky half-second sleeps into instant, repeatable checks.",
        options: [
          { text: "Virtual time runs instantly without flaky wall-clock sleeps", why: "Correct—`TestCoroutineScheduler` advances `delay()` calls deterministically in milliseconds with zero CI race flakiness." },
          { text: "runTest automatically deploys APKs onto physical USB devices", why: "`runTest` executes fast local JVM unit tests with no emulator or physical device required." },
          { text: "Thread.sleep fails compilation inside standard JUnit test files", why: "`Thread.sleep` compiles fine, which is why inexperienced candidates accidentally slow and destabilize suites with it." },
          { text: "Fake repositories disable Kotlin type checks during builds", why: "A `FakeRepository` implements your real Kotlin domain interface with full compile-time type safety." },
        ],
      },
      {
        id: "l15-q3",
        tag: "Red-Green Discipline",
        prompt: "You write a new unit test for a reported bug, run it before editing production code, and it passes immediately. What does that tell you?",
        correctIndex: 2,
        summary: "A regression test that passes while the bug is still present cannot prove your fix works.",
        options: [
          { text: "The production bug fixed itself during test compilation", why: "Compiling tests never alters production behavior; the test simply failed to trigger the defect." },
          { text: "You can commit immediately and skip manual verification", why: "Committing an unverified test leaves the reported production bug alive." },
          { text: "The test missed the bug or asserts tautologically", why: "Correct—tighten the input setup and expected oracle until you observe a genuine Red failure first." },
          { text: "Passing first proves hundred percent branch test coverage", why: "A passing pre-fix test usually indicates the broken branch was not exercised at all." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Fake vs. Mock in Android & Spring", q: `"When testing an Android ViewModel or Spring service during a 60-minute round, why is a 12-line in-memory FakeRepository often faster and safer than stubbing 8 MockK / Mockito calls?"` },
      { title: "Probe 2 · Test Slice Speed", q: `"Why should you run pure JUnit domain tests on every 2-minute AI edit rather than booting @SpringBootTest or an Android emulator each time?"` },
    ],
  },

  // ===================== L16 =====================
  {
    id: "lesson-16",
    num: "16",
    slug: "0016-clean-extension-seams",
    phaseLabel: "Phase 4 · Verification Harnesses",
    title: "Designing Clean Extension Seams (Open/Closed Changes)",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Phase 2 always layers on new product rules (stackable promos, feed filters, tiered retries). Introduce one proportional seam—never a 90-line `if/else` wall or 6-file AI factory soup.",
    sourceHtml: `<a href="https://www.hellointerview.com/practice/ai-coding" target="_blank" rel="noopener">Hello Interview: Phase 2 Feature Extension</a>`,
    conceptHtml: `
      <p>In the <strong>Three-Phase Arc</strong>, Phase 2 (minutes 18–42) deliberately tests how cleanly your code absorbs changing product rules without breaking Phase 1. Candidates fail in two opposite directions: either jamming four new boolean flags into one fragile 90-line <code>if / else if</code> method, or prompting the AI to <em>"make it extensible"</em> and drowning in six files of speculative <code>AbstractRuleStrategyFactoryProvider</code> boilerplate.</p>
      <p>Staff-level design chooses <strong>one minimal, proportional seam</strong> matched to the language: a Kotlin <code>fun interface</code> (SAM lambda seam) or exhaustive <code>sealed interface</code>, a Spring Boot <code>List&lt;DiscountRule&gt;</code> constructor injection, or a Python sequence of pure callables. Every existing Phase 1 rule stays untouched and green while Phase 2 rules drop in as isolated, 10-line pure units.</p>
      <ul>
        <li><strong>Kotlin <code>fun interface</code> (Uniform Behavior):</strong> Ideal when an open set of rules share one signature (<code>fun compute(subtotalCents: Long): Long</code>) and compose cleanly via lambdas in unit tests.</li>
        <li><strong>Kotlin <code>sealed interface</code> (Closed Variant Payloads):</strong> Ideal when a known set of domain states carry distinct fields (e.g., <code>Stackable</code> vs. <code>Exclusive</code> vs. <code>Bogo</code>) so <code>when</code> enforces compile-time exhaustiveness.</li>
        <li><strong>Spring Boot <code>List&lt;Rule&gt;</code> DI:</strong> Constructor-injecting <code>List&lt;DiscountRule&gt;</code> auto-discovers every <code>@Component</code> rule bean with zero edits to the orchestrator service.</li>
        <li><strong>Delete Speculative AI Factories:</strong> If an interface has only one implementation and no Phase 2 variation vector, inline it—complexity must pay rent immediately.</li>
      </ul>`,
    workedDiffHtml: `
      <p>Compare bloated AI factory soup against a crisp, idiomatic Kotlin <code>fun interface</code> + immutable rule spec seam:</p>
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">PricingSeam.kt · AI Factory Bloat vs. Proportional Kotlin Seam</span>
          <span class="badge badge-teal">Open/Closed Seam</span>
        </div>
        <pre><code><span class="tok-cmt">// AI unconstrained "make extensible" output: stringly-typed branching + factory ceremony!</span>
<span class="tok-bad">interface AbstractPromoFactoryProvider { fun createFactory(kind: String): PromoFactory }</span>
<span class="tok-bad">fun applyDiscounts(order: MutableOrder, promoCode: String) {</span>
<span class="tok-bad">  if (promoCode == "VIP") order.total -= 400</span>
<span class="tok-bad">  else if (promoCode == "WELCOME10") order.total -= (order.total * 0.1).toLong() // float drift + mutation!</span>
<span class="tok-bad">}</span>

<span class="tok-cmt">// Production-safe seam: 1 fun interface + pure composition + clamped non-negative math</span>
<span class="tok-good">fun interface DiscountCalc {</span>
<span class="tok-good">  fun compute(subtotalCents: Long): Long</span>
<span class="tok-good">}</span>
<span class="tok-good">data class DiscountRule(val id: String, val stackable: Boolean, val calc: DiscountCalc)</span>

<span class="tok-good">fun bestDiscountCents(subtotalCents: Long, rules: List&lt;DiscountRule&gt;): Long {</span>
<span class="tok-good">  val stackSum = rules.filter { it.stackable }.sumOf { it.calc.compute(subtotalCents).coerceAtLeast(0L) }</span>
<span class="tok-good">  val bestExcl = rules.filterNot { it.stackable }.maxOfOrNull { it.calc.compute(subtotalCents).coerceAtLeast(0L) } ?: 0L</span>
<span class="tok-good">  return maxOf(stackSum, bestExcl).coerceAtMost(subtotalCents)</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Why this wins Phase 2 in 4 minutes:</strong> Adding a new holiday promo in Phase 2 is a single one-line <code>DiscountRule("HOLIDAY", stackable = false) { sub -&gt; sub * 20 / 100 }</code>—zero edits to <code>bestDiscountCents</code>, zero float rounding drift, and zero broken Phase 1 tests.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Kotlin: combine sealed interface mode exhaustiveness with fun interface SAM lambdas
sealed interface StackingPolicy {
    data object Stackable : StackingPolicy
    data object Exclusive : StackingPolicy
}

fun interface PriceRule {
    fun discountCents(subtotalCents: Long): Long
}

data class PromoSpec(val id: String, val policy: StackingPolicy, val rule: PriceRule)

fun evaluateBestDiscount(subtotalCents: Long, promos: List<PromoSpec>): Long {
    var stacked = 0L
    var exclusive = 0L
    for (p in promos) {
        val amt = p.rule.discountCents(subtotalCents).coerceAtLeast(0L)
        when (p.policy) {
            StackingPolicy.Stackable -> stacked += amt
            StackingPolicy.Exclusive -> exclusive = maxOf(exclusive, amt)
        }
    }
    return maxOf(stacked, exclusive).coerceAtMost(subtotalCents)
}`,
      java: `// Java / Spring Boot: List<DiscountRule> constructor DI gives instant Open/Closed extension
public interface DiscountRule {
  boolean stackable();
  long computeCents(long subtotalCents);
}

@Service
public class PricingEngine {
  private final List<DiscountRule> rules;
  public PricingEngine(List<DiscountRule> rules) { this.rules = List.copyOf(rules); }
}`,
      python: `# Python: lightweight frozen dataclass + pure callable (no class hierarchy needed!)
from dataclasses import dataclass
from typing import Callable

@dataclass(frozen=True)
class DiscountRule:
    id: str
    stackable: bool
    compute: Callable[[int], int]

def best_discount(subtotal_cents: int, rules: list[DiscountRule]) -> int:
    stack_sum = sum(max(0, r.compute(subtotal_cents)) for r in rules if r.stackable)
    best_excl = max((max(0, r.compute(subtotal_cents)) for r in rules if not r.stackable), default=0)
    return min(subtotal_cents, max(stack_sum, best_excl))`,
    },
    juniorTrap: `"Either jamming every Phase 2 product rule into one brittle 80-line if/else method, or letting AI generate five AbstractFactory files for two simple discount functions."`,
    midSay: `"I'll isolate each rule behind a small pure function interface so adding Phase 2 promos won't risk breaking our passing Phase 1 tests."`,
    seniorSay: `"I'm introducing one proportional seam—a Kotlin fun interface or Spring List<DiscountRule> injection, with zero speculative factories—so rules compose deterministically and stay independently unit-testable."`,
    labs: [
      {
        id: "l16-lab-1-rule-engine",
        title: "Lab 1: Compose Deterministic Discount Rules (Stackable + Exclusive)",
        badge: "Extension Seam",
        badgeClass: "badge-teal",
        filename: "discounts.js",
        promptHtml: `<p>Implement <code>calculateBestDiscount(subtotalCents, rules)</code> where each rule is <code>{ id, stackable: boolean, compute: (subtotal) =&gt; discountCents }</code>.</p>
          <ul>
            <li>Return the largest total discount achievable by either (a) summing all <code>stackable: true</code> rules OR (b) applying any single <code>stackable: false</code> exclusive rule.</li>
            <li>Cap final discount at <code>subtotalCents</code>. Ignore negative outputs from any buggy rule (clamp rule output at 0).</li>
          </ul>`,
        starterCode: `function calculateBestDiscount(subtotalCents, rules) {
  return 0;
}`,
        exportNames: ["calculateBestDiscount"],
        hints: [
          `Compute <code>stackSum</code> over all stackable rules (clamping each rule output with <code>Math.max(0, r.compute(subtotalCents))</code>).`,
          `Compute <code>bestExclusive</code> as the max clamped output across non-stackable rules, then return <code>Math.min(subtotalCents, Math.max(stackSum, bestExclusive))</code>.`,
        ],
        solutionNote: `Clean rule seam: adding a new holiday promo requires zero edits to <code>calculateBestDiscount</code>.`,
        solutionCode: `function calculateBestDiscount(subtotalCents, rules) {
  let stackSum = 0;
  let bestExclusive = 0;
  for (const r of rules) {
    const d = Math.max(0, r.compute(subtotalCents));
    if (r.stackable) stackSum += d;
    else if (d > bestExclusive) bestExclusive = d;
  }
  return Math.min(subtotalCents, Math.max(stackSum, bestExclusive));
}`,
        tests: [
          { name: "Picks summed stackables when larger than exclusive", run: ({ calculateBestDiscount }, { assertEq }) => assertEq(calculateBestDiscount(1000, [
            { id: "a", stackable: true, compute: () => 200 },
            { id: "b", stackable: true, compute: () => 150 },
            { id: "vip", stackable: false, compute: () => 300 },
          ]), 350) },
          { name: "Picks exclusive when larger than stackables", run: ({ calculateBestDiscount }, { assertEq }) => assertEq(calculateBestDiscount(1000, [
            { id: "a", stackable: true, compute: () => 100 },
            { id: "vip", stackable: false, compute: () => 400 },
          ]), 400) },
          { name: "Caps at subtotal and ignores negative rule output", run: ({ calculateBestDiscount }, { assertEq }) => assertEq(calculateBestDiscount(500, [
            { id: "bug", stackable: true, compute: () => -90 },
            { id: "big", stackable: false, compute: () => 900 },
          ]), 500) },
          { name: "Empty rule list safely returns 0 discount", run: ({ calculateBestDiscount }, { assertEq }) => assertEq(calculateBestDiscount(1200, []), 0) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l16-q1",
        tag: "AI Bloat · YAGNI",
        prompt: "What is the biggest danger when prompting an AI assistant to 'make this design extensible' without explicit scope constraints in a 60-minute interview?",
        correctIndex: 0,
        summary: "Unconstrained extensibility prompts produce speculative factories and deep indirection that waste clock time.",
        options: [
          { text: "It generates bloated abstraction layers nobody asked for", why: "Correct—single-use factories and deep hierarchies obscure domain logic and burn review minutes." },
          { text: "It deletes existing unit tests inside the repo", why: "Over-engineering abstractions is the characteristic failure mode, not test deletion." },
          { text: "It forces the entire project into assembly language", why: "Models stay in your target language; they over-complicate design patterns inside it." },
          { text: "It prevents any future function from taking parameters", why: "The opposite—it multiplies interfaces, wrappers, and parameter plumbing." },
        ],
      },
      {
        id: "l16-q2",
        tag: "Kotlin · Sealed Exhaustiveness",
        prompt: "During Phase 2, your fixed set of checkout outcomes gains a `Requires3DS(challengeUrl)` variant. Why does a Kotlin `sealed interface` outperform raw string status codes?",
        correctIndex: 3,
        summary: "Kotlin's compiler verifies `when` exhaustiveness across all subtypes of a `sealed interface` and smart-casts variant-specific fields.",
        options: [
          { text: "Sealed interfaces serialize faster than primitive integer bytes", why: "Compile-time safety and typed payloads—not raw byte speed—are why sealed hierarchies win." },
          { text: "Raw status strings cannot appear inside JSON payloads", why: "JSON uses strings constantly; map JSON strings to a `sealed interface` at the boundary." },
          { text: "Kotlin deletes unused database tables automatically at runtime", why: "`sealed interface` is a Kotlin type-system construct unrelated to SQL schema DDL." },
          { text: "Exhaustive when blocks catch missing branches at compile-time", why: "Correct—every Android screen or handler switching on the outcome fails to compile until `Requires3DS` is handled." },
        ],
      },
      {
        id: "l16-q3",
        tag: "Spring Boot · Open/Closed DI",
        prompt: "How does constructor-injecting `List<DiscountRule>` into a Spring Boot `PricingService` accelerate a Phase 2 feature extension?",
        correctIndex: 1,
        summary: "Spring automatically collects every `@Component` implementing `DiscountRule`, letting new rules plug in without modifying existing tested code.",
        options: [
          { text: "Spring compiles every rule into one database trigger", why: "Dependency injection wires JVM beans in memory; it never generates SQL triggers." },
          { text: "New rule beans plug in without editing PricingService", why: "Correct—adding a `@Component` class extends behavior cleanly while preserving existing rule tests." },
          { text: "List injection disables runtime exceptions inside rule beans", why: "Exceptions propagate normally; isolate or validate rule outputs explicitly." },
          { text: "Spring caches discount totals forever across all tenants", why: "Bean lists hold rule strategies, not memoized per-tenant calculation results." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · sealed interface vs. fun interface", q: `"In Kotlin, how do you decide in 10 seconds whether a Phase 2 extension point should be a sealed interface or a fun interface?"` },
      { title: "Probe 2 · Rule Ordering Determinism", q: `"When Spring injects List<DiscountRule> and order matters (e.g., percentage discount before flat voucher), how do you guarantee deterministic execution order?"` },
    ],
  },

  // ===================== L17 =====================
  {
    id: "lesson-17",
    num: "17",
    slug: "0017-property-based-invariant-fuzzing",
    phaseLabel: "Phase 4 · Verification Harnesses",
    title: "Property-Based Thinking & Invariant Fuzzing",
    levelLabel: "Senior L5 Focus",
    lead: "Instead of inventing 4 examples by hand, assert universal mathematical laws across 300 deterministic seeded inputs in 15 lines of stdlib code—your secret weapon for Senior ledger, sync, and interval audits.",
    sourceHtml: `<a href="../capstone/ledgerflow.html">Used inside LedgerFlow Python &amp; JVM Eval Harnesses</a>`,
    stageGateNote: `Stage Gate: Complete Milestone 1 of <a href='../capstone/ledgerflow.html'>LedgerFlow Capstone</a> before starting Phase 5!`,
    conceptHtml: `
      <p>Hand-written example tests only catch edge cases you consciously thought to type. When AI generates a non-trivial state machine—an interval coalescer, an Android offline-first Room sync queue reducer, a sliding-window rate limiter, or a multi-account payment ledger—bugs hide in <em>multi-step combinations</em> like duplicate out-of-order timestamps, rejected overdraft retries, or touching half-open boundaries.</p>
      <p><strong>Property-based invariant fuzzing</strong> upgrades verification from checking five single outputs to asserting <strong>universal domain laws</strong> across hundreds of generated sequences. Crucially, you need <strong>zero external libraries</strong> inside a locked CoderPad or Android JUnit suite: initialize a standard-library PRNG with a <strong>fixed seed</strong> (<code>kotlin.random.Random(42)</code>, <code>new Random(42)</code>, <code>random.Random(42)</code>) so every run executes in &lt;20ms and reproduces any failure identically on every machine.</p>
      <ul>
        <li><strong>Conservation Law (Ledgers &amp; Balances):</strong> Double-entry journal lines sum to zero (<code>sumOf { it.deltaCents } == 0L</code>) and aggregate money across all accounts never changes across internal transfers or failed overdrafts.</li>
        <li><strong>Idempotency Law (Offline Sync, Mergers, Reducers):</strong> Applying an operation twice equals applying it once (<code>f(f(x)) == f(x)</code>), proving duplicate Room sync replays or webhook retries never drift state.</li>
        <li><strong>Structural &amp; Ordering Invariants:</strong> Merged half-open windows are strictly valid (<code>start &lt; end</code>), strictly sorted and disjoint (<code>prev.end &lt; curr.start</code>), and cover the exact same points as raw input.</li>
        <li><strong>Reference Oracle (Differential Check):</strong> Verify an optimized <code>O(n log n)</code> algorithm against a tiny, obviously right 8-line brute-force oracle on 200 small seeded cases.</li>
      </ul>`,
    workedDiffHtml: `
      <p>Inspect how a 14-line seeded Kotlin invariant fuzz test catches subtle ledger &amp; retry bugs while remaining 100% deterministic in CI:</p>
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">LedgerPropertyTest.kt · Unseeded Smoke Check vs. Seeded Conservation Fuzz</span>
          <span class="badge badge-plum">Senior L5 Signal</span>
        </div>
        <pre><code><span class="tok-cmt">// Weak AI fuzz test: unseeded Random flakes non-reproducibly; weak assertion misses lost money!</span>
<span class="tok-bad">@Test fun randomTransfersDoNotCrash() {</span>
<span class="tok-bad">  repeat(100) {</span>
<span class="tok-bad">    val amt = Random.nextLong(1, 5000) // Unseeded! Cannot reproduce failures locally!</span>
<span class="tok-bad">    val res = ledger.transfer("A", "B", amt)</span>
<span class="tok-bad">    assertNotNull(res)                 // Checks non-null, ignores money creation/destruction!</span>
<span class="tok-bad">  }</span>
<span class="tok-bad">}</span>

<span class="tok-cmt">// Staff-bar invariant harness: fixed Random(42) + double-entry conservation + idempotency</span>
<span class="tok-good">@Test fun preservesMoneyConservationAndIdempotencyAcrossSeededTransfers() {</span>
<span class="tok-good">  val rng = kotlin.random.Random(seed = 42)</span>
<span class="tok-good">  val ids = listOf("A", "B", "C", "D")</span>
<span class="tok-good">  val ledger = InMemoryLedger(initialBalances = ids.associateWith { 5_000L })</span>
<span class="tok-good">  val initialTotal = ledger.totalSystemCents()</span>
<span class="tok-good">  repeat(300) { step -&gt;</span>
<span class="tok-good">    val from = ids[rng.nextInt(ids.size)]</span>
<span class="tok-good">    val to = ids[rng.nextInt(ids.size)]</span>
<span class="tok-good">    val amt = rng.nextLong(1L, 8_000L)</span>
<span class="tok-good">    val first = ledger.transfer(key = "k-$step", from = from, to = to, cents = amt)</span>
<span class="tok-good">    val replay = ledger.transfer(key = "k-$step", from = from, to = to, cents = amt)</span>
<span class="tok-good">    assertEquals(first.ok, replay.ok)                       // Law 1: idempotency f(f(x)) == f(x)</span>
<span class="tok-good">    assertEquals(initialTotal, ledger.totalSystemCents())   // Law 2: total money conservation</span>
<span class="tok-good">    assertEquals(0L, ledger.entries().sumOf { it.delta })   // Law 3: double-entry zero-sum</span>
<span class="tok-good">    assertTrue(ids.all { ledger.balanceOf(it) &gt;= 0L })      // Law 4: non-negative wallet floor</span>
<span class="tok-good">  }</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>High-leverage ROI:</strong> In 20 lines of pure standard-library Kotlin, you test self-transfers (<code>from == to</code>), overdraft rejections (<code>amt &gt; 5_000L</code>), duplicate idempotency replays, and double-entry accounting conservation simultaneously.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Kotlin (Stdlib only): deterministic seeded fuzzing for conservation & idempotency
@Test
fun intervalMergerObeysDisjointSortingAndIdempotency() {
    val rng = kotlin.random.Random(seed = 42)
    repeat(250) {
        val raw = List(rng.nextInt(0, 15)) {
            val s = rng.nextInt(0, 40)
            s to (s + rng.nextInt(1, 10))
        }
        val once = mergeWindows(raw)
        val twice = mergeWindows(once)
        assertEquals(once, twice) // idempotency: f(f(x)) == f(x)
        assertTrue(once.zipWithNext().all { (a, b) -> a.second < b.first })
    }
}`,
      java: `// Java / JUnit 5: deterministic Random(42) conservation check across 500 transfers
@Test
void conservesTotalBalanceAcrossSeededRandomTransfers() {
  var rng = new Random(42L);
  long before = ledger.totalSystemBalanceCents();
  runRandomTransfers(ledger, 500, rng);
  assertEquals(before, ledger.totalSystemBalanceCents());
  assertEquals(0L, ledger.allEntries().stream().mapToLong(Entry::deltaCents).sum());
}`,
      python: `# Python (Stdlib only): seeded invariant + brute-force point-coverage oracle
import random

def test_merge_intervals_properties():
    rng = random.Random(42)
    for _ in range(250):
        raw = [(s := rng.randint(0, 25), s + rng.randint(1, 8)) for _ in range(rng.randint(0, 12))]
        merged = merge_intervals(raw)
        assert merge_intervals(merged) == merged  # idempotency f(f(x)) == f(x)
        assert all(a[1] < b[0] for a, b in zip(merged, merged[1:]))  # strictly disjoint
        covered_raw = {pt for s, e in raw for pt in range(s, e)}
        covered_out = {pt for s, e in merged for pt in range(s, e)}
        assert covered_raw == covered_out  # exact point-coverage equivalence!`,
    },
    juniorTrap: `"Writing three happy-path example tests for a complex sync reducer or ledger, or calling unseeded Random.nextInt() in a test that flakes non-reproducibly on CI."`,
    midSay: `"Alongside my boundary unit tests, I'll add a fixed-seed Random(42) loop to verify idempotency and strict non-overlap across 200 generated inputs."`,
    seniorSay: `"Hand-written examples only test failure modes I anticipated. A 15-line stdlib fuzz loop with Random(42) checks double-entry conservation, idempotency f(f(x)) == f(x), and equivalence against a tiny brute-force oracle while staying 100% deterministic."`,
    labs: [
      {
        id: "l17-lab-1-invariant-checker",
        title: "Lab 1: Build an Interval Merger Invariant Verifier",
        badge: "Property Testing",
        badgeClass: "badge-plum",
        filename: "invariants.js",
        promptHtml: `<p>Implement <code>verifyMergedInvariants(merged)</code> returning <code>{ valid: boolean, reason: string|null }</code> checking that an output array of <code>{ start, end }</code> windows satisfies:</p>
          <ul>
            <li>Every element has finite <code>start &lt; end</code> (else reason <code>"invalid_interval"</code>).</li>
            <li>Every adjacent pair is <strong>strictly disjoint and sorted</strong>: <code>prev.end &lt; curr.start</code> (else reason <code>"overlap_or_unsorted"</code>).</li>
          </ul>`,
        starterCode: `function verifyMergedInvariants(merged) {
  return { valid: true, reason: null };
}`,
        exportNames: ["verifyMergedInvariants"],
        hints: [
          `Loop once from <code>0</code> to <code>merged.length - 1</code>: validate current interval first, then compare with <code>merged[i - 1]</code>.`,
          `Notice strict <code>prev.end &lt; curr.start</code> rejects touching unmerged windows like <code>[1,3],[3,5]</code>!`,
        ],
        solutionNote: `This exact invariant validator powers randomized evaluation harnesses for scheduling and ledger windows.`,
        solutionCode: `function verifyMergedInvariants(merged) {
  if (!Array.isArray(merged)) {
    return { valid: false, reason: "invalid_interval" };
  }
  for (let i = 0; i < merged.length; i++) {
    const s = merged[i];
    if (!s || !Number.isFinite(s.start) || !Number.isFinite(s.end) || s.end <= s.start) {
      return { valid: false, reason: "invalid_interval" };
    }
    if (i > 0 && merged[i - 1].end >= s.start) {
      return { valid: false, reason: "overlap_or_unsorted" };
    }
  }
  return { valid: true, reason: null };
}`,
        tests: [
          { name: "Accepts sorted strictly disjoint windows", run: ({ verifyMergedInvariants }, { assertEq }) => assertEq(verifyMergedInvariants([{ start: 1, end: 3 }, { start: 5, end: 7 }]), { valid: true, reason: null }) },
          { name: "Accepts empty merged array cleanly", run: ({ verifyMergedInvariants }, { assertEq }) => assertEq(verifyMergedInvariants([]), { valid: true, reason: null }) },
          { name: "Rejects unmerged touching windows", run: ({ verifyMergedInvariants }, { assertEq }) => assertEq(verifyMergedInvariants([{ start: 1, end: 3 }, { start: 3, end: 5 }]), { valid: false, reason: "overlap_or_unsorted" }) },
          { name: "Rejects unsorted windows", run: ({ verifyMergedInvariants }, { assertEq }) => assertEq(verifyMergedInvariants([{ start: 5, end: 7 }, { start: 1, end: 2 }]), { valid: false, reason: "overlap_or_unsorted" }) },
          { name: "Rejects zero-length or reversed intervals", run: ({ verifyMergedInvariants }, { assertEq }) => assertEq(verifyMergedInvariants([{ start: 4, end: 4 }]), { valid: false, reason: "invalid_interval" }) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l17-q1",
        tag: "Fuzzing · Deterministic Seed",
        prompt: "Why must a randomized property test always initialize its PRNG with a fixed seed (such as `Random(42)`) inside an automated CI test suite?",
        correctIndex: 3,
        summary: "Fixed seeds make randomized exploration 100% deterministic and reproducible across local machines and CI.",
        options: [
          { text: "Random numbers break compilers unless initialized with forty two", why: "Any seed compiles and runs; `42` is simply a conventional deterministic constant." },
          { text: "Fixed seeds magically double raw CPU execution test speed", why: "Seed selection has zero impact on PRNG throughput." },
          { text: "Unseeded generators always output only negative integers every run", why: "Unseeded PRNGs produce full distributions, but vary unpredictably on every run." },
          { text: "Any discovered bug stays deterministic and reproducible in CI", why: "Correct—every developer can replay the exact failing input sequence immediately while debugging." },
        ],
      },
      {
        id: "l17-q2",
        tag: "Ledger · Conservation Invariant",
        prompt: "In a double-entry payment ledger fuzz test running 500 random transfers and overdraft rejections, which global invariant must hold after every step?",
        correctIndex: 1,
        summary: "Every valid double-entry journal posts equal and opposite debit/credit deltas (`sum(deltas) == 0`), conserving total money.",
        options: [
          { text: "Every wallet balance stays equal after valid transfers", why: "Individual account balances move up and down as funds transfer between wallets." },
          { text: "Signed transfer deltas sum to zero across accounts", why: "Correct—every `-X` debit pairs atomically with a `+X` credit, guaranteeing zero money creation or loss." },
          { text: "Failed overdraft checks still debit the sender account", why: "Rejected overdrafts must leave balances and committed ledger entries completely unchanged." },
          { text: "Total system money doubles after each retry attempt", why: "Idempotent retries must keep total money invariant, never multiplying balances." },
        ],
      },
      {
        id: "l17-q3",
        tag: "Sync & Mergers · Idempotency Law",
        prompt: "An Android offline-first Room sync reducer coalesces out-of-order edits via `reduce(state)`. Which property proves duplicate sync replays cannot drift local state?",
        correctIndex: 2,
        summary: "Functional idempotency `f(f(x)) == f(x)` guarantees re-running the reducer on already-reduced state is a pure no-op.",
        options: [
          { text: "Applying reduce reverses the original input list order", why: "Reversing twice returns the original unreduced list rather than a stable canonical state." },
          { text: "Applying reduce doubles the row count every cycle", why: "Growing rows on replay indicates a missing deduplication invariant." },
          { text: "Running reduce twice equals running reduce once exactly", why: "Correct—`reduce(reduce(x)) == reduce(x)` proves repeated sync passes converge cleanly without drift." },
          { text: "Running reduce deletes every uncommitted local Room row", why: "Wiping unsynced local edits loses user data rather than preserving idempotent convergence." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Differential Brute-Force Oracle", q: `"When testing a fast O(n log n) interval scheduler in an interview, how can an 8-line brute-force set-of-integers check verify 200 random inputs in 10 milliseconds?"` },
      { title: "Probe 2 · Ledger Conservation + Fees", q: `"If Phase 2 adds a 1.5% platform fee to transfers, how do you model the platform fee account so the double-entry sum(deltas) == 0 invariant still holds with zero exceptions?"` },
    ],
  },
];
