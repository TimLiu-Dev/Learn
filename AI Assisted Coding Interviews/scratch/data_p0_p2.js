/* Phase 0 (L02-L03), Phase 1 (L04-L07), Phase 2 (L08-L10) */
module.exports = [
  // ===================== L02 =====================
  {
    id: "lesson-02",
    num: "02",
    slug: "0002-platform-mechanics-and-prompt-playback",
    phaseLabel: "Phase 0 · Foundations",
    title: "Platform Mechanics & Prompt Playback Hygiene",
    levelLabel: "Mid L4 + Senior L5",
    lead: "CoderPad, HackerRank, and BYOE environments record your prompts, edits, and paste events. Learn how to keep your Prompt Playback clean, structured, and hire-worthy.",
    sourceHtml: `<a href="https://coderpad.io/docs" target="_blank" rel="noopener">CoderPad AI Assist &amp; Playback Docs</a>`,
    conceptHtml: `
      <p>During and after a live round, interviewers don't just inspect your final passing code—they inspect your <strong>Prompt Playback</strong>: when you opened AI, whether you used <em>Ask/Plan</em> before <em>Edit</em>, how big your pastes were, and whether you ran tests after every edit.</p>
      <ul>
        <li><strong>Ask Mode:</strong> Read-only context exploration. Safe for mapping unfamiliar packages or verifying Spring annotations.</li>
        <li><strong>Plan Mode:</strong> Forces a step-by-step design before any file changes—creates a crisp paper trail in playback.</li>
        <li><strong>Edit Mode:</strong> Only after your plan is stated out loud. Keep diffs small (&lt;40 lines) so you audit every line.</li>
        <li><strong>BYOE Hygiene (Shopify/Canva):</strong> Share your full IDE window, silence notifications, keep tests visible in a split pane, and never switch silently to a hidden chat window.</li>
      </ul>`,
    langTabs: {
      java: `// Clean playback pattern: ask AI to explain, then write a minimal diff
// Prompt: "Explain why PaymentController returns 500 on duplicate key without editing."
@PostMapping("/charges")
public ResponseEntity<ChargeDto> create(@Valid @RequestBody ChargeReq req) {
  return ResponseEntity.status(HttpStatus.CREATED)
      .body(paymentService.charge(req));
}`,
      kotlin: `// Android Studio / Cursor BYOE: keep Coroutine diff minimal and testable
// Prompt: "List lifecycle leak risks in FeedViewModel.kt before suggesting edits."
class FeedViewModel(private val repo: FeedRepository) : ViewModel() {
  private val _ui = MutableStateFlow(FeedState())
  val ui: StateFlow<FeedState> = _ui.asStateFlow()
}`,
      python: `# CoderPad Python: verify behavior with deterministic assertions after each AI edit
# Prompt: "Trace what happens if events is empty or contains duplicate event_ids."
def dedupe_keep_order(events):
    seen = set()
    return [e for e in events if not (e["id"] in seen or seen.add(e["id"])) ]`,
    },
    midSay: `"I'll use the built-in AI panel to check how this helper is wired up before editing it."`,
    seniorSay: `"I'm staying in Ask mode first to map the repository boundaries and invariants; once we agree on the minimal diff, I'll switch to Edit mode and verify with targeted tests."`,
    labs: [
      {
        id: "l02-lab-1-playback-scorer",
        title: "Lab 1: Build a Prompt Playback Hygiene Scorer",
        badge: "Audit Tool",
        badgeClass: "badge-teal",
        filename: "playback.js",
        promptHtml: `<p>Implement <code>scorePlayback(events)</code> to evaluate an interview session log. Each event is <code>{ type: "read"|"plan"|"prompt"|"test"|"edit", linesChanged?: number, hasConstraints?: boolean }</code>.</p>
          <ul>
            <li>Start at <code>100</code>. If a <code>"prompt"</code> occurs before any <code>"read"</code> event, subtract <code>30</code> (One-Shot Dumping penalty) — apply at most once.</li>
            <li>For each <code>"edit"</code> with <code>linesChanged &gt; 60</code>, subtract <code>15</code> (giant unreviewed diff).</li>
            <li>If there are zero <code>"test"</code> events, subtract <code>25</code>.</li>
            <li>For each <code>"prompt"</code> with <code>hasConstraints === true</code>, add <code>5</code> (capped at +15 bonus). Clamp final score to <code>[0, 100]</code>.</li>
          </ul>`,
        starterCode: `function scorePlayback(events) {
  // Implement rubric playback scoring
  return 0;
}`,
        exportNames: ["scorePlayback"],
        hints: [
          `Track booleans <code>sawRead</code>, <code>penalizedDump</code>, <code>sawTest</code>, and <code>bonus</code> while looping once through <code>events</code>.`,
          `Only subtract 30 when <code>e.type === "prompt" &amp;&amp; !sawRead &amp;&amp; !penalizedDump</code>.`,
          `Clamp with <code>Math.max(0, Math.min(100, score))</code> at the end.`,
        ],
        solutionNote: `Single <code>O(n)</code> pass modeling the exact behavioral signals CoderPad/HackerRank reviewers look for in playback timelines.`,
        solutionCode: `function scorePlayback(events) {
  let score = 100;
  let sawRead = false;
  let sawTest = false;
  let penalizedDump = false;
  let bonus = 0;

  for (const e of events) {
    if (e.type === "read") sawRead = true;
    if (e.type === "test") sawTest = true;
    if (e.type === "prompt") {
      if (!sawRead && !penalizedDump) {
        score -= 30;
        penalizedDump = true;
      }
      if (e.hasConstraints && bonus < 15) {
        bonus += 5;
      }
    }
    if (e.type === "edit" && (e.linesChanged || 0) > 60) {
      score -= 15;
    }
  }
  if (!sawTest) score -= 25;
  return Math.max(0, Math.min(100, score + bonus));
}`,
        tests: [
          { name: "Strong playback stays at 100", run: ({ scorePlayback }, { assertEq }) => assertEq(scorePlayback([{ type: "read" }, { type: "plan" }, { type: "prompt", hasConstraints: true }, { type: "edit", linesChanged: 20 }, { type: "test" }]), 100) },
          { name: "One-shot dump before reading penalized once (-30)", run: ({ scorePlayback }, { assertEq }) => assertEq(scorePlayback([{ type: "prompt" }, { type: "prompt" }, { type: "test" }]), 70) },
          { name: "Giant edits & missing tests stack penalties", run: ({ scorePlayback }, { assertEq }) => assertEq(scorePlayback([{ type: "read" }, { type: "edit", linesChanged: 120 }, { type: "edit", linesChanged: 90 }]), 45) },
          { name: "Bonus capped at +15 and total clamped to [0, 100]", run: ({ scorePlayback }, { assertEq }) => assertEq(scorePlayback([{ type: "read" }, { type: "prompt", hasConstraints: true }, { type: "prompt", hasConstraints: true }, { type: "prompt", hasConstraints: true }, { type: "prompt", hasConstraints: true }]), 90) },
          { name: "Empty log returns 75 (100 - 25 no tests)", run: ({ scorePlayback }, { assertEq }) => assertEq(scorePlayback([]), 75) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l02-q1",
        tag: "Playback Hygiene",
        prompt: "In a CoderPad AI Assist round with Ask, Plan, and Edit modes, which sequence creates the strongest playback signal on an unfamiliar codebase?",
        correctIndex: 1,
        summary: "Read and plan before letting the model modify files.",
        options: [
          { text: "Edit first then ask AI to explain changes", why: "Reverses review order and looks like blind delegation before understanding the codebase." },
          { text: "Ask first then plan then apply scoped edits", why: "Shows deliberate repo comprehension, explicit architecture planning, and controlled minimal diffs." },
          { text: "Paste external solutions directly into the main file", why: "Triggers paste/integrity scrutiny and bypasses the observable collaboration the round grades." },
          { text: "Disable tests until the final minute of coding", why: "Defers bug discovery until you have zero time left to diagnose or refactor." },
        ],
      },
      {
        id: "l02-q2",
        tag: "BYOE Etiquette",
        prompt: "During a Shopify-style BYOE screen-shared interview, what keeps trust highest with your interviewer?",
        correctIndex: 2,
        summary: "Transparency matters more than pretending you didn't use AI.",
        options: [
          { text: "Hide your AI window on a second monitor", why: "Looks deceptive during a screen-share and eliminates positive AI-steering signal." },
          { text: "Turn off all IDE warnings and compiler checks", why: "Removes instant feedback and increases sloppy syntax or type errors under pressure." },
          { text: "Keep AI prompts and test runner visibly open", why: "Lets the interviewer observe your reasoning, constraints, and verification loop in real time." },
          { text: "Wait silently while generating three hundred raw lines", why: "Dead air plus giant diffs leaves the interviewer with zero visibility into your judgment." },
        ],
      },
      {
        id: "l02-q3",
        tag: "Java / Prompt Hygiene",
        prompt: "Which constraint is most valuable to include when asking AI to add a Spring Boot endpoint?",
        correctIndex: 0,
        summary: "Naming contracts and non-goals prevents speculative repo-wide rewrites.",
        options: [
          { text: "Keep entity hidden and return validated record DTO", why: "Enforces API contract hygiene, prevents lazy-loading leaks, and scopes validation cleanly." },
          { text: "Make the entire codebase cleaner and much faster", why: "Vague directive invites massive unrequested refactors that derail the interview clock." },
          { text: "Skip input validation so the code looks shorter", why: "Introduces security and correctness bugs that interviewers deliberately test." },
          { text: "Rename every existing package to match personal taste", why: "Breaks unrelated imports and ruins diff reviewability in a multi-file round." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Replay Defense", q: `"If I opened your Prompt Playback after this interview, what story would your first 5 prompts tell me?"` },
      { title: "Probe 2 · Manual vs AI", q: `"When do you deliberately close the AI panel and type the code yourself?"` },
    ],
  },

  // ===================== L03 =====================
  {
    id: "lesson-03",
    num: "03",
    slug: "0003-negotiating-ambiguity-and-scoping",
    phaseLabel: "Phase 0 · Foundations",
    title: "Negotiating Ambiguity & Scoping Like a Senior",
    levelLabel: "Senior L5 Focus",
    lead: "AI solves well-specified problems fast—so interviews intentionally leave edge cases ambiguous. Turn ambiguity into explicit invariants before writing a single line.",
    sourceHtml: `<a href="https://www.canva.dev/blog/engineering/" target="_blank" rel="noopener">Canva Engineering: Planning Phase Inside Guide</a>`,
    conceptHtml: `
      <p>The fastest way to fail a Senior L5 round with AI is building a flawless implementation of the <strong>wrong spec</strong>. Spend 2–4 minutes pinning down the 5 ambiguity dimensions:</p>
      <ul>
        <li><strong>Boundaries:</strong> Inclusive <code>[a, b]</code> vs. half-open <code>[a, b)</code>? Exact tie-breaking rules?</li>
        <li><strong>Invalid inputs:</strong> Throw typed error, return empty result, or skip bad rows?</li>
        <li><strong>State &amp; Idempotency:</strong> What happens if the exact same request arrives twice?</li>
        <li><strong>Concurrency &amp; Ordering:</strong> Single-threaded memory vs. concurrent requests? Preserve input order?</li>
        <li><strong>Non-goals:</strong> Explicitly name what you are <em>not</em> building yet (e.g., distributed Redis lock in Phase 1).</li>
      </ul>`,
    langTabs: {
      java: `// State invariants explicitly as Java contract + record types
public record Money(long minorUnits, Currency currency) {
  public Money {
    Objects.requireNonNull(currency, "currency required");
    if (minorUnits < 0) throw new IllegalArgumentException("negative amount");
  }
}`,
      kotlin: `// Kotlin sealed result forces callers to handle failure paths explicitly
sealed interface BookingResult {
  data class Confirmed(val bookingId: String) : BookingResult
  data class Conflict(val conflictingIds: List<String>) : BookingResult
  data class Invalid(val reason: String) : BookingResult
}`,
      python: `# Pin down ambiguity in a 4-line docstring before prompting AI
def apply_coupon(subtotal_cents: int, pct_off: int, max_off_cents: int) -> int:
    """Integer floor discount, clamped to [0, min(subtotal, max_off_cents)]."""
    if subtotal_cents < 0 or not (0 <= pct_off <= 100) or max_off_cents < 0:
        raise ValueError("Invalid discount inputs")
    discount = min(subtotal_cents * pct_off // 100, max_off_cents, subtotal_cents)
    return subtotal_cents - discount`,
    },
    midSay: `"Should duplicate coupon codes be rejected or ignored? I'll assume rejected for now."`,
    seniorSay: `"Before prompting, let me confirm three invariants: amounts are integer cents, discounts floor rather than round, and applying the same coupon twice is idempotent rather than double-discounted. Non-goal for Phase 1: multi-currency FX."`,
    labs: [
      {
        id: "l03-lab-1-coupon-spec",
        title: "Lab 1: Implement Exact Integer Coupon Spec (Zero Float Drift)",
        badge: "Spec → Code",
        badgeClass: "badge-plum",
        filename: "pricing.js",
        promptHtml: `<p>Implement <code>applyCoupon(subtotalCents, { pctOff, maxOffCents })</code> following these strict financial invariants:</p>
          <ul>
            <li>All inputs must be safe integers with <code>subtotalCents &gt;= 0</code>, <code>0 &lt;= pctOff &lt;= 100</code>, and <code>maxOffCents &gt;= 0</code> (otherwise throw Error mentioning <code>"invalid"</code>).</li>
            <li>Compute percentage discount using <strong>integer floor math</strong> (<code>Math.floor((subtotalCents * pctOff) / 100)</code>)—never floating-point multipliers like <code>0.15</code>.</li>
            <li>Cap discount by both <code>maxOffCents</code> and <code>subtotalCents</code>. Return <code>{ finalCents, discountCents }</code>.</li>
          </ul>`,
        starterCode: `function applyCoupon(subtotalCents, coupon) {
  // Watch out for float drift and missing validation!
  const discount = subtotalCents * (coupon.pctOff / 100);
  return { finalCents: subtotalCents - discount, discountCents: discount };
}`,
        exportNames: ["applyCoupon"],
        hints: [
          `Validate <code>coupon</code> exists and check <code>Number.isSafeInteger(...)</code> on all three numeric fields.`,
          `Use <code>Math.floor((subtotalCents * pctOff) / 100)</code>, then clamp with <code>Math.min(raw, maxOffCents, subtotalCents)</code>.`,
        ],
        solutionNote: `Explicit integer minor units eliminate IEEE-754 cent drift (e.g., <code>1999 * 0.1</code> surprises) — matching Java <code>long</code> cents &amp; Python <code>//</code>.`,
        solutionCode: `function applyCoupon(subtotalCents, coupon) {
  if (
    !coupon ||
    !Number.isSafeInteger(subtotalCents) || subtotalCents < 0 ||
    !Number.isSafeInteger(coupon.pctOff) || coupon.pctOff < 0 || coupon.pctOff > 100 ||
    !Number.isSafeInteger(coupon.maxOffCents) || coupon.maxOffCents < 0
  ) {
    throw new Error("Invalid coupon or subtotal inputs");
  }
  const raw = Math.floor((subtotalCents * coupon.pctOff) / 100);
  const discountCents = Math.min(raw, coupon.maxOffCents, subtotalCents);
  return { finalCents: subtotalCents - discountCents, discountCents };
}`,
        tests: [
          { name: "Floors fractional cent cleanly (1999 * 15% = 299)", run: ({ applyCoupon }, { assertEq }) => assertEq(applyCoupon(1999, { pctOff: 15, maxOffCents: 1000 }), { finalCents: 1700, discountCents: 299 }) },
          { name: "Caps discount at maxOffCents", run: ({ applyCoupon }, { assertEq }) => assertEq(applyCoupon(10000, { pctOff: 50, maxOffCents: 2000 }), { finalCents: 8000, discountCents: 2000 }) },
          { name: "Never returns negative finalCents", run: ({ applyCoupon }, { assertEq }) => assertEq(applyCoupon(500, { pctOff: 100, maxOffCents: 9999 }), { finalCents: 0, discountCents: 500 }) },
          { name: "Rejects invalid floats, negatives, and pct > 100", run: ({ applyCoupon }, { assertThrows }) => {
            assertThrows(() => applyCoupon(100.5, { pctOff: 10, maxOffCents: 500 }), "invalid");
            assertThrows(() => applyCoupon(1000, { pctOff: 120, maxOffCents: 500 }), "invalid");
            assertThrows(() => applyCoupon(-1, { pctOff: 10, maxOffCents: 500 }), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l03-q1",
        tag: "Senior Scoping",
        prompt: "You receive a vague Phase 2 prompt: 'Add promo code support to checkout.' Which action shows the highest Senior judgment?",
        correctIndex: 3,
        summary: "Clarifying domain invariants upfront avoids expensive mid-round rewrites.",
        options: [
          { text: "Build multi-currency tax engine before asking questions", why: "Classic speculative over-engineering that burns time on unrequested features." },
          { text: "Let AI invent all business rules silently", why: "Hands product ownership to the model and guarantees missed interview expectations." },
          { text: "Refuse to start until writing full documentation", why: "Stalls momentum; interviews need a crisp 90-second contract, not a ten-page RFC." },
          { text: "Clarify stacking, rounding, expiry, and non-goals first", why: "Locks down the exact failure modes and aligns scope with the interviewer in under two minutes." },
        ],
      },
      {
        id: "l03-q2",
        tag: "Money Math",
        prompt: "Why do Senior interviewers in Java/Spring Boot and Python reject `double` or `float` for prices?",
        correctIndex: 1,
        summary: "Binary floating point cannot represent base-10 fractions like 0.10 or 0.20 exactly.",
        options: [
          { text: "Doubles cannot store numbers larger than one million", why: "IEEE-754 double stores values up to ~10^308; range is not the problem." },
          { text: "Binary floats introduce silent decimal rounding drift errors", why: "0.1 + 0.2 equals 0.30000000000000004, causing ledger balance mismatches and reconciliation bugs." },
          { text: "Modern CPUs take minutes to add two floats", why: "Hardware FPUs execute float addition in a single cycle; precision, not speed, is the defect." },
          { text: "JSON serialization automatically deletes all decimal points silently", why: "JSON preserves decimals; binary representation in memory causes the drift." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Non-Goals", q: `"Name two things you explicitly kept out of scope in Phase 1 and why that helped."` },
      { title: "Probe 2 · Java BigDecimal", q: `"In Java, what subtle bug hits when someone compares two BigDecimal values using .equals()?"` },
    ],
  },

  // ===================== L04 =====================
  {
    id: "lesson-04",
    num: "04",
    slug: "0004-four-minute-repo-triage",
    phaseLabel: "Phase 1 · Repo Comprehension",
    title: "The 4-Minute Repo Triage Protocol",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Meta CoderPad and Google Code Comprehension rounds drop you into an unfamiliar 8–20 file repo. Map entry points, state, and tests in under 4 minutes.",
    sourceHtml: `<a href="https://www.hellointerview.com/practice/ai-coding" target="_blank" rel="noopener">Hello Interview: Multi-File Repo Practice</a>`,
    conceptHtml: `
      <p>Follow the <strong>T-E-S-T Order</strong> when opening any unfamiliar repository:</p>
      <ol>
        <li><strong>T — Tests first (60s):</strong> Run the existing test suite immediately. Failing tests tell you the exact contract and symptom.</li>
        <li><strong>E — Entry point (60s):</strong> Open the controller / ViewModel / CLI handler / router to see how inputs enter the system.</li>
        <li><strong>S — State &amp; Storage (60s):</strong> Open entities, schemas, Room DAOs, or in-memory maps where truth lives.</li>
        <li><strong>T — Trace one path (60s):</strong> Follow a single failing input from entry point to return value before asking AI to explain anything.</li>
      </ol>`,
    langTabs: {
      java: `// Spring Boot triage order: Test -> Controller -> Service -> Repository/Entity
// Look straight for: @Transactional boundaries, Lazy relations, and DTO mapping
@RestController
@RequestMapping("/api/orders")
public class OrderController {
  private final OrderService service; // Trace straight into here next
}`,
      kotlin: `// Android triage order: Test -> Screen/Route -> ViewModel -> UseCase/Repo -> Room DAO
// Look straight for: Flow collectors, Dispatcher switches, and State copies
@Dao
interface FeedDao {
  @Query("SELECT * FROM items ORDER BY createdAt DESC")
  fun observeFeed(): Flow<List<ItemEntity>>
}`,
      python: `# Python triage order: tests/ -> app/routes.py -> services/ -> models.py
# Check immediately for mutable module globals or hidden I/O inside helpers
def handle_request(payload: dict, store: Store) -> dict:
    return service.process(payload, store)`,
    },
    midSay: `"Let me run the test suite first, then trace from the controller down to the repository."`,
    seniorSay: `"I'm mapping the test contract, entry point, and source-of-truth state first so I can spot cross-layer invariants—like transaction boundaries or caching—before proposing a fix."`,
    labs: [
      {
        id: "l04-lab-1-call-graph",
        title: "Lab 1: Trace Broken Entry Points Across a Simulated Module Graph",
        badge: "Repo Triage",
        badgeClass: "badge-teal",
        filename: "triage.js",
        promptHtml: `<p>Given a dependency graph <code>deps</code> (map of <code>moduleName -&gt; string[]</code>) and a set of broken leaf modules <code>brokenSet</code>, return all <strong>entry/upstream modules</strong> (sorted alphabetically) that transitively depend on any broken module. Guard against <strong>cycles</strong>!</p>`,
        starterCode: `function findImpactedModules(deps, brokenList) {
  // Handle transitive dependencies AND cyclic imports safely
  return [];
}`,
        exportNames: ["findImpactedModules"],
        hints: [
          `Build a reverse adjacency map <code>reverse[child].push(parent)</code> so you can BFS/DFS upward from <code>brokenList</code>.`,
          `Keep a <code>visited</code> Set to avoid infinite loops on cyclic imports.`,
        ],
        solutionNote: `Reverse-graph BFS runs in <code>O(V + E)</code> and mirrors how experienced engineers trace blast radius across multi-file repos.`,
        solutionCode: `function findImpactedModules(deps, brokenList) {
  const reverse = new Map();
  for (const [mod, children] of Object.entries(deps)) {
    if (!reverse.has(mod)) reverse.set(mod, []);
    for (const c of children) {
      if (!reverse.has(c)) reverse.set(c, []);
      reverse.get(c).push(mod);
    }
  }
  const visited = new Set(brokenList);
  const queue = [...brokenList];
  while (queue.length > 0) {
    const curr = queue.shift();
    for (const parent of reverse.get(curr) || []) {
      if (!visited.has(parent)) {
        visited.add(parent);
        queue.push(parent);
      }
    }
  }
  return Array.from(visited).sort();
}`,
        tests: [
          { name: "Traces transitive blast radius to controllers", run: ({ findImpactedModules }, { assertEq }) => assertEq(findImpactedModules({ OrderCtrl: ["OrderSvc"], OrderSvc: ["PriceRepo"], PriceRepo: [], UserCtrl: ["UserRepo"], UserRepo: [] }, ["PriceRepo"]), ["OrderCtrl", "OrderSvc", "PriceRepo"]) },
          { name: "Handles cyclic dependencies without infinite loop", run: ({ findImpactedModules }, { assertEq }) => assertEq(findImpactedModules({ A: ["B"], B: ["A", "C"], C: [] }, ["C"]), ["A", "B", "C"]) },
          { name: "Empty broken list returns []", run: ({ findImpactedModules }, { assertEq }) => assertEq(findImpactedModules({ A: ["B"], B: [] }, []), []) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l04-q1",
        tag: "Repo Navigation",
        prompt: "You open an unfamiliar 15-file Spring Boot repository with a failing checkout flow. Which file should you inspect first?",
        correctIndex: 0,
        summary: "Tests reveal exact expected behavior and give you a fast reproduction loop.",
        options: [
          { text: "Failing integration test then the checkout entry point", why: "Pins the exact contract and symptom immediately, focusing your trace on only relevant files." },
          { text: "Every utility helper file in alphabetical file order", why: "Wastes 15 minutes reading dead or unrelated code while ignoring the failing behavior." },
          { text: "Docker build scripts and CI pipeline YAML files", why: "Unless the app won't start at all, infra configs rarely explain semantic business bugs." },
          { text: "Generated Javadoc HTML files inside the build folder", why: "Generated artifacts can be stale and never show the executing runtime defect." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Cycle Risk", q: `"In a real Android or Spring Boot repo, what causes circular dependencies and how do you break them?"` },
      { title: "Probe 2 · Blast Radius", q: `"Before modifying a shared repository method, how do you verify you won't break unrelated callers?"` },
    ],
  },

  // ===================== L05 =====================
  {
    id: "lesson-05",
    num: "05",
    slug: "0005-isolating-semantic-bugs",
    phaseLabel: "Phase 1 · Repo Comprehension",
    title: "Isolating Semantic Bugs with Binary Hypothesis Search",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Stop guessing randomly across layers. Halve the search space each minute with crisp input/output checkpoints.",
    sourceHtml: `<a href="https://www.hellointerview.com/practice/ai-coding" target="_blank" rel="noopener">Hello Interview: Debugging Phase 1 Guide</a>`,
    conceptHtml: `
      <p><strong>Semantic bugs</strong> compile and pass basic checks while returning the wrong business result. Instead of shotgun edits (or asking AI "fix this" blindly), apply <strong>binary hypothesis search</strong>:</p>
      <ol>
        <li>Reproduce with the <em>smallest</em> failing input possible.</li>
        <li>Pick the midpoint of the data pipeline (e.g., right after service normalization, before persistence).</li>
        <li>Assert whether the value is right or wrong <em>there</em>. You just eliminated half the codebase!</li>
        <li>Fix the single root cause—not the symptom downstream.</li>
      </ol>`,
    langTabs: {
      java: `// Bad symptom patch: clamping negative tax inside the Controller
// Good root-cause fix: verify intermediate calculation inside TaxService
BigDecimal taxable = lineItems.stream()
    .filter(LineItem::isTaxable) // Hypothesis check: was a flag inverted here?
    .map(LineItem::subtotal)
    .reduce(BigDecimal.ZERO, BigDecimal::add);`,
      kotlin: `// Android: bisect UI -> ViewModel -> Repository -> Mapper
// Checkpoint: log raw DTO vs mapped domain model size before blaming LazyColumn`,
      python: `# Bisect a 4-stage pipeline by asserting invariants at the midpoint stage
def run_pipeline(rows):
    parsed = parse_rows(rows)
    deduped = dedupe(parsed)     # <-- Check midpoint invariant here!
    scored = score_items(deduped)
    return rank(scored)`,
    },
    midSay: `"The final total is off, so I'll inspect the output right after the discount step to see if the bug is upstream or downstream."`,
    seniorSay: `"Rather than patching the final output, I'm bisecting the pipeline with a minimal reproducer to isolate the exact invariant violation and prove no sibling caller shares it."`,
    labs: [
      {
        id: "l05-lab-1-pipeline-bisect",
        title: "Lab 1: Debug a 3-Stage Order Pipeline (Root Cause, Not Symptom)",
        badge: "Semantic Bug",
        badgeClass: "badge-rust",
        filename: "pipeline.js",
        promptHtml: `<p><code>computeInvoice(items, discountPct)</code> has <strong>two</strong> planted semantic bugs: it applies tax <em>before</em> subtracting the discount, and it accidentally skips free items with <code>qty === 0</code> only sometimes while letting negative quantities slip through. Fix it so:</p>
          <ul>
            <li>Throw <code>"invalid"</code> if any item has <code>qty &lt; 0</code> or <code>priceCents &lt; 0</code>.</li>
            <li>Subtotal = sum of <code>qty * priceCents</code>. Discount = <code>Math.floor(subtotal * discountPct / 100)</code>.</li>
            <li>Tax (10%) is computed on <code>taxable = subtotal - discount</code> (floored) only for items — wait: to keep it exact, tax = <code>Math.floor((subtotal - discount) * 10 / 100)</code>. Return <code>{ subtotal, discount, tax, total }</code>.</li>
          </ul>`,
        starterCode: `function computeInvoice(items, discountPct) {
  let subtotal = 0;
  for (const item of items) {
    if (!item.qty) continue;
    subtotal += item.qty * item.priceCents;
  }
  const tax = Math.floor(subtotal * 10 / 100);
  const discount = Math.floor(subtotal * discountPct / 100);
  return { subtotal, discount, tax, total: subtotal - discount + tax };
}`,
        exportNames: ["computeInvoice"],
        hints: [
          `Validate <code>item.qty &gt;= 0 &amp;&amp; item.priceCents &gt;= 0</code> before summing (don't skip invalid negatives!).`,
          `Compute <code>discount</code> first, then <code>tax = Math.floor((subtotal - discount) * 10 / 100)</code>.`,
        ],
        solutionNote: `Always apply pipeline order invariants explicitly: validate → subtotal → discount → tax → total.`,
        solutionCode: `function computeInvoice(items, discountPct) {
  let subtotal = 0;
  for (const item of items) {
    if (!item || !Number.isSafeInteger(item.qty) || item.qty < 0 || !Number.isSafeInteger(item.priceCents) || item.priceCents < 0) {
      throw new Error("Invalid line item");
    }
    subtotal += item.qty * item.priceCents;
  }
  if (!Number.isSafeInteger(discountPct) || discountPct < 0 || discountPct > 100) {
    throw new Error("Invalid discountPct");
  }
  const discount = Math.floor((subtotal * discountPct) / 100);
  const taxable = subtotal - discount;
  const tax = Math.floor((taxable * 10) / 100);
  return { subtotal, discount, tax, total: taxable + tax };
}`,
        tests: [
          { name: "Taxes post-discount amount accurately", run: ({ computeInvoice }, { assertEq }) => assertEq(computeInvoice([{ qty: 2, priceCents: 1000 }], 20), { subtotal: 2000, discount: 400, tax: 160, total: 1760 }) },
          { name: "100% discount yields zero tax and zero total", run: ({ computeInvoice }, { assertEq }) => assertEq(computeInvoice([{ qty: 1, priceCents: 500 }], 100), { subtotal: 500, discount: 500, tax: 0, total: 0 }) },
          { name: "Rejects negative qty or price", run: ({ computeInvoice }, { assertThrows }) => {
            assertThrows(() => computeInvoice([{ qty: -1, priceCents: 100 }], 0), "invalid");
            assertThrows(() => computeInvoice([{ qty: 1, priceCents: -50 }], 0), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l05-q1",
        tag: "Debugging Method",
        prompt: "A 4-stage pipeline returns wrong output for 1 of 50 inputs. What isolates the bug fastest?",
        correctIndex: 2,
        summary: "Checking the midpoint cuts remaining search space in half every step.",
        options: [
          { text: "Rewrite all four stages using a bigger model", why: "Introduces new bugs across working stages without diagnosing the original invariant failure." },
          { text: "Add try-catch blocks around the entire final stage", why: "Swallowing errors hides crashes and does nothing to fix a wrong semantic result." },
          { text: "Assert intermediate state at stage two using reproducer", why: "Immediately proves whether the defect lives in stages 1–2 or stages 3–4." },
          { text: "Hardcode a special condition for that single input", why: "Patches only one symptom while leaving the real defect broken for other inputs." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Symptom vs Root Cause", q: `"Why is clamping a bad value at the API layer dangerous compared to fixing the producer?"` },
      { title: "Probe 2 · AI Loop Stop", q: `"When an AI suggests two wrong patches in a row, what is your exact reset move?"` },
    ],
  },

  // ===================== L06 =====================
  {
    id: "lesson-06",
    num: "06",
    slug: "0006-legacy-state-machines",
    phaseLabel: "Phase 1 · Repo Comprehension",
    title: "Reading & Refactoring Legacy State Machines",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Order workflows, payment statuses, and Android UI states rot into tangled boolean flags. Model valid transitions explicitly so illegal states become unrepresentable.",
    sourceHtml: `<a href="https://www.hellointerview.com/practice/ai-coding" target="_blank" rel="noopener">Hello Interview: Real-World Service Archetypes</a>`,
    conceptHtml: `
      <p>LLMs love sprinkling booleans (<code>isPaid</code>, <code>isRefunded</code>, <code>isCancelled</code>) that allow impossible states like <em>paid + cancelled + pending</em>. Replace flags with an explicit transition table: <code>ALLOWED[fromState] -&gt; Set(toStates)</code>.</p>`,
    langTabs: {
      java: `private static final Map<OrderState, Set<OrderState>> ALLOWED = Map.of(
  OrderState.PENDING, Set.of(OrderState.PAID, OrderState.CANCELLED),
  OrderState.PAID, Set.of(OrderState.SHIPPED, OrderState.REFUNDED),
  OrderState.SHIPPED, Set.of(OrderState.DELIVERED),
  OrderState.CANCELLED, Set.of(),
  OrderState.REFUNDED, Set.of()
);`,
      kotlin: `// Android sealed UI state prevents impossible loading+error+empty combos
sealed interface CheckoutUiState {
  data object Idle : CheckoutUiState
  data object Submitting : CheckoutUiState
  data class Success(val orderId: String) : CheckoutUiState
  data class Error(val message: String) : CheckoutUiState
}`,
      python: `ALLOWED = {
    "pending": {"paid", "cancelled"},
    "paid": {"shipped", "refunded"},
    "shipped": {"delivered"},
    "cancelled": set(),
    "refunded": set(),
}`,
    },
    midSay: `"I'll put allowed transitions in a Map so invalid jumps like cancelled → shipped fail fast."`,
    seniorSay: `"Replacing independent booleans with an explicit finite-state transition table makes illegal states unrepresentable and gives us idempotency semantics on duplicate webhook deliveries."`,
    labs: [
      {
        id: "l06-lab-1-fsm",
        title: "Lab 1: Enforce Valid Order State Transitions (With Idempotency)",
        badge: "State Machine",
        badgeClass: "badge-teal",
        filename: "orderFsm.js",
        promptHtml: `<p>Implement <code>transitionOrder(current, next)</code> with states: <code>pending → paid|cancelled</code>, <code>paid → shipped|refunded</code>, <code>shipped → delivered</code>. Terminal: <code>delivered</code>, <code>cancelled</code>, <code>refunded</code>.</p>
          <ul>
            <li>If <code>current === next</code> and it's a known state, treat as <strong>idempotent</strong> and return <code>current</code>.</li>
            <li>If either state is unknown or transition is illegal, throw an Error containing <code>"invalid"</code>.</li>
          </ul>`,
        starterCode: `function transitionOrder(current, next) {
  // Replace implicit checks with an explicit transition table
  return next;
}`,
        exportNames: ["transitionOrder"],
        hints: [
          `Define <code>const ALLOWED = { pending: ["paid","cancelled"], paid: ["shipped","refunded"], shipped: ["delivered"], delivered: [], cancelled: [], refunded: [] };</code>`,
          `Check <code>Object.prototype.hasOwnProperty.call(ALLOWED, current)</code> so prototype keys like <code>"toString"</code> aren't treated as valid states!`,
        ],
        solutionNote: `Using <code>Object.hasOwn</code> / <code>Map</code> also defeats prototype-lookup bugs when states come from untrusted JSON.`,
        solutionCode: `const ALLOWED = new Map([
  ["pending", new Set(["paid", "cancelled"])],
  ["paid", new Set(["shipped", "refunded"])],
  ["shipped", new Set(["delivered"])],
  ["delivered", new Set()],
  ["cancelled", new Set()],
  ["refunded", new Set()],
]);

function transitionOrder(current, next) {
  if (!ALLOWED.has(current) || !ALLOWED.has(next)) {
    throw new Error("Invalid state name");
  }
  if (current === next) return current;
  if (!ALLOWED.get(current).has(next)) {
    throw new Error(\`Invalid transition from \${current} to \${next}\`);
  }
  return next;
}`,
        tests: [
          { name: "Allows valid forward transitions", run: ({ transitionOrder }, { assertEq }) => {
            assertEq(transitionOrder("pending", "paid"), "paid");
            assertEq(transitionOrder("paid", "shipped"), "shipped");
            assertEq(transitionOrder("shipped", "delivered"), "delivered");
          }},
          { name: "Idempotent same-state transition succeeds", run: ({ transitionOrder }, { assertEq }) => assertEq(transitionOrder("paid", "paid"), "paid") },
          { name: "Blocks illegal backward/skip transitions", run: ({ transitionOrder }, { assertThrows }) => {
            assertThrows(() => transitionOrder("cancelled", "shipped"), "invalid");
            assertThrows(() => transitionOrder("pending", "delivered"), "invalid");
          }},
          { name: "Blocks unknown and prototype-key states", run: ({ transitionOrder }, { assertThrows }) => {
            assertThrows(() => transitionOrder("toString", "paid"), "invalid");
            assertThrows(() => transitionOrder("paid", "mystery"), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l06-q1",
        tag: "State Modeling",
        prompt: "Why do Senior Android & Spring Boot engineers prefer an enum/sealed state over three booleans (`isLoading`, `isError`, `isSuccess`)?",
        correctIndex: 1,
        summary: "Explicit states prevent contradictory combinations at compile time.",
        options: [
          { text: "Three booleans consume more RAM than a database", why: "Memory overhead is negligible; correctness and impossible combinations are the actual problem." },
          { text: "Impossible states like loading plus error become unrepresentable", why: "With three booleans there are 8 combos (5 invalid); a sealed type allows only real states." },
          { text: "Booleans cannot be serialized cleanly inside modern JSON", why: "JSON handles booleans trivially; the risk is illegal logical state drift." },
          { text: "Sealed classes automatically eliminate every network retry error", why: "Type modeling enforces state invariants; you still must write retry logic explicitly." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Out-of-Order Webhooks", q: `"If Stripe delivers payment.succeeded twice or after a refund webhook, how does your FSM behave?"` },
      { title: "Probe 2 · Persisted State", q: `"How would you guarantee two concurrent requests can't both transition pending → cancelled and pending → paid?"` },
    ],
  },

  // ===================== L07 =====================
  {
    id: "lesson-07",
    num: "07",
    slug: "0007-timezones-money-and-intervals",
    phaseLabel: "Phase 1 · Repo Comprehension",
    title: "Debugging Timezones, Money & Interval Edge Cases",
    levelLabel: "Senior L5 Focus",
    lead: "The three nastiest silent bugs AI produces in fintech, scheduling, and mobile apps: local DST shifts, floating-point money, and inclusive/exclusive boundary mismatches.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Audit Checklist: Stack-Specific Traps</a>`,
    conceptHtml: `
      <ul>
        <li><strong>Always store UTC instants (epoch ms / <code>java.time.Instant</code>)</strong>; convert to IANA zone (<code>America/Chicago</code>) only at display or wall-clock rule time.</li>
        <li><strong>Never assume a day equals 86,400 seconds</strong>—DST spring-forward days are 23 hours; fall-back days are 25 hours.</li>
        <li><strong>Never compare <code>BigDecimal</code> with <code>equals()</code></strong>—<code>new BigDecimal("10.0").equals(new BigDecimal("10.00"))</code> is <code>false</code>! Use <code>compareTo() == 0</code>.</li>
      </ul>`,
    langTabs: {
      java: `// Always store Instant (UTC) and inject Clock for deterministic tests!
Instant now = clock.instant();
BigDecimal a = new BigDecimal("10.0");
BigDecimal b = new BigDecimal("10.00");
boolean same = a.compareTo(b) == 0; // true! (a.equals(b) is FALSE!)`,
      kotlin: `// Android: inject time provider instead of calling System.currentTimeMillis() directly
fun interface TimeSource { fun nowMs(): Long }
fun isExpired(expiresAtMs: Long, clock: TimeSource): Boolean = clock.nowMs() >= expiresAtMs`,
      python: `# Always use timezone-aware UTC datetimes — naive subtraction crashes!
from datetime import datetime, timezone
now_utc = datetime.now(timezone.utc)`,
    },
    midSay: `"I'll convert timestamps to UTC epoch milliseconds and inject a clock so tests are deterministic."`,
    seniorSay: `"In addition to UTC storage and clock injection, I separate wall-clock local dates from UTC instants so DST transitions never silently create 23- or 25-hour billing bugs."`,
    labs: [
      {
        id: "l07-lab-1-prorate-utc",
        title: "Lab 1: Exact UTC Day-Overlap Calculation (Zero DST Bugs)",
        badge: "Time Math",
        badgeClass: "badge-plum",
        filename: "billingWindow.js",
        promptHtml: `<p>Given a UTC billing period <code>[periodStartMs, periodEndMs)</code> and an active subscription <code>[subStartMs, subEndMs)</code> (where <code>subEndMs === null</code> means still active), compute the exact active overlap in milliseconds using half-open interval math. Throw <code>"invalid"</code> if <code>periodEndMs &lt;= periodStartMs</code> or non-null <code>subEndMs &lt;= subStartMs</code>.</p>`,
        starterCode: `function activeOverlapMs(periodStartMs, periodEndMs, subStartMs, subEndMs) {
  // Handle null subEndMs, disjoint windows, and invalid bounds
  return 0;
}`,
        exportNames: ["activeOverlapMs"],
        hints: [
          `If <code>subEndMs === null</code>, treat the effective end as <code>Infinity</code>.`,
          `Overlap length is <code>Math.max(0, Math.min(periodEndMs, effEnd) - Math.max(periodStartMs, subStartMs))</code>.`,
        ],
        solutionNote: `Zero <code>Date</code> local-timezone calls means zero DST drift. Using <code>Math.max(0, minEnd - maxStart)</code> handles every overlap/disjoint case cleanly.`,
        solutionCode: `function activeOverlapMs(periodStartMs, periodEndMs, subStartMs, subEndMs) {
  if (
    !Number.isFinite(periodStartMs) || !Number.isFinite(periodEndMs) || periodEndMs <= periodStartMs ||
    !Number.isFinite(subStartMs) ||
    (subEndMs !== null && (!Number.isFinite(subEndMs) || subEndMs <= subStartMs))
  ) {
    throw new Error("Invalid interval bounds");
  }
  const effEnd = subEndMs === null ? Infinity : subEndMs;
  const start = Math.max(periodStartMs, subStartMs);
  const end = Math.min(periodEndMs, effEnd);
  return Math.max(0, end - start);
}`,
        tests: [
          { name: "Computes partial overlap cleanly", run: ({ activeOverlapMs }, { assertEq }) => assertEq(activeOverlapMs(100, 200, 150, 250), 50) },
          { name: "Open-ended subscription (null end) covers remainder", run: ({ activeOverlapMs }, { assertEq }) => assertEq(activeOverlapMs(100, 200, 120, null), 80) },
          { name: "Disjoint and touching windows return 0", run: ({ activeOverlapMs }, { assertEq }) => {
            assertEq(activeOverlapMs(100, 200, 200, 300), 0);
            assertEq(activeOverlapMs(100, 200, 0, 100), 0);
          }},
          { name: "Rejects invalid period or reversed subscription", run: ({ activeOverlapMs }, { assertThrows }) => {
            assertThrows(() => activeOverlapMs(200, 100, 120, 180), "invalid");
            assertThrows(() => activeOverlapMs(100, 200, 180, 120), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l07-q1",
        tag: "Java BigDecimal",
        prompt: "What bug hides in this Spring Boot payment assertion?",
        code: `BigDecimal expected = new BigDecimal("25.0");
BigDecimal actual = invoiceService.computeTotal(); // returns 25.00
if (!expected.equals(actual)) {
  throw new IllegalStateException("Mismatch!");
}`,
        correctIndex: 0,
        summary: "BigDecimal.equals() compares scale as well as numeric value.",
        options: [
          { text: "Equals checks scale so 25.0 fails against 25.00", why: "BigDecimal.equals returns false when scales differ (1 vs 2); use expected.compareTo(actual) == 0." },
          { text: "BigDecimal cannot accurately represent twenty five point zero", why: "BigDecimal stores exact base-10 decimals with arbitrary precision." },
          { text: "IllegalStateException swallows all assertions inside running Spring services", why: "Exceptions propagate normally unless caught; the bug is .equals() scale sensitivity." },
          { text: "Constructor rejects string values containing a decimal point", why: "The String constructor is actually the preferred safe way to construct BigDecimal." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · DST Recurring Job", q: `"A user schedules a daily 2:30 AM reminder in America/Chicago. What happens on spring-forward day?"` },
      { title: "Probe 2 · Flaky Time Tests", q: `"Why is calling LocalDateTime.now() or System.currentTimeMillis() directly inside business logic an anti-pattern?"` },
    ],
  },

  // ===================== L08 =====================
  {
    id: "lesson-08",
    num: "08",
    slug: "0008-context-priming-and-constrained-prompts",
    phaseLabel: "Phase 2 · AI Orchestration",
    title: "Context Priming & Constraint-Driven Prompts",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Garbage prompts produce generic boilerplate that violates your repo's contracts. Prime the model with exact types, invariants, complexity budgets, and non-goals.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Prompt Playbook Templates</a>`,
    conceptHtml: `
      <p>Use the <strong>C-I-C-N Prompt Formula</strong>:</p>
      <ul>
        <li><strong>C — Context:</strong> Exact file names, method signatures, and existing types.</li>
        <li><strong>I — Invariants:</strong> Exact business rules (half-open, idempotent, UTC, non-mutating).</li>
        <li><strong>C — Constraints:</strong> Complexity target (<code>O(n)</code>), allowed dependencies, Java/Kotlin/Python idioms.</li>
        <li><strong>N — Non-goals:</strong> Explicitly forbid touching unrelated classes or adding speculative abstractions.</li>
      </ul>`,
    langTabs: {
      java: `// C-I-C-N prompt example for Spring Boot:
// Context: OrderService.java, OrderRepository.java
// Invariant: reject negative quantities, atomic stock decrement
// Constraint: single SQL UPDATE, no read-modify-write race
// Non-goal: do not alter controller JSON schema`,
      kotlin: `// C-I-C-N prompt example for Android:
// Context: SearchViewModel.kt (uses StateFlow + Flow)
// Invariant: cancel prior in-flight query when input changes
// Constraint: debounce 300ms, preserve CancellationException
// Non-goal: do not modify Compose theme or navigation graph`,
      python: `# C-I-C-N prompt example for Python:
# Context: dedupe.py
# Invariant: preserve first occurrence order, treat id case-sensitively
# Constraint: O(n) time, stdlib only, no mutation of input list
# Non-goal: do not add logging or CLI parsing`,
    },
    midSay: `"Let me include the exact method signature and edge cases in my prompt so the AI matches our repo."`,
    seniorSay: `"I'm priming the model with our exact contract, O(n) budget, concurrency invariant, and explicit non-goals so the diff stays small, reviewable, and faithful to the architecture."`,
    labs: [
      {
        id: "l08-lab-1-prompt-validator",
        title: "Lab 1: Build a C-I-C-N Prompt Quality Checker",
        badge: "Prompt Eng",
        badgeClass: "badge-teal",
        filename: "promptChecker.js",
        promptHtml: `<p>Implement <code>auditPrompt(promptText)</code> returning <code>{ score, missing }</code> where each of the 4 C-I-C-N sections is checked (case-insensitive substring match):</p>
          <ul>
            <li><code>"context"</code>: contains <code>"file"</code>, <code>"class"</code>, or <code>".java"</code> / <code>".kt"</code> / <code>".py"</code> / <code>".js"</code></li>
            <li><code>"invariant"</code>: contains <code>"must"</code>, <code>"invariant"</code>, or <code>"reject"</code></li>
            <li><code>"constraint"</code>: contains <code>"o("</code>, <code>"no muta"</code>, or <code>"stdlib"</code> / <code>"atomic"</code></li>
            <li><code>"non-goal"</code>: contains <code>"non-goal"</code>, <code>"do not"</code>, or <code>"don't"</code></li>
          </ul>
          <p><code>score</code> = count of satisfied criteria × 25. <code>missing</code> lists unsatisfied keys in order.</p>`,
        starterCode: `function auditPrompt(promptText) {
  return { score: 0, missing: ["context", "invariant", "constraint", "non-goal"] };
}`,
        exportNames: ["auditPrompt"],
        hints: [
          `Normalize <code>const s = String(promptText || "").toLowerCase();</code> once.`,
          `Use <code>arr.some((tok) =&gt; s.includes(tok))</code> for each of the four checks.`,
        ],
        solutionNote: `Simple rubric validators remind you under interview pressure to never send an under-specified prompt.`,
        solutionCode: `function auditPrompt(promptText) {
  const s = String(promptText || "").toLowerCase();
  const checks = [
    ["context", ["file", "class", ".java", ".kt", ".py", ".js"]],
    ["invariant", ["must", "invariant", "reject"]],
    ["constraint", ["o(", "no muta", "stdlib", "atomic"]],
    ["non-goal", ["non-goal", "do not", "don't"]],
  ];
  const missing = [];
  for (const [key, terms] of checks) {
    if (!terms.some((t) => s.includes(t))) missing.push(key);
  }
  return { score: (4 - missing.length) * 25, missing };
}`,
        tests: [
          { name: "Complete C-I-C-N prompt scores 100", run: ({ auditPrompt }, { assertEq }) => assertEq(auditPrompt("In OrderService.java, must reject negatives. Use atomic update in O(1). Non-goal: rename API."), { score: 100, missing: [] }) },
          { name: "Vague prompt scores 0 with all 4 missing", run: ({ auditPrompt }, { assertEq }) => assertEq(auditPrompt("Fix this code please"), { score: 0, missing: ["context", "invariant", "constraint", "non-goal"] }) },
          { name: "Partial prompt reports exact missing keys", run: ({ auditPrompt }, { assertEq }) => assertEq(auditPrompt("Update feed.kt and do not rename classes"), { score: 50, missing: ["invariant", "constraint"] }) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l08-q1",
        tag: "Prompt Strategy",
        prompt: "Which addition to a prompt prevents the AI from rewriting unrelated files during a live interview?",
        correctIndex: 2,
        summary: "Explicit non-goals keep diffs minimal and protect the clock.",
        options: [
          { text: "Asking the model to write cleaner code", why: "Too vague—often encourages speculative renames and reformatting across unrelated modules." },
          { text: "Repeating the problem statement three separate times", why: "Adds noise without bounding which files or contracts the model may change." },
          { text: "Listing explicit non-goals and exact target filenames", why: "Constrains edit blast radius so every generated line is easy to review and defend." },
          { text: "Requesting every possible design pattern up front", why: "Encourages bloated abstractions that hurt readability and waste interview minutes." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Over-Prompting", q: `"When does spending 3 minutes crafting a perfect prompt hurt more than writing 15 lines manually?"` },
      { title: "Probe 2 · Trade-offs", q: `"How do you tell an AI to preserve your repo's existing style instead of inventing a new framework?"` },
    ],
  },

  // ===================== L09 =====================
  {
    id: "lesson-09",
    num: "09",
    slug: "0009-incremental-decomposition",
    phaseLabel: "Phase 2 · AI Orchestration",
    title: "Incremental Decomposition vs. One-Shot Collapse",
    levelLabel: "Mid L4 + Senior L5",
    lead: "Ask an AI for 250 lines across 4 files and you'll burn 20 minutes debugging invisible mistakes. Slice features into 3 tiny, verifiable vertical steps.",
    sourceHtml: `<a href="https://www.canva.dev/blog/engineering/" target="_blank" rel="noopener">Canva Engineering: Development Phase Guide</a>`,
    conceptHtml: `
      <p>Think in <strong>3 reviewable slices</strong> for every Phase 2 feature:</p>
      <ol>
        <li><strong>Slice 1 — Pure domain logic + unit test:</strong> No DB, no network, no UI. Verify math &amp; invariants first.</li>
        <li><strong>Slice 2 — Persistence / Repository seam:</strong> Wire into JPA/Room/Store with transaction &amp; uniqueness rules.</li>
        <li><strong>Slice 3 — Transport / UI wiring:</strong> Controller/ViewModel error mapping + end-to-end smoke test.</li>
      </ol>`,
    midSay: `"I'll build the pure discount logic first with tests, then hook it into the Spring service and controller."`,
    seniorSay: `"Keeping the core policy pure and framework-free lets me verify every edge case in milliseconds, isolate the AI diff to 30 lines, and defer I/O wiring until the invariant is proven."`,
    labs: [
      {
        id: "l09-lab-1-pure-seam",
        title: "Lab 1: Extract Pure Sliding-Window Quota Logic (Slice 1)",
        badge: "Vertical Slice",
        badgeClass: "badge-teal",
        filename: "quota.js",
        promptHtml: `<p>Write the pure domain helper <code>evaluateQuota(timestampsMs, nowMs, windowMs, limit)</code> (zero globals, zero mutation) returning <code>{ allowed, retryAfterMs, keptTimestamps }</code>:</p>
          <ul>
            <li>Keep only timestamps strictly inside the active window: <code>nowMs - t &lt; windowMs</code> (also ignore future timestamps &gt; <code>nowMs</code>? Keep them? No—only valid <code>t &lt;= nowMs &amp;&amp; nowMs - t &lt; windowMs</code>).</li>
            <li>If <code>kept.length &gt;= limit</code>, block: <code>allowed: false</code> and <code>retryAfterMs = Math.max(0, windowMs - (nowMs - oldestKept))</code>.</li>
            <li>Otherwise allow and append <code>nowMs</code> to <code>keptTimestamps</code> (sorted ascending).</li>
          </ul>`,
        starterCode: `function evaluateQuota(timestampsMs, nowMs, windowMs, limit) {
  return { allowed: true, retryAfterMs: 0, keptTimestamps: [] };
}`,
        exportNames: ["evaluateQuota"],
        hints: [
          `Filter valid active timestamps, then sort ascending: <code>.sort((a, b) =&gt; a - b)</code>.`,
          `When <code>limit &lt;= 0</code>, return <code>{ allowed: false, retryAfterMs: windowMs, keptTimestamps: active }</code>.`,
        ],
        solutionNote: `Pure functions like this are trivial to unit-test without spinning up Spring Boot or Android emulators.`,
        solutionCode: `function evaluateQuota(timestampsMs, nowMs, windowMs, limit) {
  const active = timestampsMs
    .filter((t) => t <= nowMs && nowMs - t < windowMs)
    .sort((a, b) => a - b);

  if (limit <= 0) {
    return { allowed: false, retryAfterMs: windowMs, keptTimestamps: active };
  }
  if (active.length >= limit) {
    const oldest = active[0];
    return {
      allowed: false,
      retryAfterMs: Math.max(0, windowMs - (nowMs - oldest)),
      keptTimestamps: active,
    };
  }
  return { allowed: true, retryAfterMs: 0, keptTimestamps: [...active, nowMs] };
}`,
        tests: [
          { name: "Allows requests up to limit and records timestamp", run: ({ evaluateQuota }, { assertEq }) => assertEq(evaluateQuota([100, 200], 300, 1000, 3), { allowed: true, retryAfterMs: 0, keptTimestamps: [100, 200, 300] }) },
          { name: "Blocks at limit and calculates exact retryAfterMs", run: ({ evaluateQuota }, { assertEq }) => assertEq(evaluateQuota([100, 200, 300], 400, 1000, 3), { allowed: false, retryAfterMs: 700, keptTimestamps: [100, 200, 300] }) },
          { name: "Evicts expired timestamps at exact boundary (now - t === windowMs)", run: ({ evaluateQuota }, { assertEq }) => assertEq(evaluateQuota([0, 200, 300], 1000, 1000, 3), { allowed: true, retryAfterMs: 0, keptTimestamps: [200, 300, 1000] }) },
          { name: "Does not mutate input array", run: ({ evaluateQuota }, { assertEq }) => {
            const input = [300, 100];
            evaluateQuota(input, 400, 1000, 3);
            assertEq(input, [300, 100]);
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l09-q1",
        tag: "Decomposition",
        prompt: "You need to add a new rate-limited endpoint in Spring Boot using AI. Which slicing order reduces debugging risk most?",
        correctIndex: 1,
        summary: "Separate pure logic from framework and I/O plumbing.",
        options: [
          { text: "Generate controller, entity, migration, and tests in one shot", why: "Creates a sprawling diff where framework errors mask domain logic bugs." },
          { text: "Test pure quota helper first then wire service layer", why: "Proves tricky window boundaries in milliseconds before adding HTTP or database complexity." },
          { text: "Style the JSON response format before choosing data structures", why: "Cosmetic formatting before core invariants wastes critical Phase 2 minutes." },
          { text: "Copy an entire third-party gateway repository into the project", why: "Adds massive unused complexity and code you cannot defend under probing." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Vertical vs Horizontal", q: `"If the interviewer cuts time short at minute 40, why does incremental slicing leave you with a passing submission?"` },
      { title: "Probe 2 · Clock Injection", q: `"How does keeping evaluateQuota pure make your Spring JUnit / Kotlin tests 100x faster?"` },
    ],
  },

  // ===================== L10 =====================
  {
    id: "lesson-10",
    num: "10",
    slug: "0010-recovering-from-ai-hallucinations",
    phaseLabel: "Phase 2 · AI Orchestration",
    title: "Recovering from AI Hallucinations & Wrong-Track Loops",
    levelLabel: "Senior L5 Focus",
    lead: "Every strong engineer hits a moment where the AI invents a fake Spring method, deprecated Android API, or circular fix. Know the 2-strike recovery rule.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Prompt 4: Recovery Template</a>`,
    conceptHtml: `
      <p><strong>The 2-Strike Rule:</strong> If the AI fails to fix the same defect after <strong>two</strong> follow-up prompts, <strong>STOP</strong>. Polluted chat context causes the model to double down on its own mistake.</p>
      <ol>
        <li>Narrate calmly: <em>"The assistant is looping on a stale assumption—I'm resetting scope."</em></li>
        <li>Paste only the <strong>exact failing assertion</strong> (expected vs. actual) + minimal function.</li>
        <li>Or take the keyboard directly for 60 seconds and write the crisp fix yourself—interviewers <strong>love</strong> seeing real ownership when the tool stumbles.</li>
      </ol>`,
    langTabs: {
      java: `// Common LLM hallucination: inventing Spring Data methods or wrong imports
// Always verify against compiler output / actual class interface on screen!
// Example: List.of(...) is immutable — AI calling .add() throws UnsupportedOperationException`,
      kotlin: `// Common LLM hallucination: mixing deprecated ViewModel/Compose APIs
// e.g. inventing collectAsStateWithLifecycle params or swallowing CancellationException`,
      python: `# Common LLM hallucination: Python 3.12 stdlib calls in a 3.9 runtime!
# e.g. datetime.UTC (added in 3.11) fails in Python 3.9 — use datetime.timezone.utc`,
    },
    midSay: `"The AI suggestion isn't matching our JDK/Python version, so I'll check the real error and fix that line myself."`,
    seniorSay: `"Two iterations confirmed the model is stuck in a polluted context loop. I'm discarding that branch, isolating the minimal failing assertion, and implementing the fix directly to protect our time budget."`,
    labs: [
      {
        id: "l10-lab-1-hallucinated-fix",
        title: "Lab 1: Rescue a Broken AI 'Fix' for Case-Insensitive Grouping",
        badge: "Recovery Drill",
        badgeClass: "badge-rust",
        filename: "grouping.js",
        promptHtml: `<p>An AI tried to fix <code>groupByTag(items)</code> to group tags case-insensitively and return a plain object mapping <code>lowerTag -&gt; sorted unique ids[]</code>, but introduced three classic bugs (case mismatch, duplicates, unsorted output, plus prototype pollution risk for tag <code>"__proto__"</code> / <code>"constructor"</code>). Rescue it cleanly using a <code>Map</code> converted via <code>Object.fromEntries</code> — wait, for strict key safety even <code>"constructor"</code> works cleanly if you create <code>Object.create(null)</code> or inspect own properties! Let's return a <code>Object.create(null)</code> object OR a plain object? Return <code>Object.create(null)</code> so even <code>"__proto__"</code> is stored safely as a regular key, and we'll check keys via <code>Object.keys</code> &amp; property access.</p>`,
        starterCode: `function groupByTag(items) {
  const groups = {};
  for (const item of items) {
    const key = item.tag.trim();
    if (!groups[key]) groups[key] = [];
    groups[key].push(item.id);
  }
  return groups;
}`,
        exportNames: ["groupByTag"],
        hints: [
          `Use a <code>Map</code> of <code>lowerTag -&gt; Set(ids)</code> internally so <code>"constructor"</code> and <code>"__proto__"</code> can never collide with <code>Object.prototype</code>.`,
          `Build output with <code>const out = Object.create(null);</code> and assign <code>out[tag] = Array.from(set).sort();</code>.`,
        ],
        solutionNote: `Using <code>Map</code> + <code>Set</code> internally eliminates prototype collisions, duplicate IDs, and case-drift bugs in one clean sweep.`,
        solutionCode: `function groupByTag(items) {
  const map = new Map();
  for (const item of items) {
    if (!item || typeof item.tag !== "string") continue;
    const key = item.tag.trim().toLowerCase();
    if (!key) continue;
    if (!map.has(key)) map.set(key, new Set());
    map.get(key).add(item.id);
  }
  const out = Object.create(null);
  for (const [k, set] of map.entries()) {
    out[k] = Array.from(set).sort();
  }
  return out;
}`,
        tests: [
          { name: "Groups case-insensitively, deduplicates, and sorts IDs", run: ({ groupByTag }, { assertEq }) => {
            const res = groupByTag([
              { id: "b", tag: " Kotlin " },
              { id: "a", tag: "kotlin" },
              { id: "a", tag: "KOTLIN" },
              { id: "c", tag: "Java" },
            ]);
            assertEq(res["kotlin"], ["a", "b"]);
            assertEq(res["java"], ["c"]);
          }},
          { name: "Handles prototype keys like 'constructor' and '__proto__' safely", run: ({ groupByTag }, { assertEq }) => {
            const res = groupByTag([
              { id: "x", tag: "constructor" },
              { id: "y", tag: "__proto__" },
            ]);
            assertEq(res["constructor"], ["x"]);
            assertEq(res["__proto__"], ["y"]);
          }},
          { name: "Ignores blank tags cleanly", run: ({ groupByTag }, { assertEq }) => assertEq(Object.keys(groupByTag([{ id: "1", tag: "   " }])), []) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l10-q1",
        tag: "AI Recovery",
        prompt: "Your AI assistant failed to resolve a Python `TypeError` twice in a row inside a long chat thread. What is your best next move?",
        correctIndex: 3,
        summary: "Resetting context or taking the wheel protects both correctness and clock.",
        options: [
          { text: "Switch randomly between four models asking the same thing", why: "Burns minutes while repeating the exact same under-specified prompt." },
          { text: "Keep typing 'try again' until the model guesses right", why: "Shows helplessness and pollutes Prompt Playback with blind retry loops." },
          { text: "Comment out the failing code path and move onward", why: "Breaks the feature contract and guarantees failing hidden evaluation tests." },
          { text: "Discard the loop and inspect the minimal error directly", why: "Demonstrates engineering ownership and isolates the exact type mismatch immediately." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Version Awareness", q: `"Why do LLMs frequently generate Java 21 / Python 3.12 syntax that breaks on older interview runtimes?"` },
      { title: "Probe 2 · Composure", q: `"How does staying calm and saying 'let me take the keyboard' actually score points with a Senior interviewer?"` },
    ],
  },
];
