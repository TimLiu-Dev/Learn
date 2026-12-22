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
    lead: "Build a 60-second reflex for catching empty arrays, falsy zeroes, duplicate entries, null fields, and off-by-one loops in every AI diff.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Universal 8-Point Audit Checklist</a>`,
    conceptHtml: `
      <p>LLMs optimize for the <strong>happy path</strong>. Before running code, mentally throw these 6 hostile inputs at every function:</p>
      <ul>
        <li><code>[]</code> / empty string / whitespace-only string</li>
        <li>Single element (off-by-one loops often break at <code>len === 1</code>)</li>
        <li>Falsy valid values: <code>0</code>, <code>""</code>, <code>false</code> (never use <code>if (!val)</code> when <code>0</code> is valid!)</li>
        <li>Exact boundary: <code>&lt;</code> vs <code>&lt;=</code>, index <code>0</code>, index <code>n - 1</code></li>
        <li>Duplicate IDs / case variance</li>
        <li><code>null</code> / <code>undefined</code> / <code>NaN</code> / <code>Infinity</code></li>
      </ul>`,
    langTabs: {
      java: `// Bad: optional.get() crashes on empty! Good: explicit domain error or fallback
Order order = orderRepo.findById(id)
    .orElseThrow(() -> new OrderNotFoundException(id));`,
      kotlin: `// Bad: dto.email!! crashes on missing JSON field. Good: validate at boundary
val email = dto.email?.trim()?.takeIf { it.isNotEmpty() }
    ?: return Result.failure(IllegalArgumentException("email required"))`,
      python: `# Bad: if not discount: (treats 0% discount as missing!)
# Good: check explicitly against None
if discount is None:
    discount = default_discount`,
    },
    midSay: `"Let me check zero, empty, and exact boundary values before moving on."`,
    seniorSay: `"I see a falsy-zero bug and an off-by-one slice boundary in the AI diff—I'll tighten validation at the trust boundary so downstream helpers stay clean."`,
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
        tag: "Falsy Trap",
        prompt: "What happens when a Python caller passes `retries=0` into this AI-generated helper?",
        code: `def fetch_user(user_id, retries=None):
    retries = retries or 3
    return run_with_retries(user_id, retries)`,
        correctIndex: 1,
        summary: "`or` checks truthiness instead of identity against `None`.",
        options: [
          { text: "Zero retries executes once with no extra attempts", why: "False—0 is falsy in Python, so `0 or 3` silently evaluates to 3." },
          { text: "Zero is falsy so it silently uses three", why: "Always write `if retries is None: retries = 3` whenever zero is a valid input." },
          { text: "Python throws a TypeError comparing zero with None", why: "The `or` operator never raises a TypeError here; it silently falls back." },
          { text: "The function loops forever inside the retry check", why: "It runs with 3 retries instead of 0—wrong semantics, not an infinite loop." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Fail Fast", q: `"Why is silently converting page=0 to page=1 often worse than throwing a 400 validation error?"` },
      { title: "Probe 2 · Null Safety", q: `"How do Kotlin's nullable types help eliminate a whole category of these bugs at compile time?"` },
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
    lead: "In-place sorts, shared mutable default lists in Python, mutated `StateFlow` lists in Android, and late-binding loop closures silently corrupt production state.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Audit Sheet: Mutation Traps</a>`,
    conceptHtml: `
      <p>The top 3 hidden aliasing bugs across your languages:</p>
      <ul>
        <li><strong>Python:</strong> <code>def add(x, out=[]):</code> shares ONE list across every call forever!</li>
        <li><strong>Android / Compose:</strong> Mutating the same <code>MutableList</code> inside <code>MutableStateFlow</code> keeps reference equality—Compose skips recomposition!</li>
        <li><strong>Java / JS:</strong> Calling <code>Collections.sort(callerList)</code> or <code>arr.sort()</code> mutates caller-owned state silently.</li>
      </ul>`,
    langTabs: {
      java: `// Safe defensive copy on return & input
public List<String> getTags() {
  return List.copyOf(this.tags); // immutable snapshot
}`,
      kotlin: `// Android StateFlow: ALWAYS emit a new immutable list copy!
_state.update { current ->
  current.copy(items = current.items + newItem) // NOT mutableList.add()!
}`,
      python: `# Bug: def record(event, buf=[]): ...
# Fix: initialize inside function body
def record(event, buf=None):
    if buf is None:
        buf = []
    buf.append(event)
    return buf`,
    },
    midSay: `"I'll copy the list/object before modifying it so callers don't get surprised."`,
    seniorSay: `"In Compose, mutating a list inside StateFlow skips recomposition because equals stays true; in Python, mutable defaults leak state across requests. Immutability at state boundaries kills both."`,
    labs: [
      {
        id: "l12-lab-1-immutable-cart",
        title: "Lab 1: Fix Shared-Reference Cart Corruption",
        badge: "Aliasing Audit",
        badgeClass: "badge-rust",
        filename: "cart.js",
        promptHtml: `<p>Fix <code>addItemImmutable(cart, item)</code> so adding an item (or incrementing qty for an existing <code>item.sku</code>) returns a <strong>completely independent snapshot</strong> without mutating <code>cart</code>, <code>cart.items</code>, or any existing item object inside <code>cart.items</code>.</p>`,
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
          `Use <code>.map((i) =&gt; i.sku === item.sku ? { ...i, qty: i.qty + item.qty } : { ...i })</code> when updating.`,
        ],
        solutionNote: `Clean structural sharing / copying prevents both cross-request leaks (Python default bug) and skipped UI updates (Android StateFlow bug).`,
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
        ],
      },
    ],
    quizzes: [
      {
        id: "l12-q1",
        tag: "Python Trap",
        prompt: "What does this Python snippet print on the second call?",
        code: `def add_tag(tag, tags=[]):
    tags.append(tag)
    return tags

add_tag("java")
print(add_tag("kotlin"))`,
        correctIndex: 2,
        summary: "Default parameter objects are evaluated once at function definition time.",
        options: [
          { text: "Prints only kotlin inside a brand new list", why: "False—Python does not create a fresh list on every call." },
          { text: "Raises a ValueError for mutating a default list", why: "Python permits mutating default objects silently with no warning or error." },
          { text: "Prints both java and kotlin in same list", why: "Both calls mutate the exact same list created when `def` ran." },
          { text: "Prints an empty list because return drops values", why: "`tags` is returned directly with both appended elements." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Compose Recomposition", q: `"Why does calling list.add() inside a MutableStateFlow fail to update a Jetpack Compose LazyColumn?"` },
      { title: "Probe 2 · Closure Capture", q: `"What happens in Python when 3 lambdas created in a for-loop all reference the loop variable i?"` },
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
    lead: "The #1 Senior backend & mobile differentiator. Catch check-then-act races, double-charging retries, `@Transactional` traps, and swallowed coroutine cancellations.",
    sourceHtml: `<a href="../capstone/ledgerflow.html">Applied directly in LedgerFlow Capstone</a>`,
    conceptHtml: `
      <p><strong>Check-then-act</strong> looks completely safe in single-threaded tests and explodes under 2 concurrent requests:</p>
      <ul>
        <li><strong>Double-charge / lost update:</strong> <code>if (balance &gt;= amt) balance -= amt</code> without an atomic DB update or <code>@Version</code> lock loses money under concurrency.</li>
        <li><strong>Idempotency Keys:</strong> Store <code>(tenantId, idempotencyKey)</code> with a unique DB constraint; return the cached result on duplicate retries!</li>
        <li><strong>Spring Boot trap:</strong> Calling a <code>@Transactional</code> method from <em>another method in the same class</em> bypasses the Spring proxy—no transaction starts!</li>
        <li><strong>Kotlin Coroutines trap:</strong> Catching generic <code>Exception</code> inside <code>suspend</code> code swallows <code>CancellationException</code> and breaks structured concurrency.</li>
      </ul>`,
    langTabs: {
      java: `// Atomic conditional SQL update beats read-modify-write in Spring Boot!
@Modifying
@Query("UPDATE Account a SET a.balanceCents = a.balanceCents - :amt " +
       "WHERE a.id = :id AND a.balanceCents >= :amt")
int tryDebit(@Param("id") String id, @Param("amt") long amt); // returns 0 if insufficient!`,
      kotlin: `// Android Coroutines: ALWAYS rethrow CancellationException!
try {
  val data = api.fetch()
  _state.update { it.copy(data = data) }
} catch (e: CancellationException) {
  throw e // preserve structured cancellation!
} catch (e: IOException) {
  _state.update { it.copy(error = e.message) }
}`,
      python: `# Atomic idempotency guard pattern (single critical section / unique DB constraint)
def charge_once(ledger, key, amount_cents):
    if key in ledger["seen"]:
        return ledger["seen"][key]
    res = {"status": "charged", "amount_cents": amount_cents}
    ledger["seen"][key] = res
    return res`,
    },
    midSay: `"I'll add an idempotency key so duplicate network retries return the original charge response."`,
    seniorSay: `"Check-then-act fails under concurrency. We need an atomic unique constraint on (tenant, idempotencyKey) or conditional SQL UPDATE, and in Kotlin we must rethrow CancellationException so retries don't leak coroutines."`,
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
          `Build a composite key safely: <code>\`\${tenantId}::\${idempotencyKey}\`</code> (or nested Maps so weird chars like <code>"::"</code> can't collide!).`,
          `Nested <code>Map&lt;tenantId, Map&lt;key, { amountCents, result }&gt;&gt;</code> prevents delimiter collision completely!`,
        ],
        solutionNote: `This exact pattern—tenant-scoped idempotency + payload-hash conflict check—is the core of Stripe/Coinbase/LedgerFlow interviews.`,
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
          { name: "Insufficient funds does not reduce balance", run: ({ createChargeProcessor }, { assertEq }) => {
            const p = createChargeProcessor();
            const r = p.charge({ tenantId: "t1", idempotencyKey: "big", amountCents: 50000 });
            assertEq(r.ok, false);
            assertEq(p.getBalance("t1"), 10000);
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l13-q1",
        tag: "Spring @Transactional",
        prompt: "In Spring Boot, `placeOrder()` calls `this.debitWallet()`, which is annotated `@Transactional`. What happens when an exception fires after the debit?",
        correctIndex: 0,
        summary: "Self-invocation bypasses Spring's AOP proxy entirely.",
        options: [
          { text: "Proxy is bypassed so no new transaction starts", why: "Calls via `this.` never pass through Spring's proxy wrapper; extract to a separate bean or put `@Transactional` on the outer method." },
          { text: "Spring rolls back every table across all databases", why: "Without a running transaction proxy, rollback rules never activate." },
          { text: "Hibernate automatically upgrades the call to serializable isolation", why: "Spring never silently escalates database isolation on self-invocation." },
          { text: "The JVM refuses to compile the same class", why: "It compiles cleanly with zero errors, which makes it a notorious silent production bug." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Distributed Race", q: `"In production with 4 Spring Boot pods, why does an in-memory Map fail for idempotency?"` },
      { title: "Probe 2 · Optimistic vs Pessimistic", q: `"When do you pick @Version optimistic locking versus SELECT ... FOR UPDATE?"` },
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
    lead: "AI assistants optimize for making the endpoint work—frequently skipping tenant scoping, parameterized queries, signature verification, and safe redirects.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Audit Sheet: Security Traps</a>`,
    conceptHtml: `
      <ul>
        <li><strong>IDOR (Insecure Direct Object Reference):</strong> Fetching <code>findById(orderId)</code> without checking <code>AND tenantId = :callerTenant</code>!</li>
        <li><strong>SQL / Command Injection:</strong> String-concatenated JPQL/SQL queries instead of bound parameters.</li>
        <li><strong>Webhook Spoofing:</strong> Accepting payloads without HMAC-SHA256 + constant-time compare (<code>MessageDigest.isEqual</code> / <code>hmac.compare_digest</code>).</li>
        <li><strong>Secret / PII Leakage:</strong> Logging raw auth tokens, API keys, or returning JPA entities with <code>passwordHash</code>.</li>
      </ul>`,
    langTabs: {
      java: `// Bad IDOR: orderRepo.findById(orderId)
// Good: enforce tenant ownership inside the query itself!
Order order = orderRepo.findByIdAndTenantId(orderId, principal.tenantId())
    .orElseThrow(() -> new NotFoundException("Order not found"));`,
      kotlin: `// Android: never log bearer tokens or sensitive PII in release builds
// Store tokens in EncryptedSharedPreferences / Keystore, not plain prefs`,
      python: `# Always use constant-time compare for HMAC webhook signatures!
import hmac
def verify_sig(secret: bytes, payload: bytes, header_sig: str) -> bool:
    expected = hmac.new(secret, payload, "sha256").hexdigest()
    return hmac.compare_digest(expected, header_sig)`,
    },
    midSay: `"I'll scope the lookup by tenantId and use constant-time comparison for webhook signatures."`,
    seniorSay: `"I'm enforcing tenant isolation in the query layer so IDOR is impossible even if a caller forgets an if-check, and using constant-time HMAC verification to block timing side channels."`,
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
            <li><code>constantTimeEqual(a, b)</code> — returns <code>true</code> only if strings <code>a</code> and <code>b</code> are equal, comparing every byte position via XOR accumulation without early exit on character mismatch.</li>
          </ul>`,
        starterCode: `function getOrderAuthorized(orders, callerTenantId, orderId) {
  return orders.find((o) => o.id === orderId) || null;
}

function constantTimeEqual(a, b) {
  return a === b;
}`,
        exportNames: ["getOrderAuthorized", "constantTimeEqual"],
        hints: [
          `Filter by both <code>o.id === orderId &amp;&amp; o.tenantId === callerTenantId</code> (or check tenant after finding and return <code>null</code>).`,
          `In <code>constantTimeEqual</code>: if lengths differ return <code>false</code>; otherwise accumulate <code>diff |= a.charCodeAt(i) ^ b.charCodeAt(i)</code> across all indices and return <code>diff === 0</code>.`,
        ],
        solutionNote: `Returning <code>null</code> (mapped to 404, not 403) also prevents attackers from enumerating valid order IDs belonging to other tenants.`,
        solutionCode: `function getOrderAuthorized(orders, callerTenantId, orderId) {
  if (!callerTenantId || !orderId) return null;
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
          { name: "constantTimeEqual matches identically and rejects differences", run: ({ constantTimeEqual }, { assertEq }) => {
            assertEq(constantTimeEqual("abc123", "abc123"), true);
            assertEq(constantTimeEqual("abc123", "abc124"), false);
            assertEq(constantTimeEqual("abc", "abcd"), false);
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l14-q1",
        tag: "Security · IDOR",
        prompt: "Which Spring Data endpoint prevents cross-tenant data leakage even when an attacker guesses a valid UUID?",
        correctIndex: 2,
        summary: "Always enforce caller tenant ownership inside the data query.",
        options: [
          { text: "Switch primary keys from integers to random strings", why: "Obscurity alone is not authorization; leaked IDs in logs still expose other tenants." },
          { text: "Hide the delete button inside the Android screen", why: "Attackers call the backend REST API directly and bypass client UI checks completely." },
          { text: "Scope query by both orderId and authenticated tenantId", why: "Makes unauthorized cross-tenant reads impossible at the repository trust boundary." },
          { text: "Log the caller email after returning the record", why: "Detection is useful, but logging does not block the unauthorized data exposure." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Webhook Replay", q: `"HMAC proves a webhook wasn't tampered with—what stops an attacker from replaying a valid old webhook?"` },
      { title: "Probe 2 · DTO Safety", q: `"Why is returning a JPA @Entity directly from a Spring @RestController both a security and runtime risk?"` },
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
    lead: "Tests are your contract with the AI. Write minimal failing assertions before refactoring—and audit AI-written tests for tautologies that always pass!",
    sourceHtml: `<a href="https://www.reddit.com/r/cscareerquestions/" target="_blank" rel="noopener">Community Consensus: TDD in AI Interviews</a>`,
    conceptHtml: `
      <p>The subtle trap: asking AI to write <em>both</em> the implementation and the tests often produces <strong>tautological tests</strong> that mirror the bug inside the implementation! Always verify a test fails for the right reason first.</p>`,
    langTabs: {
      java: `@Test
void rejectsOverlappingBookingButAllowsAdjacent() {
  var existing = List.of(new Slot(9, 10));
  assertTrue(service.findConflicts(existing, new Slot(10, 12)).isEmpty());
  assertEquals(1, service.findConflicts(existing, new Slot(9, 11)).size());
}`,
      kotlin: `@Test
fun emitsErrorStateOnNetworkFailure() = runTest {
  val vm = FeedViewModel(FakeRepo(Result.failure(IOException("offline"))))
  assertIs<FeedUiState.Error>(vm.ui.value)
}`,
      python: `def test_tautology_antipattern():
    # BAD: mirrors implementation math!
    # assert discount(100) == 100 * 0.9
    # GOOD: hardcode independent expected value
    assert discount(100) == 90`,
    },
    midSay: `"I'll write two edge-case unit tests first, confirm they fail, then ask AI to implement the minimal change."`,
    seniorSay: `"I never trust AI-generated tests until I see them fail for the right reason—otherwise a mirrored bug gives a false green checkmark."`,
    labs: [
      {
        id: "l15-lab-1-dedupe-window",
        title: "Lab 1: Write Characterization Fix for Out-of-Order Event Dedup",
        badge: "Verification",
        badgeClass: "badge-sage",
        filename: "dedupe.js",
        promptHtml: `<p>Implement <code>dedupeLatestByKey(events)</code>: given <code>{ id, version, value }</code> entries possibly arriving out of order, keep the record with the <strong>highest <code>version</code></strong> per <code>id</code> (on tie, keep the later entry in the input array). Return sorted ascending by <code>id</code>.</p>`,
        starterCode: `function dedupeLatestByKey(events) {
  const seen = new Set();
  return events.filter((e) => !seen.has(e.id) && seen.add(e.id));
}`,
        exportNames: ["dedupeLatestByKey"],
        hints: [
          `Use a <code>Map&lt;id, event&gt;</code>; replace when <code>!map.has(e.id) || e.version &gt;= map.get(e.id).version</code>.`,
          `Sort the resulting values with <code>String(a.id).localeCompare(String(b.id))</code> or <code>a.id &lt; b.id ? -1 : a.id &gt; b.id ? 1 : 0</code>.`,
        ],
        solutionNote: `Notice <code>&gt;=</code> cleanly handles equal-version tie-breaking by keeping the latest arrived event.`,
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
        ],
      },
    ],
    quizzes: [
      {
        id: "l15-q1",
        tag: "Test Quality",
        prompt: "Why is asking an AI to write both `calcTax()` and `test_calc_tax()` in one prompt risky?",
        correctIndex: 1,
        summary: "AI tests often mirror the exact formula bug instead of verifying independent truth.",
        options: [
          { text: "Unit tests execute slower when written by language models", why: "Runtime speed is unchanged; logical independence of expected values is the defect." },
          { text: "Generated tests may mirror the bug and pass falsely", why: "Independent, hand-computed expected values break tautologies and prove real correctness." },
          { text: "JUnit rejects test files containing any generated helper functions", why: "Test runners have no awareness of who typed the code." },
          { text: "Automated tests always hide syntax errors from the compiler", why: "Compilers still catch syntax errors; semantic tautologies are what slip through." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Red-Green", q: `"Why do strong engineers love watching a new unit test fail BEFORE fixing the bug?"` },
      { title: "Probe 2 · Spring Slice", q: `"When do you use a pure JUnit test vs. @DataJpaTest vs. @SpringBootTest in a timed interview?"` },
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
    lead: "Phase 2 always piles on new rules (discounts, filters, permissions). Use small strategy/registry seams instead of fragile nested `if/else` walls.",
    sourceHtml: `<a href="https://www.hellointerview.com/practice/ai-coding" target="_blank" rel="noopener">Hello Interview: Phase 2 Feature Extension</a>`,
    conceptHtml: `
      <p>Keep abstractions proportional to the problem (no 8-layer factory soup!). A single <code>Map&lt;type, handler&gt;</code> or Java functional interface lets Phase 2 &amp; Phase 3 rules plug in cleanly with zero regression to Phase 1.</p>`,
    langTabs: {
      java: `// One crisp Strategy interface beats a 90-line if/else discount chain
@FunctionalInterface
public interface DiscountRule {
  long discountCents(OrderCtx ctx);
}`,
      kotlin: `// Kotlin cleanly composes predicate/rule lambdas without boilerplate classes
typealias FilterRule = (Item) -> Boolean
fun List<Item>.applyAll(rules: List<FilterRule>) = filter { item -> rules.all { it(item) } }`,
      python: `# Simple composable rule pipeline in Python
def apply_filters(items, rules):
    return [item for item in items if all(rule(item) for rule in rules)]`,
    },
    midSay: `"I'll keep each rule as a small pure function so adding a new promo rule in Phase 3 won't risk breaking Phase 1."`,
    seniorSay: `"I'm introducing one minimal strategy seam—no speculative factories—so rules compose cleanly, stay unit-testable, and match open/closed boundaries."`,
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
        ],
      },
    ],
    quizzes: [
      {
        id: "l16-q1",
        tag: "Over-Engineering",
        prompt: "What is the biggest danger when asking an AI to 'make this design extensible' during a 60-minute interview?",
        correctIndex: 0,
        summary: "AI frequently over-abstracts simple problems into unreadable layers.",
        options: [
          { text: "It generates bloated abstraction layers nobody asked for", why: "Single-use factories and deep inheritance burn clock time and obscure core business logic." },
          { text: "It deletes existing unit tests inside the repo", why: "Over-abstraction is the typical failure mode, not deleting tests." },
          { text: "It forces the entire project into assembly language", why: "Models stay in the requested language; they simply over-engineer patterns." },
          { text: "It prevents any future function from taking parameters", why: "The opposite—it adds unnecessary interfaces and indirection everywhere." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · YAGNI", q: `"How do you know when a single function suffices vs. introducing a Strategy interface?"` },
      { title: "Probe 2 · Testing", q: `"How does Spring's List<DiscountRule> injection make adding a new rule trivial?"` },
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
    lead: "Instead of inventing 5 examples by hand, assert mathematical laws across 200 generated inputs in 15 lines of code—the secret weapon for Senior ledger and scheduling audits.",
    sourceHtml: `<a href="../capstone/ledgerflow.html">Used inside LedgerFlow Python Eval Harness</a>`,
    conceptHtml: `
      <p>Every non-trivial system obeys <strong>conservation or structural invariants</strong>:</p>
      <ul>
        <li><strong>Double-entry ledger:</strong> <code>∑debits === ∑credits</code> after every single transaction!</li>
        <li><strong>Merged intervals:</strong> Strictly sorted, zero overlap, total covered length preserved, idempotent (<code>merge(merge(x)) === merge(x)</code>).</li>
        <li><strong>Rate limiter:</strong> Allowed count inside any window never exceeds <code>limit</code>.</li>
      </ul>`,
    langTabs: {
      java: `// Property check in JUnit: verify conservation after random transfers
long before = accounts.values().stream().mapToLong(Account::balance).sum();
runRandomTransfers(accounts, 500, new Random(42)); // deterministic seed!
long after = accounts.values().stream().mapToLong(Account::balance).sum();
assertEquals(before, after);`,
      kotlin: `// Deterministic seeded fuzzing catches rare interval & state edge cases
val rng = kotlin.random.Random(seed = 42)`,
      python: `# Seeded invariant fuzz loop (stdlib only — zero extra deps!)
import random
rng = random.Random(42)
for _ in range(200):
    merged = merge_intervals(random_intervals(rng))
    assert all(a[1] < b[0] for a, b in zip(merged, merged[1:]))`,
    },
    midSay: `"I'll verify idempotency and non-overlap invariants across a quick seeded loop of random cases."`,
    seniorSay: `"Example tests catch what I remembered to imagine; seeded property tests catch the weird boundary combinations I didn't—while remaining 100% deterministic in CI."`,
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
          `Notice strict <code>prev.end &lt; curr.start</code> rejects touching unmerged windows like <code>[1,2],[2,3]</code>!`,
        ],
        solutionNote: `This exact invariant validator powers the Python eval harness inside <code>LedgerFlow</code>.`,
        solutionCode: `function verifyMergedInvariants(merged) {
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
          { name: "Rejects unmerged touching windows", run: ({ verifyMergedInvariants }, { assertEq }) => assertEq(verifyMergedInvariants([{ start: 1, end: 3 }, { start: 3, end: 5 }]), { valid: false, reason: "overlap_or_unsorted" }) },
          { name: "Rejects unsorted windows", run: ({ verifyMergedInvariants }, { assertEq }) => assertEq(verifyMergedInvariants([{ start: 5, end: 7 }, { start: 1, end: 2 }]), { valid: false, reason: "overlap_or_unsorted" }) },
          { name: "Rejects zero-length or reversed intervals", run: ({ verifyMergedInvariants }, { assertEq }) => assertEq(verifyMergedInvariants([{ start: 4, end: 4 }]), { valid: false, reason: "invalid_interval" }) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l17-q1",
        tag: "Fuzzing Hygiene",
        prompt: "Why must a randomized property test always use a fixed seed (e.g., `Random(42)`) inside a CI suite?",
        correctIndex: 3,
        summary: "Fixed seeds keep failures 100% reproducible across local runs and CI.",
        options: [
          { text: "Random numbers break compilers unless initialized with forty two", why: "Any seed compiles fine; reproducibility is the real requirement." },
          { text: "Fixed seeds magically double raw CPU execution test speed", why: "Seed choice does not meaningfully change runtime speed." },
          { text: "Unseeded generators always output only negative integers every run", why: "Unseeded PRNGs generate normal distributions but differ on every run." },
          { text: "Any discovered bug stays deterministic and reproducible in CI", why: "If a test fails once, any engineer can re-run the exact same input sequence to debug it." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Conservation Law", q: `"What single property invariant guarantees a payment transfer engine never creates or destroys money?"` },
      { title: "Probe 2 · Idempotency Law", q: `"What does f(f(x)) === f(x) mean for formatters, mergers, and webhook consumers?"` },
    ],
  },
];
