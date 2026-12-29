/* Phase 0 (L02-L03), Phase 1 (L04-L07), Phase 2 (L08-L10) — Upgraded 2027 Benchmark Edition */
module.exports = [
  // ===================== L02 =====================
  {
    id: "lesson-02",
    num: "02",
    slug: "0002-platform-mechanics-and-prompt-playback",
    phaseLabel: "Phase 0 · Foundations",
    title: "Platform Mechanics, Prompt Playback & Agentic Hunk Control",
    levelLabel: "Mid L4 + Senior L5",
    lead: "CoderPad, HackerRank, and 2027 BYOE screens record your prompts, paste sizes, agent hunks, and test runs. Master Ask/Plan/Edit discipline and hunk-by-hunk diff control.",
    sourceHtml: `<a href="https://coderpad.io/resources/docs/for-candidates/interview-preparation/" target="_blank" rel="noopener">CoderPad Interview &amp; Playback Docs</a>`,
    conceptHtml: `
      <p>After a live AI-assisted round, interviewers and hiring committees don't just see your final passing code—they replay your <strong>Prompt Playback</strong> timeline: when you first opened AI, whether you read existing files and tests beforehand, how large each diff was, and whether you verified every hunk before moving on.</p>
      <p>In 2027, two distinct platform environments dominate Mid and Senior loops, and each demands deliberate steering hygiene:</p>
      <ul>
        <li><strong>Sandboxed Chat/Assist Pads (Meta CoderPad, HackerRank, Google Gemini):</strong> Start in <em>Ask</em> mode to map unfamiliar classes without touching code, move to <em>Plan</em> mode to confirm a 2–3 step strategy, and apply <em>Edit</em> changes in slices under 40 lines.</li>
        <li><strong>2027 Agentic BYOE Screens (Canva, Shopify, Cursor / Claude Code / Android Studio Gemini Agent):</strong> Never let an IDE agent edit 6 files unsupervised! Pin explicit target filenames, inspect each proposed hunk line-by-line, reject speculative refactors out loud, and run your test suite after every accepted hunk.</li>
        <li><strong>Transparency Rule:</strong> Keep your AI chat and test runner visibly open on the shared screen—hiding prompts on a second monitor destroys interviewer trust and forfeits positive steering credit.</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">prefs.js · Unsupervised AI Hunk (3 silent defects in 10 lines)</span>
          <span class="badge badge-rust">Reject Hunk</span>
        </div>
        <pre><code><span class="tok-kw">function</span> <span class="tok-fn">mergeNotificationPrefs</span>(defaults, overrides) {
<span class="tok-bad">  <span class="tok-kw">const</span> out = defaults; <span class="tok-cmt">// Bug 1: aliases &amp; mutates caller's defaults object!</span></span>
  <span class="tok-kw">for</span> (<span class="tok-kw">const</span> key <span class="tok-kw">of</span> Object.keys(overrides || {})) {
<span class="tok-bad">    <span class="tok-cmt">// Bug 2: <code>||</code> overwrites valid <code>false</code> (muted) or <code>0</code> with true/default!</span></span>
<span class="tok-bad">    out[key] = overrides[key] || defaults[key];</span>
  }
<span class="tok-good">  <span class="tok-cmt">// Fix: shallow-copy defaults, reject unknown keys, and assign overrides[key] directly</span></span>
  <span class="tok-kw">return</span> out;
}</code></pre>
        <div class="code-caption">
          <strong>Why hunk review catches this in 15 seconds:</strong> When a user turns push notifications <code>false</code>, <code>false || true</code> evaluates back to <code>true</code>—silently ignoring the user's opt-out while mutating the shared <code>defaults</code> singleton!
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Android Studio / Cursor BYOE: scope agent hunk to ONE ViewModel state reducer
// Prompt: "Update ONLY applyPrefOverride in SettingsViewModel.kt; preserve false booleans."
data class NotifPrefs(val pushEnabled: Boolean = true, val quietHoursStart: Int = 22)

fun applyOverride(base: NotifPrefs, pushOverride: Boolean?, quietOverride: Int?): NotifPrefs =
    base.copy(
        pushEnabled = pushOverride ?: base.pushEnabled, // ?: preserves explicit false!
        quietHoursStart = quietOverride ?: base.quietHoursStart
    )`,
      java: `// Spring Boot: explicit null check preserves valid false and 0 overrides
public record PrefPatch(Boolean pushEnabled, Integer maxDailyDigests) {}

public UserPrefs applyPatch(UserPrefs current, PrefPatch patch) {
    boolean push = patch.pushEnabled() != null ? patch.pushEnabled() : current.pushEnabled();
    int limit = patch.maxDailyDigests() != null ? patch.maxDailyDigests() : current.maxDailyDigests();
    if (limit < 0) throw new IllegalArgumentException("Invalid negative digest limit");
    return new UserPrefs(push, limit);
}`,
      python: `# Python: check key membership / is not None, NEVER or on booleans or ints!
def merge_prefs(defaults: dict, overrides: dict) -> dict:
    unknown = set(overrides) - set(defaults)
    if unknown:
        raise ValueError(f"Invalid unknown preference keys: {sorted(unknown)}")
    merged = dict(defaults)  # fresh copy
    for k, val in overrides.items():
        if val is not None:
            merged[k] = val
    return merged`,
    },
    juniorTrap: `"I let Cursor's agent auto-apply changes across 5 files and hit Run without reading the diff first."`,
    midSay: `"I'll use Ask mode to check how preferences flow into the repository first, then apply a small diff and run tests."`,
    seniorSay: `"To keep our diff reviewable, I'm constraining the assistant to this single reducer, auditing falsy-boolean and mutation edge cases before accepting the hunk, and verifying with a unit test."`,
    labs: [
      {
        id: "l02-lab-1-diff-audit",
        title: "Lab 1: Audit & Fix an AI-Generated Notification Preference Merger",
        badge: "Hunk Audit",
        badgeClass: "badge-teal",
        filename: "prefs.js",
        promptHtml: `<p>An IDE assistant generated a buggy <code>mergeNotificationPrefs(defaults, overrides)</code> hunk. Fix all 3 defects so that:</p>
          <ul>
            <li>Return a <strong>brand-new plain object</strong> without mutating <code>defaults</code> or <code>overrides</code>.</li>
            <li>If <code>overrides</code> is <code>null</code> or <code>undefined</code>, return a shallow copy of <code>defaults</code>.</li>
            <li>If <code>overrides</code> contains any key <strong>not present as an own property on <code>defaults</code></strong>, throw an <code>Error</code> mentioning <code>"invalid"</code>.</li>
            <li>Preserve explicit falsy values (<code>false</code>, <code>0</code>, <code>""</code>) when provided in <code>overrides</code>; only fall back to <code>defaults[key]</code> when <code>overrides[key] === undefined</code>.</li>
          </ul>`,
        starterCode: `function mergeNotificationPrefs(defaults, overrides) {
  // Buggy AI hunk: mutates defaults, drops falsy false/0, ignores unknown keys!
  const out = defaults;
  for (const key of Object.keys(overrides || {})) {
    out[key] = overrides[key] || defaults[key];
  }
  return out;
}`,
        exportNames: ["mergeNotificationPrefs"],
        hints: [
          `Start with a fresh shallow copy: <code>const out = { ...defaults };</code> and return <code>out</code> early if <code>!overrides</code>.`,
          `Validate every key in <code>Object.keys(overrides)</code> with <code>Object.prototype.hasOwnProperty.call(defaults, key)</code>; if missing, <code>throw new Error("Invalid unknown preference key: " + key)</code>.`,
          `Assign <code>if (overrides[key] !== undefined) out[key] = overrides[key];</code> so <code>false</code> and <code>0</code> stay intact!`,
        ],
        solutionNote: `Clean hunk audit: zero caller mutation, strict schema key check, and <code>!== undefined</code> preserving valid <code>false</code> and <code>0</code> settings.`,
        solutionCode: `function mergeNotificationPrefs(defaults, overrides) {
  const out = { ...defaults };
  if (overrides === null || overrides === undefined) return out;

  for (const key of Object.keys(overrides)) {
    if (!Object.prototype.hasOwnProperty.call(defaults, key)) {
      throw new Error("Invalid unknown preference key: " + key);
    }
    if (overrides[key] !== undefined) {
      out[key] = overrides[key];
    }
  }
  return out;
}`,
        tests: [
          {
            name: "Preserves explicit false and 0 overrides without falling back to defaults",
            run: ({ mergeNotificationPrefs }, { assertEq }) => {
              const res = mergeNotificationPrefs(
                { push: true, maxDaily: 5, label: "All" },
                { push: false, maxDaily: 0, label: "" }
              );
              assertEq(res, { push: false, maxDaily: 0, label: "" });
            },
          },
          {
            name: "Falls back cleanly when override property is undefined or overrides is null",
            run: ({ mergeNotificationPrefs }, { assertEq }) => {
              const base = { push: true, maxDaily: 5 };
              assertEq(mergeNotificationPrefs(base, { push: undefined }), { push: true, maxDaily: 5 });
              assertEq(mergeNotificationPrefs(base, null), { push: true, maxDaily: 5 });
            },
          },
          {
            name: "Does NOT mutate caller defaults object in place",
            run: ({ mergeNotificationPrefs }, { assertEq }) => {
              const base = { push: true, maxDaily: 5 };
              mergeNotificationPrefs(base, { push: false });
              assertEq(base, { push: true, maxDaily: 5 });
            },
          },
          {
            name: "Rejects unknown typo keys in overrides with invalid error",
            run: ({ mergeNotificationPrefs }, { assertThrows }) => {
              assertThrows(
                () => mergeNotificationPrefs({ push: true }, { psuhTypo: false }),
                "invalid"
              );
            },
          },
        ],
      },
    ],
    quizzes: [
      {
        id: "l02-q1",
        tag: "Playback Hygiene",
        prompt: "In a CoderPad AI Assist round with Ask, Plan, and Edit modes, which workflow builds the strongest playback signal?",
        correctIndex: 1,
        summary: "Read and plan before letting the model modify workspace files.",
        options: [
          { text: "Edit files first then ask AI for explanations", why: "Reverses engineering ownership and looks like blind delegation before understanding the repo." },
          { text: "Ask context first, plan, then apply scoped edits", why: "Shows deliberate repo comprehension, explicit architecture planning, and reviewable minimal diffs." },
          { text: "Paste external solutions straight into the main file", why: "Triggers integrity flags in playback logs and skips the collaborative signal graded." },
          { text: "Skip running tests until the final closing minute", why: "Defers bug discovery until you have zero clock budget left to diagnose failures." },
        ],
      },
      {
        id: "l02-q2",
        tag: "2027 Agentic BYOE",
        prompt: "During a 2027 Canva or Shopify BYOE round using Cursor or Android Studio Gemini Agent, what earns the highest trust?",
        correctIndex: 2,
        summary: "Scope agents to single-file hunks and verify with visible tests.",
        options: [
          { text: "Hide your AI chat panel on another monitor", why: "Looks deceptive on screen-share and hides your prompt-engineering judgment from the interviewer." },
          { text: "Let the agent rewrite eight files at once", why: "Unbounded multi-file agent runs create sprawling diffs you cannot audit or defend." },
          { text: "Pin one target file and test every hunk", why: "Keeps each diff under 40 lines so you catch subtle defects immediately." },
          { text: "Stay silent for ten minutes while generating code", why: "Dead air leaves the interviewer blind to your invariants and trade-off reasoning." },
        ],
      },
      {
        id: "l02-q3",
        tag: "Kotlin / API Boundaries",
        prompt: "Which constraint is highest value when prompting AI to add a Kotlin ViewModel reducer or Spring Boot endpoint?",
        correctIndex: 0,
        summary: "Explicit immutability and non-goals prevent repo-wide churn.",
        options: [
          { text: "Emit immutable state and avoid touching other files", why: "Prevents Compose/caller mutation bugs while bounding the edit blast radius cleanly." },
          { text: "Refactor the entire project folder structure for cleanliness", why: "Invites massive unrequested churn across imports and burns half the interview clock." },
          { text: "Remove existing input checks so code stays short", why: "Strips boundary safety that interviewers deliberately probe in follow-up tests." },
          { text: "Upgrade every library version inside the build script", why: "Risks breaking compilation and wastes precious minutes on dependency conflicts." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Replay Story", q: `"If a hiring committee replays your Prompt Playback tomorrow, what do your first 3 prompts prove about your seniority?"` },
      { title: "Probe 2 · Rejecting an Agent Hunk", q: `"How should you narrate out loud when Cursor or Gemini suggests a 120-line multi-file diff you don't fully trust?"` },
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
    lead: "LLMs solve crisp specs in seconds—so 2027 interviewers intentionally leave requirements ambiguous. Pin down the 5 ambiguity dimensions before writing a single line.",
    sourceHtml: `<a href="https://www.canva.dev/blog/engineering/ai-interview-success-an-interviewers-inside-guide/" target="_blank" rel="noopener">Canva Engineering: Planning Phase Inside Guide</a>`,
    conceptHtml: `
      <p>The fastest way to get down-leveled from Senior (L5) to Mid (L4)—or rejected outright—is prompting an AI to build a fast, polished implementation of the <strong>wrong business contract</strong>. When an interviewer gives a short prompt like <em>"Add promo code support to checkout,"</em> the ambiguity is not an accident; it is the test.</p>
      <p>Spend 90 to 150 seconds clarifying the <strong>5 Ambiguity Dimensions</strong> and stating explicit non-goals:</p>
      <ul>
        <li><strong>1. Numeric &amp; Boundary Rules:</strong> Integer minor units (cents) vs. decimals? Floor vs. half-even rounding? Inclusive or half-open bounds?</li>
        <li><strong>2. Failure &amp; Invalid Inputs:</strong> Return a typed Kotlin <code>sealed interface</code> failure / HTTP 400, or clamp silently?</li>
        <li><strong>3. State &amp; Idempotency:</strong> What happens when the user taps "Apply Coupon" twice on a flaky cellular connection?</li>
        <li><strong>4. Ordering &amp; Concurrency:</strong> If two discounts stack, does percentage apply before or after fixed-cent credit?</li>
        <li><strong>5. Explicit Non-Goals:</strong> State what you are <em>deferring</em> (e.g., <em>"For Phase 1 I'll keep single-currency USD cents and defer FX conversion"</em>).</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">Pricing.kt · Ambiguous Float Draft vs. Senior Integer-Cent Contract</span>
          <span class="badge badge-plum">Spec Audit</span>
        </div>
        <pre><code><span class="tok-cmt">// Unscoped AI output: binary float drift + negative total possible!</span>
<span class="tok-bad">fun applyPromo(price: Double, pct: Double, flatOff: Double): Double =</span>
<span class="tok-bad">    price * (1.0 - pct) - flatOff // 19.99 * 0.85 = 16.991500000000002; can go &lt; 0!</span>

<span class="tok-cmt">// Scoped Senior contract: integer cents, floor rounding, clamped at 0</span>
<span class="tok-good">fun applyPromoCents(subtotalCents: Long, pctOff: Int, maxOffCents: Long): Long {</span>
<span class="tok-good">    require(subtotalCents &gt;= 0 &amp;&amp; pctOff in 0..100 &amp;&amp; maxOffCents &gt;= 0) { "Invalid promo" }</span>
<span class="tok-good">    val discount = minOf((subtotalCents * pctOff) / 100L, maxOffCents, subtotalCents)</span>
<span class="tok-good">    return subtotalCents - discount</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Rubric signal:</strong> Locking down <code>Long</code> minor units and floor clamping in 60 seconds prevents floating-point drift and negative-charge vulnerabilities before a single test is written.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Kotlin sealed interface makes every checkout outcome explicit to Compose UI
sealed interface PromoOutcome {
    data class Applied(val finalCents: Long, val savedCents: Long) : PromoOutcome
    data class Rejected(val reason: String) : PromoOutcome
}

fun evaluatePromo(subtotalCents: Long, pctOff: Int, maxOffCents: Long): PromoOutcome {
    if (subtotalCents < 0 || pctOff !in 0..100 || maxOffCents < 0) {
        return PromoOutcome.Rejected("Invalid discount parameters")
    }
    val saved = minOf((subtotalCents * pctOff) / 100L, maxOffCents, subtotalCents)
    return PromoOutcome.Applied(finalCents = subtotalCents - saved, savedCents = saved)
}`,
      java: `// Java record enforces domain invariants right inside the compact constructor
public record MoneyCents(long amountCents, String currencyCode) {
    public MoneyCents {
        Objects.requireNonNull(currencyCode, "currencyCode required");
        if (amountCents < 0) throw new IllegalArgumentException("Negative amountCents");
    }
}`,
      python: `# Pin down exact invariants in a 3-line docstring before prompting AI
def apply_coupon(subtotal_cents: int, pct_off: int, max_off_cents: int) -> int:
    """Integer floor discount in minor units, clamped to [0, min(subtotal, max_off)]."""
    if subtotal_cents < 0 or not (0 <= pct_off <= 100) or max_off_cents < 0:
        raise ValueError("Invalid discount inputs")
    discount = min((subtotal_cents * pct_off) // 100, max_off_cents, subtotal_cents)
    return subtotal_cents - discount`,
    },
    juniorTrap: `"I didn't ask about currency types or caps—I just let the AI pick Double and started coding the UI."`,
    midSay: `"Before coding, should discounts round down to the nearest cent, and should we cap the total at zero?"`,
    seniorSay: `"Let me confirm three invariants upfront: amounts are integer cents, percentage discounts floor rather than round, and duplicate applies are idempotent. Non-goal for Phase 1: multi-currency FX."`,
    labs: [
      {
        id: "l03-lab-1-coupon-spec",
        title: "Lab 1: Implement Exact Integer Coupon Spec (Zero Float Drift)",
        badge: "Spec → Code",
        badgeClass: "badge-plum",
        filename: "pricing.js",
        promptHtml: `<p>Implement <code>applyCoupon(subtotalCents, coupon)</code> where <code>coupon</code> is <code>{ pctOff, maxOffCents }</code> following strict financial invariants:</p>
          <ul>
            <li>All three numbers must be safe integers with <code>subtotalCents &gt;= 0</code>, <code>0 &lt;= pctOff &lt;= 100</code>, and <code>maxOffCents &gt;= 0</code>; otherwise throw an <code>Error</code> mentioning <code>"invalid"</code>.</li>
            <li>Compute percentage discount using <strong>integer floor math</strong> (<code>Math.floor((subtotalCents * pctOff) / 100)</code>)—avoid float multipliers like <code>pctOff / 100</code>!</li>
            <li>Cap discount by both <code>maxOffCents</code> and <code>subtotalCents</code>. Return <code>{ finalCents, discountCents }</code>.</li>
          </ul>`,
        starterCode: `function applyCoupon(subtotalCents, coupon) {
  // Watch out for float drift and missing boundary validation!
  const discount = subtotalCents * (coupon.pctOff / 100);
  return { finalCents: subtotalCents - discount, discountCents: discount };
}`,
        exportNames: ["applyCoupon"],
        hints: [
          `Guard <code>!coupon</code> first, then check <code>Number.isSafeInteger(...)</code> and range bounds on <code>subtotalCents</code>, <code>coupon.pctOff</code>, and <code>coupon.maxOffCents</code>.`,
          `Multiply integers first: <code>const raw = Math.floor((subtotalCents * coupon.pctOff) / 100);</code>, then clamp via <code>Math.min(raw, coupon.maxOffCents, subtotalCents)</code>.`,
        ],
        solutionNote: `Multiplying integers before dividing by 100 avoids IEEE-754 float drift (like <code>1999 * 0.15 = 299.84999999999997</code>) and maps 1:1 to Kotlin <code>Long</code> and Python <code>//</code>.`,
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
          { name: "Rejects floats, negatives, null coupon, and pct > 100", run: ({ applyCoupon }, { assertThrows }) => {
            assertThrows(() => applyCoupon(100.5, { pctOff: 10, maxOffCents: 500 }), "invalid");
            assertThrows(() => applyCoupon(1000, { pctOff: 120, maxOffCents: 500 }), "invalid");
            assertThrows(() => applyCoupon(-1, { pctOff: 10, maxOffCents: 500 }), "invalid");
            assertThrows(() => applyCoupon(1000, null), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l03-q1",
        tag: "Senior Scoping",
        prompt: "You receive a vague Phase 2 prompt: 'Add promo code support to checkout.' Which first move shows Senior L5 judgment?",
        correctIndex: 3,
        summary: "Clarifying domain invariants upfront avoids expensive mid-round rewrites.",
        options: [
          { text: "Build global tax tables before asking questions", why: "Speculative over-engineering burns 20 minutes on features nobody asked for." },
          { text: "Let language models invent business rules silently", why: "Hands product ownership to the model and almost guarantees mismatched edge cases." },
          { text: "Draft a massive design doc before implementation", why: "Overkill for a 60-minute round; aim for a crisp 90-second verbal contract." },
          { text: "Confirm rounding, stacking, caps, and non-goals first", why: "Locks down exact invariants and bounds Phase 2 scope in under two minutes." },
        ],
      },
      {
        id: "l03-q2",
        tag: "Money Math",
        prompt: "Why do Senior Android, Java, and Python interviewers reject `Double` or `float` for monetary balances?",
        correctIndex: 1,
        summary: "Binary floating point cannot represent base-10 fractions like 0.10 or 0.20 exactly.",
        options: [
          { text: "Binary floats overflow above one million dollars", why: "IEEE-754 double holds up to ~10^308; decimal representation accuracy is the defect." },
          { text: "Binary floats cause silent decimal rounding drift", why: "0.1 + 0.2 equals 0.30000000000000004, breaking ledger conservation and cent reconciliation." },
          { text: "Mobile CPUs stall when multiplying floating numbers", why: "Modern ARM/x86 FPUs execute float math in nanoseconds; precision is the issue." },
          { text: "JSON parsers strip decimal points during transport", why: "JSON preserves numeric text; binary float conversion in memory introduces the drift." },
        ],
      },
      {
        id: "l03-q3",
        tag: "Kotlin Domain Modeling",
        prompt: "Why does returning a Kotlin `sealed interface` outperform throwing generic exceptions for expected promo rejections on Android?",
        correctIndex: 0,
        summary: "Sealed outcomes force exhaustive compile-time UI handling without exception overhead.",
        options: [
          { text: "Compiler enforces exhaustive handling across UI states", why: "Kotlin's `when` checks every branch at compile time so rejected promos never crash Compose." },
          { text: "Sealed types bypass every Android memory limit", why: "Object allocation still uses normal heap memory; type safety is the real benefit." },
          { text: "Exceptions cannot carry string messages in Kotlin", why: "Kotlin exceptions carry messages normally, but unchecked throws are easy for callers to miss." },
          { text: "Sealed interfaces automatically retry failed HTTP calls", why: "Retry policy lives in your repository or WorkManager layer, not in the type declaration." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Non-Goal Discipline", q: `"Name two features you deliberately declared out-of-scope for Phase 1 and explain how that protected your clock."` },
      { title: "Probe 2 · Stacking Order", q: `"If Phase 3 adds both a 20% promo AND a $5 credit, why must you clarify application order before coding?"` },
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
    lead: "Meta CoderPad and Google Gemini Code Comprehension rounds drop you into an unfamiliar 8–20 file project. Map tests, entry points, and state in 240 seconds.",
    sourceHtml: `<a href="https://www.hellointerview.com/practice/ai-coding" target="_blank" rel="noopener">Hello Interview: Multi-File Repo Practice</a>`,
    conceptHtml: `
      <p>Junior candidates panic when dropped into an unfamiliar 15-file codebase: they either open files alphabetically or paste the problem prompt directly into chat without looking at a single class. Senior engineers treat unfamiliar repositories systematically using the <strong>T-E-S-T 4-Minute Protocol</strong>:</p>
      <ol>
        <li><strong>T — Tests First (60s):</strong> Run the existing test runner immediately. Failing assertions reveal the exact expected API contract, sample inputs, and failure symptom.</li>
        <li><strong>E — Entry Point (60s):</strong> Open the top-level caller (Android <code>ViewModel</code> / Compose route, Spring <code>@RestController</code>, or Python handler) to see how external inputs enter.</li>
        <li><strong>S — State &amp; Source of Truth (60s):</strong> Inspect where truth lives—Room <code>@Entity</code> / <code>@Dao</code>, JPA entities, or in-memory maps/caches.</li>
        <li><strong>T — Trace One Failing Input (60s):</strong> Follow one failing test case end-to-end across module boundaries and note the blast radius before prompting AI.</li>
      </ol>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">Triage Trace · Blind File Edit vs. Blast-Radius Check</span>
          <span class="badge badge-teal">Repo Navigation</span>
        </div>
        <pre><code><span class="tok-cmt">// Trap: changing PriceRepo.getUnitPrice() return unit from cents to dollars</span>
<span class="tok-bad">fun getUnitPrice(sku: String): Double = db.lookupCents(sku) / 100.0</span>
<span class="tok-bad">// Fixes CartScreen display, but silently breaks CheckoutService &amp; TaxAuditWorker!</span>

<span class="tok-cmt">// T-E-S-T Fix: keep repository contract in Long cents; format only at UI edge</span>
<span class="tok-good">fun getUnitPriceCents(sku: String): Long = db.lookupCents(sku)</span>
<span class="tok-good">// UI formatter converts cents -&gt; "$19.99" without breaking upstream callers!</span></code></pre>
        <div class="code-caption">
          <strong>Why mapping upstream callers matters:</strong> Mutating a shared leaf repository method to fix one screen often breaks two sibling services that depend on the original invariant.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Android 4-minute triage path:
// 1. FeedViewModelTest.kt -> 2. FeedViewModel.kt -> 3. FeedRepository.kt -> 4. FeedDao.kt (Room SSOT)
@Dao
interface FeedDao {
    @Query("SELECT * FROM posts ORDER BY createdAtMs DESC, id DESC")
    fun observeFeed(): Flow<List<PostEntity>> // Check sort order & uniqueness constraint here!
}`,
      java: `// Spring Boot 4-minute triage path:
// 1. OrderIntegrationTest -> 2. OrderController -> 3. OrderService (@Transactional?) -> 4. OrderRepository
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService orderService; // Trace straight from failing test endpoint into service
    public OrderController(OrderService orderService) { this.orderService = orderService; }
}`,
      python: `# Python service 4-minute triage path:
# 1. tests/test_checkout.py -> 2. routes.py -> 3. services/pricing.py -> 4. store/models.py
def create_order_handler(payload: dict, repo: OrderRepo) -> dict:
    # Check module globals, mutable defaults, and store transaction boundaries
    return process_checkout(payload, repo)`,
    },
    juniorTrap: `"I opened every file from top to bottom in the sidebar and spent 14 minutes reading boilerplate DTOs."`,
    midSay: `"I'll run the test suite first to see what fails, then trace from the ViewModel or Controller down to storage."`,
    seniorSay: `"I'm running T-E-S-T triage: execute failing tests first, trace the entry point into source-of-truth storage, and check reverse callers so our fix has zero unintended blast radius."`,
    labs: [
      {
        id: "l04-lab-1-call-graph",
        title: "Lab 1: Trace Upstream Blast Radius Across a Cyclic Module Graph",
        badge: "Repo Triage",
        badgeClass: "badge-teal",
        filename: "triage.js",
        promptHtml: `<p>Given a dependency map <code>deps</code> (plain object mapping <code>moduleName -&gt; importedModuleNames[]</code>) and an array of broken leaf modules <code>brokenList</code>, return all impacted modules (both the broken modules and every upstream module that directly or transitively depends on them), sorted alphabetically. Guard cleanly against <strong>circular dependencies</strong>!</p>`,
        starterCode: `function findImpactedModules(deps, brokenList) {
  // Build reverse dependency graph and traverse safely even when cycles exist
  return [];
}`,
        exportNames: ["findImpactedModules"],
        hints: [
          `Build a reverse adjacency <code>Map</code> where each imported <code>child</code> points to an array of <code>parent</code> importers.`,
          `Seed a <code>visited = new Set(brokenList)</code> and a BFS queue <code>[...brokenList]</code>; enqueue each unvisited parent once.`,
          `Return <code>Array.from(visited).sort()</code>.`,
        ],
        solutionNote: `Reverse-graph BFS runs in <code>O(V + E)</code> time and models the exact blast-radius check you perform before modifying a shared DAO or repository method.`,
        solutionCode: `function findImpactedModules(deps, brokenList) {
  const reverse = new Map();
  for (const [mod, children] of Object.entries(deps)) {
    if (!reverse.has(mod)) reverse.set(mod, []);
    for (const child of children) {
      if (!reverse.has(child)) reverse.set(child, []);
      reverse.get(child).push(mod);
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
          { name: "Traces transitive blast radius up to ViewModels/Controllers", run: ({ findImpactedModules }, { assertEq }) => assertEq(findImpactedModules({ OrderVM: ["OrderRepo"], OrderRepo: ["PriceDao"], PriceDao: [], ProfileVM: ["UserDao"], UserDao: [] }, ["PriceDao"]), ["OrderRepo", "OrderVM", "PriceDao"]) },
          { name: "Handles cyclic dependencies without infinite looping", run: ({ findImpactedModules }, { assertEq }) => assertEq(findImpactedModules({ A: ["B"], B: ["A", "C"], C: [] }, ["C"]), ["A", "B", "C"]) },
          { name: "Empty broken list returns []", run: ({ findImpactedModules }, { assertEq }) => assertEq(findImpactedModules({ A: ["B"], B: [] }, []), []) },
        ],
      },
    ],
    quizzes: [
      {
        id: "l04-q1",
        tag: "T-E-S-T Triage",
        prompt: "You enter an unfamiliar 16-file Android or Spring repository with a failing checkout flow. What should you inspect first?",
        correctIndex: 0,
        summary: "Failing tests pin down the exact contract and give an immediate feedback loop.",
        options: [
          { text: "Failing test assertions then the checkout entry point", why: "Reveals exact expected inputs/outputs in 60 seconds and focuses your trace immediately." },
          { text: "Every helper class sorted in alphabetical file order", why: "Burns 15 minutes reading unrelated utilities while ignoring the failing contract." },
          { text: "Gradle wrapper properties and CI deployment YAML files", why: "Build plumbing rarely explains a semantic business failure in an already-running suite." },
          { text: "Generated build docs inside the target output folder", why: "Generated docs can be stale and never show the live runtime defect." },
        ],
      },
      {
        id: "l04-q2",
        tag: "Android Architecture Triage",
        prompt: "In an offline-first Android app using Room and Jetpack Compose, which layer holds the authoritative UI data contract?",
        correctIndex: 2,
        summary: "Room DAO / entities act as the Single Source of Truth feeding ViewModel StateFlows.",
        options: [
          { text: "Composable preview functions inside the theme package", why: "Previews render static sample fixtures and hold zero runtime state." },
          { text: "Hardcoded string resources inside the values folder", why: "Localization strings describe copy, not domain state invariants." },
          { text: "Room DAO queries and entity schema definitions", why: "In offline-first Android architecture, Room is the SSOT driving reactive UI flows." },
          { text: "Custom animation curves inside the transitions file", why: "Visual motion helpers are unrelated to persisted state correctness." },
        ],
      },
      {
        id: "l04-q3",
        tag: "Blast Radius",
        prompt: "Before changing the return unit of a shared `PriceRepository` method during Phase 1, what check prevents regressions?",
        correctIndex: 1,
        summary: "Always inspect all upstream callers before changing a shared contract.",
        options: [
          { text: "Delete other callers so only one screen compiles", why: "Destroys working product features and fails existing regression tests." },
          { text: "Trace all upstream callers relying on that contract", why: "Confirms whether sibling ViewModels or services expect integer cents versus formatted dollars." },
          { text: "Suppress all compiler warnings across the entire module", why: "Hides type mismatches rather than preventing semantic unit bugs." },
          { text: "Duplicate the entire database schema for one screen", why: "Creates split-brain storage drift and massive unnecessary complexity." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Breaking Cycles", q: `"In a multi-module Android or Spring project, what causes circular module dependencies and how do you break them cleanly?"` },
      { title: "Probe 2 · Using Ask Mode in Triage", q: `"After your 4-minute manual T-E-S-T pass, what exact 2-sentence Ask prompt confirms you didn't miss a hidden listener or interceptor?"` },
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
    lead: "Stop guessing across four layers or pasting 'fix this' into chat. Cut the bug search space in half every 60 seconds and fix root causes, never downstream symptoms.",
    sourceHtml: `<a href="https://www.hellointerview.com/practice/ai-coding" target="_blank" rel="noopener">Hello Interview: Debugging Phase 1 Guide</a>`,
    conceptHtml: `
      <p>A <strong>semantic bug</strong> compiles cleanly, throws zero exceptions, and still produces the wrong business number—such as taxing the pre-discount subtotal, dropping items when quantity equals zero, or offsetting timestamps in the wrong direction.</p>
      <p>Instead of shotgun editing or asking AI to rewrite an entire service, apply <strong>Binary Hypothesis Search</strong>:</p>
      <ol>
        <li><strong>Shrink the Reproducer:</strong> Construct the smallest 1-item or 2-item input that triggers the assertion failure.</li>
        <li><strong>Check the Pipeline Midpoint:</strong> In a 4-step flow (<code>parse → normalize → price → persist</code>), inspect the output right after step 2. One check eliminates 50% of the codebase!</li>
        <li><strong>Fix Root Cause, Never Symptom:</strong> Never clamp or patch a corrupted number inside a Compose UI label or REST serializer when the upstream domain calculation produced the wrong value.</li>
      </ol>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">InvoiceCalculator.kt · Symptom Patch vs. Pipeline Root-Cause Fix</span>
          <span class="badge badge-rust">Semantic Bug</span>
        </div>
        <pre><code><span class="tok-cmt">// Bad symptom patch in UI: hides negative totals while tax remains overcharged!</span>
<span class="tok-bad">val displayTotal = maxOf(0L, invoice.subtotal - invoice.discount + invoice.tax)</span>

<span class="tok-cmt">// Good root-cause fix in domain pipeline: validate -&gt; subtotal -&gt; discount -&gt; tax</span>
<span class="tok-good">val discount = (subtotal * discountPct) / 100L</span>
<span class="tok-good">val taxable = subtotal - discount // tax applies AFTER discount!</span>
<span class="tok-good">val tax = (taxable * 10L) / 100L</span></code></pre>
        <div class="code-caption">
          <strong>Why interviewers penalize symptom patches:</strong> Clamping at the UI layer leaves wrong numbers in the database, webhook receipts, and accounting exports.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Android / Kotlin: bisect Repository -> Domain UseCase -> UiMapper with a 1-item unit test
fun computeNetTaxCents(subtotalCents: Long, discountPct: Int, taxPct: Int): Long {
    require(subtotalCents >= 0 && discountPct in 0..100 && taxPct >= 0) { "Invalid inputs" }
    val discount = (subtotalCents * discountPct) / 100L
    val taxable = subtotalCents - discount // Midpoint invariant: taxable <= subtotalCents
    return (taxable * taxPct) / 100L
}`,
      java: `// Spring Boot: verify midpoint stream state rather than patching Controller JSON
public long computeInvoiceTotalCents(List<LineItem> items, int discountPct) {
    long subtotal = items.stream().mapToLong(i -> {
        if (i.qty() < 0 || i.priceCents() < 0) throw new IllegalArgumentException("Invalid item");
        return i.qty() * i.priceCents();
    }).sum();
    long discount = (subtotal * discountPct) / 100L;
    long taxable = subtotal - discount;
    return taxable + (taxable * 10L) / 100L;
}`,
      python: `# Python: assert intermediate stage invariant on a 1-row reproducer
def run_pricing_pipeline(items: list[dict], discount_pct: int) -> dict:
    subtotal = sum(i["qty"] * i["price_cents"] for i in items)
    discount = (subtotal * discount_pct) // 100
    taxable = subtotal - discount  # Midpoint check: must be 0 when discount_pct == 100!
    tax = (taxable * 10) // 100
    return {"subtotal": subtotal, "discount": discount, "tax": tax, "total": taxable + tax}`,
    },
    juniorTrap: `"The total looked wrong on screen, so I subtracted an offset inside the Compose Text composable."`,
    midSay: `"The final invoice total is too high on discounted orders, so I'll check the intermediate value right before tax calculation."`,
    seniorSay: `"I'm bisecting the pipeline with a 100%-discount reproducer: if tax is non-zero on a free order, the tax stage is reading pre-discount subtotal rather than post-discount taxable amount."`,
    labs: [
      {
        id: "l05-lab-1-pipeline-bisect",
        title: "Lab 1: Debug a 3-Stage Order Pipeline (Root Cause, Not Symptom)",
        badge: "Semantic Bug",
        badgeClass: "badge-rust",
        filename: "pipeline.js",
        promptHtml: `<p><code>computeInvoice(items, discountPct)</code> contains <strong>two</strong> planted semantic defects: it computes 10% tax on the pre-discount subtotal instead of the discounted taxable amount, and <code>if (!item.qty) continue</code> fails to reject negative quantities or negative prices. Fix it so:</p>
          <ul>
            <li>Throw an <code>Error</code> mentioning <code>"invalid"</code> if any item is nullish, has non-integer or negative <code>qty</code> or <code>priceCents</code>, or if <code>discountPct</code> is not a safe integer in <code>0..100</code>.</li>
            <li><code>subtotal</code> = sum of <code>qty * priceCents</code>; <code>discount</code> = <code>Math.floor((subtotal * discountPct) / 100)</code>.</li>
            <li><code>tax</code> = <code>Math.floor(((subtotal - discount) * 10) / 100)</code>. Return <code>{ subtotal, discount, tax, total }</code> where <code>total = subtotal - discount + tax</code>.</li>
          </ul>`,
        starterCode: `function computeInvoice(items, discountPct) {
  let subtotal = 0;
  for (const item of items) {
    if (!item.qty) continue;
    subtotal += item.qty * item.priceCents;
  }
  const tax = Math.floor((subtotal * 10) / 100);
  const discount = Math.floor((subtotal * discountPct) / 100);
  return { subtotal, discount, tax, total: subtotal - discount + tax };
}`,
        exportNames: ["computeInvoice"],
        hints: [
          `Validate every item upfront: <code>!item || !Number.isSafeInteger(item.qty) || item.qty &lt; 0 || !Number.isSafeInteger(item.priceCents) || item.priceCents &lt; 0</code> → throw <code>new Error("Invalid item")</code>.`,
          `Validate <code>discountPct</code> is a safe integer in <code>[0, 100]</code>.`,
          `Compute <code>discount</code> first, set <code>taxable = subtotal - discount</code>, then compute <code>tax = Math.floor((taxable * 10) / 100)</code>.`,
        ],
        solutionNote: `Notice how testing the extreme boundary (<code>discountPct = 100</code>) exposes the pre-discount tax bug immediately!`,
        solutionCode: `function computeInvoice(items, discountPct) {
  if (!Array.isArray(items) || !Number.isSafeInteger(discountPct) || discountPct < 0 || discountPct > 100) {
    throw new Error("Invalid invoice arguments");
  }
  let subtotal = 0;
  for (const item of items) {
    if (
      !item ||
      !Number.isSafeInteger(item.qty) || item.qty < 0 ||
      !Number.isSafeInteger(item.priceCents) || item.priceCents < 0
    ) {
      throw new Error("Invalid line item");
    }
    subtotal += item.qty * item.priceCents;
  }
  const discount = Math.floor((subtotal * discountPct) / 100);
  const taxable = subtotal - discount;
  const tax = Math.floor((taxable * 10) / 100);
  return { subtotal, discount, tax, total: taxable + tax };
}`,
        tests: [
          { name: "Taxes post-discount taxable subtotal accurately", run: ({ computeInvoice }, { assertEq }) => assertEq(computeInvoice([{ qty: 2, priceCents: 1000 }], 20), { subtotal: 2000, discount: 400, tax: 160, total: 1760 }) },
          { name: "100% discount yields zero tax and zero total", run: ({ computeInvoice }, { assertEq }) => assertEq(computeInvoice([{ qty: 1, priceCents: 500 }], 100), { subtotal: 500, discount: 500, tax: 0, total: 0 }) },
          { name: "Allows valid zero-quantity line item without crashing", run: ({ computeInvoice }, { assertEq }) => assertEq(computeInvoice([{ qty: 0, priceCents: 999 }], 10), { subtotal: 0, discount: 0, tax: 0, total: 0 }) },
          { name: "Rejects negative qty, negative price, or out-of-range discountPct", run: ({ computeInvoice }, { assertThrows }) => {
            assertThrows(() => computeInvoice([{ qty: -1, priceCents: 100 }], 0), "invalid");
            assertThrows(() => computeInvoice([{ qty: 1, priceCents: -50 }], 0), "invalid");
            assertThrows(() => computeInvoice([{ qty: 1, priceCents: 100 }], 120), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l05-q1",
        tag: "Binary Hypothesis Search",
        prompt: "A 4-stage data pipeline returns the wrong output on 1 of 40 test cases. What isolates the defect fastest?",
        correctIndex: 2,
        summary: "Checking the midpoint cuts the remaining suspect code in half immediately.",
        options: [
          { text: "Ask AI to rewrite all four pipeline stages", why: "Introduces fresh regressions across working stages without locating the broken invariant." },
          { text: "Wrap the final stage inside a catch block", why: "Catching exceptions does nothing when code finishes normally with wrong math." },
          { text: "Check stage-two output on a tiny failing input", why: "Proves in 30 seconds whether the bug lives in stages 1–2 or stages 3–4." },
          { text: "Hardcode an if-branch for that one test value", why: "Overfits one visible test case and fails hidden evaluation inputs." },
        ],
      },
      {
        id: "l05-q2",
        tag: "Root Cause vs Symptom",
        prompt: "An Android screen displays `-$4.00` because `OrderRepository` subtracts coupons twice. Why is clamping `maxOf(0, total)` inside Compose wrong?",
        correctIndex: 1,
        summary: "UI clamping hides corruption while persisted and backend totals stay wrong.",
        options: [
          { text: "Compose forbids calling math helpers inside text components", why: "Compose permits normal Kotlin expressions; the defect is architectural data corruption." },
          { text: "Payment APIs and Room still receive corrupted totals", why: "Masking a bug in the View leaves non-zero orders undercharged in storage and network payloads." },
          { text: "Calling maxOf causes an immediate main-thread UI crash", why: "`maxOf` is a trivial `O(1)` comparison and never crashes the main thread." },
          { text: "Kotlin longs cannot represent zero inside UI states", why: "`0L` is a standard `Long` literal supported everywhere." },
        ],
      },
      {
        id: "l05-q3",
        tag: "Falsy Bug Isolation",
        prompt: "Why did `if (!item.qty) continue;` fail to protect `computeInvoice` against corrupt negative quantities?",
        correctIndex: 3,
        summary: "Negative numbers like `-2` are truthy in JavaScript and Python!",
        options: [
          { text: "Negative integers evaluate as falsy in strict mode", why: "Only `0` and `-0` (and `NaN`) are falsy numbers; `-2` is truthy!" },
          { text: "Continue statements exit the outer function returning zero", why: "`continue` only skips the current loop iteration; it does not return." },
          { text: "Strict mode turns negative counts into positive strings", why: "No implicit sign flip occurs; negative numbers subtract from `subtotal`!" },
          { text: "Negative numbers are truthy so they reduce subtotal", why: "`!-2` is `false`, so `-2 * 1000` subtracts 2000 cents from the customer's bill!" },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Minimal Reproducer", q: `"Why is shrinking a 50-row failing fixture down to a 1-row failing unit test faster than reading logs for 10 minutes?"` },
      { title: "Probe 2 · Sibling Audit", q: `"Once you find a root-cause bug in an AI-generated method, what 30-second check should you run on adjacent methods in the same file?"` },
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
    lead: "Android UI screens, offline sync queues, and payment workflows rot when modeled as independent booleans. Make illegal states unrepresentable.",
    sourceHtml: `<a href="https://developer.android.com/topic/architecture/ui-layer/stateholders" target="_blank" rel="noopener">Android Architecture: UI State Modeling</a>`,
    conceptHtml: `
      <p>LLMs trained on older repositories frequently generate bags of independent booleans: <code>isLoading</code>, <code>isError</code>, <code>isSuccess</code>, <code>isCancelled</code>, <code>isRefunded</code>. Five booleans create $2^5 = 32$ possible combinations—yet only 5 or 6 represent legal domain states! The remaining 26 states produce flickering Compose screens (spinner + error dialog simultaneously) or double-refund bugs.</p>
      <p>Refactor tangled flags using two complementary tools:</p>
      <ul>
        <li><strong>Compile-Time Sum Types (Kotlin <code>sealed interface</code> / Java 21+ <code>sealed interface</code>):</strong> Each state carries <em>only</em> the fields valid in that state (e.g., <code>Error(message)</code> vs. <code>Loaded(items)</code>).</li>
        <li><strong>Explicit Finite-State Transition Tables:</strong> Define <code>ALLOWED: Map&lt;State, Set&lt;State&gt;&gt;</code> with explicit idempotency rules when duplicate webhooks or retry taps deliver <code>current == next</code>.</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">CheckoutUiState.kt · Boolean Soup vs. Sealed State Machine</span>
          <span class="badge badge-teal">State Refactor</span>
        </div>
        <pre><code><span class="tok-cmt">// Buggy AI state: can be isLoading=true AND error!="null" AND receipt!=null at once!</span>
<span class="tok-bad">data class CheckoutState(val isLoading: Boolean = false, val error: String? = null, val orderId: String? = null)</span>

<span class="tok-cmt">// Senior Kotlin model: illegal combinations cannot even compile</span>
<span class="tok-good">sealed interface CheckoutUiState {</span>
<span class="tok-good">    data object Idle : CheckoutUiState</span>
<span class="tok-good">    data object Submitting : CheckoutUiState</span>
<span class="tok-good">    data class Confirmed(val orderId: String) : CheckoutUiState</span>
<span class="tok-good">    data class Failed(val message: String, val canRetry: Boolean) : CheckoutUiState</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Android interview win:</strong> When you forgot to clear <code>error = null</code> on retry in the boolean version, Compose rendered a stale error banner on top of the confirmation receipt. Sealed states eliminate that bug class permanently.
        </div>
      </div>`,
    langTabs: {
      kotlin: `enum class SyncState { PENDING, IN_FLIGHT, SYNCED, FAILED_PERMANENT }

private val ALLOWED = mapOf(
    SyncState.PENDING to setOf(SyncState.IN_FLIGHT),
    SyncState.IN_FLIGHT to setOf(SyncState.SYNCED, SyncState.PENDING, SyncState.FAILED_PERMANENT),
    SyncState.SYNCED to emptySet(),
    SyncState.FAILED_PERMANENT to emptySet()
)

fun transitionSync(current: SyncState, next: SyncState): SyncState {
    if (current == next) return current // idempotent duplicate event
    require(next in ALLOWED[current].orEmpty()) { "Illegal transition: $current -> $next" }
    return next
}`,
      java: `private static final Map<OrderState, Set<OrderState>> ALLOWED = Map.of(
    OrderState.PENDING, Set.of(OrderState.PAID, OrderState.CANCELLED),
    OrderState.PAID, Set.of(OrderState.SHIPPED, OrderState.REFUNDED),
    OrderState.SHIPPED, Set.of(OrderState.DELIVERED),
    OrderState.DELIVERED, Set.of(),
    OrderState.CANCELLED, Set.of(),
    OrderState.REFUNDED, Set.of()
);`,
      python: `ALLOWED: dict[str, set[str]] = {
    "pending": {"paid", "cancelled"},
    "paid": {"shipped", "refunded"},
    "shipped": {"delivered"},
    "delivered": set(),
    "cancelled": set(),
    "refunded": set(),
}

def transition_order(current: str, nxt: str) -> str:
    if current not in ALLOWED or nxt not in ALLOWED:
        raise ValueError("Invalid state")
    if current == nxt:
        return current
    if nxt not in ALLOWED[current]:
        raise ValueError(f"Invalid transition {current} -> {nxt}")
    return nxt`,
    },
    juniorTrap: `"I added a fourth boolean 'isRetrying' to 'FeedUiState' and forgot to reset 'isError = false' when refresh succeeded."`,
    midSay: `"I'll centralize allowed transitions in a Map so invalid jumps like cancelled → shipped throw immediately."`,
    seniorSay: `"Replacing independent booleans with a sealed state and an explicit transition map makes contradictory states unrepresentable and gives deterministic idempotency on duplicate retries."`,
    labs: [
      {
        id: "l06-lab-1-fsm",
        title: "Lab 1: Enforce Valid Order State Transitions (With Idempotent Retries)",
        badge: "State Machine",
        badgeClass: "badge-teal",
        filename: "orderFsm.js",
        promptHtml: `<p>Implement <code>transitionOrder(current, next)</code> using an explicit <code>Map</code> transition table for states:</p>
          <ul>
            <li><code>"pending"</code> → <code>"paid"</code> or <code>"cancelled"</code></li>
            <li><code>"paid"</code> → <code>"shipped"</code> or <code>"refunded"</code></li>
            <li><code>"shipped"</code> → <code>"delivered"</code></li>
            <li>Terminal states (no outgoing transitions): <code>"delivered"</code>, <code>"cancelled"</code>, <code>"refunded"</code>.</li>
            <li>If <code>current === next</code> for a valid known state, return <code>current</code> (idempotent duplicate webhook).</li>
            <li>If either state is unknown or the transition is disallowed, throw an <code>Error</code> containing <code>"invalid"</code>.</li>
          </ul>`,
        starterCode: `function transitionOrder(current, next) {
  // Replace unchecked assignment with an explicit Map<state, Set<nextState>>
  return next;
}`,
        exportNames: ["transitionOrder"],
        hints: [
          `Store transitions in a <code>Map</code> mapping each of the 6 valid state strings to a <code>Set</code> of allowed targets.`,
          `First check <code>if (!ALLOWED.has(current) || !ALLOWED.has(next)) throw new Error("Invalid state");</code>.`,
          `Then allow <code>if (current === next) return current;</code> before checking <code>ALLOWED.get(current).has(next)</code>.`,
        ],
        solutionNote: `Backing the FSM with a <code>Map</code> of <code>Set</code>s keeps transition checks <code>O(1)</code>, readable in one glance, and safe against arbitrary untrusted strings.`,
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
    throw new Error("Invalid transition from " + current + " to " + next);
  }
  return next;
}`,
        tests: [
          { name: "Allows valid forward lifecycle transitions", run: ({ transitionOrder }, { assertEq }) => {
            assertEq(transitionOrder("pending", "paid"), "paid");
            assertEq(transitionOrder("paid", "shipped"), "shipped");
            assertEq(transitionOrder("shipped", "delivered"), "delivered");
          }},
          { name: "Treats duplicate same-state delivery as idempotent no-op", run: ({ transitionOrder }, { assertEq }) => assertEq(transitionOrder("paid", "paid"), "paid") },
          { name: "Rejects illegal backward or skipped transitions", run: ({ transitionOrder }, { assertThrows }) => {
            assertThrows(() => transitionOrder("cancelled", "shipped"), "invalid");
            assertThrows(() => transitionOrder("pending", "delivered"), "invalid");
            assertThrows(() => transitionOrder("delivered", "refunded"), "invalid");
          }},
          { name: "Rejects unknown state names cleanly", run: ({ transitionOrder }, { assertThrows }) => {
            assertThrows(() => transitionOrder("unknown", "paid"), "invalid");
            assertThrows(() => transitionOrder("paid", "mystery"), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l06-q1",
        tag: "Compose UI Modeling",
        prompt: "Why do Senior Android engineers prefer a `sealed interface` over three booleans (`isLoading`, `isError`, `isSuccess`)?",
        correctIndex: 1,
        summary: "Sealed types prevent contradictory UI combinations at compile time.",
        options: [
          { text: "Three boolean flags consume excessive mobile device memory", why: "Boolean memory cost is tiny; contradictory logical combinations are the real defect." },
          { text: "Contradictory states like loading plus error cannot compile", why: "Three booleans permit 8 combinations (5 invalid); a sealed hierarchy permits only valid states." },
          { text: "Kotlin forbids serializing boolean fields inside data classes", why: "Kotlin serializes booleans trivially across JSON, Parcelable, and Room." },
          { text: "Sealed types automatically retry every failed network call", why: "Retry orchestration still belongs in your repository or WorkManager queue." },
        ],
      },
      {
        id: "l06-q2",
        tag: "Webhook Idempotency",
        prompt: "A payment gateway delivers `order.paid` twice due to a network timeout. How should `transitionOrder('paid', 'paid')` respond?",
        correctIndex: 2,
        summary: "At-least-once webhooks require same-state transitions to succeed idempotently.",
        options: [
          { text: "Throw a fatal exception and crash the worker", why: "Returning 500 causes the webhook provider to retry endlessly in a failure storm." },
          { text: "Charge the customer card a second time immediately", why: "Violates payment idempotency and causes severe production double-charge incidents." },
          { text: "Return paid state once without repeating side effects", why: "Acknowledges duplicate delivery safely while keeping downstream side effects once-only." },
          { text: "Reset the order status back to pending state", why: "Rewinds confirmed progress and corrupts fulfillment tracking." },
        ],
      },
      {
        id: "l06-q3",
        tag: "Concurrent Transitions",
        prompt: "Two concurrent requests try transitioning order `#9` from `PENDING` to `PAID` and `CANCELLED`. What prevents split-brain state in SQL?",
        correctIndex: 0,
        summary: "Conditional atomic UPDATE (`WHERE id = ? AND status = 'PENDING'`) serializes the winner.",
        options: [
          { text: "Conditional update checking current status in WHERE clause", why: "Only one UPDATE matches `status = 'PENDING'` (affecting 1 row); the loser gets 0 rows." },
          { text: "Reading status into memory then sleeping ten milliseconds", why: "Widens the check-then-act race window and guarantees lost updates under load." },
          { text: "Storing status inside a non-volatile static global variable", why: "Fails across threads, requests, and pods while introducing data races." },
          { text: "Catching every SQL exception and returning HTTP 200", why: "Lies to the losing caller that cancellation succeeded after payment already committed." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Out-of-Order Events", q: `"If an old 'order.shipped' webhook arrives AFTER 'order.delivered' is already persisted, what HTTP status should your webhook endpoint return?"` },
      { title: "Probe 2 · Android SavedState", q: `"How do you persist a Kotlin sealed CheckoutUiState across system process death without stuffing heavy objects into SavedStateHandle?"` },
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
    lead: "The three silent production killers AI sneaks into scheduling, billing, and mobile reminders: DST 23/25-hour shifts, `BigDecimal.equals`, and uninjected clocks.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Audit Sheet: Time &amp; Money Traps</a>`,
    conceptHtml: `
      <p>Whenever an interview prompt mentions timestamps, recurring schedules, billing proration, or prices, assume the interviewer is testing three classic traps where LLMs routinely write buggy code:</p>
      <ul>
        <li><strong>Instant vs. Wall-Clock Time:</strong> Store and transmit absolute instants in UTC (epoch milliseconds or <code>java.time.Instant</code>). Only attach an IANA zone (<code>ZoneId.of("America/Chicago")</code>) when computing human calendar rules—never assume 1 calendar day equals <code>86_400_000 ms</code> (DST spring-forward days are 23 hours; fall-back days are 25 hours!).</li>
        <li><strong>Clock Injection:</strong> Never call <code>System.currentTimeMillis()</code> or <code>Instant.now()</code> directly inside domain logic. Inject a <code>Clock</code> / <code>() -&gt; Long</code> lambda so tests are 100% deterministic without <code>Thread.sleep</code>.</li>
        <li><strong>Java/Kotlin <code>BigDecimal</code> Scale Trap:</strong> <code>BigDecimal("25.0").equals(BigDecimal("25.00"))</code> returns <code>false</code> because <code>equals</code> compares scale! Always use <code>compareTo(other) == 0</code> or integer minor units (<code>Long</code> cents).</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">ReminderScheduler.kt · 86,400s DST Bug vs. ZonedDateTime Calendar Step</span>
          <span class="badge badge-plum">Time Audit</span>
        </div>
        <pre><code><span class="tok-cmt">// Buggy AI math: shifts 9:00 AM reminder to 10:00 AM after March DST spring-forward!</span>
<span class="tok-bad">fun nextDailyReminderMs(lastEpochMs: Long): Long = lastEpochMs + 86_400_000L</span>

<span class="tok-cmt">// Senior fix: add 1 local calendar day in user's IANA ZoneId, then convert back to Instant</span>
<span class="tok-good">fun nextDailyReminder(last: Instant, zone: ZoneId): Instant =</span>
<span class="tok-good">    last.atZone(zone).plusDays(1).toInstant() // handles 23h and 25h DST days accurately!</span></code></pre>
        <div class="code-caption">
          <strong>Why this wins L5 points:</strong> Naming the difference between an <em>elapsed duration</em> (<code>+24h</code>) and a <em>wall-clock calendar rule</em> (<code>plusDays(1)</code> in IANA zone) immediately sets you apart from Mid-level candidates.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Android/Kotlin: inject a functional TimeSource and compare BigDecimal via compareTo
fun interface TimeSource { fun nowEpochMs(): Long }

fun amountsEqual(a: java.math.BigDecimal, b: java.math.BigDecimal): Boolean =
    a.compareTo(b) == 0 // BigDecimal("10.0") == BigDecimal("10.00") is FALSE in Kotlin if using equals!`,
      java: `// Java Spring Boot: inject java.time.Clock bean for deterministic unit testing
@Service
public class SubscriptionWindowService {
    private final Clock clock;
    public SubscriptionWindowService(Clock clock) { this.clock = clock; }

    public boolean isTrialActive(Instant expiresAt) {
        return clock.instant().isBefore(expiresAt); // half-open [start, expiresAt)
    }
}`,
      python: `# Python: always use timezone-aware UTC datetimes and Decimal/int cents
from datetime import datetime, timezone
from decimal import Decimal

now_utc = datetime.now(timezone.utc)
assert Decimal("10.0") == Decimal("10.00")  # Note: Python Decimal == ignores trailing scale!`,
    },
    juniorTrap: `"I hardcoded '+ 24 * 60 * 60 * 1000' for tomorrow's alarm and called 'System.currentTimeMillis()' inside the ViewModel."`,
    midSay: `"I'll store timestamps in UTC epoch milliseconds, inject a clock function for testing, and use half-open interval math."`,
    seniorSay: `"I separate absolute UTC instants for storage/proration from IANA ZonedDateTime for wall-clock rules so DST transitions never shift schedules, and I avoid BigDecimal.equals scale mismatches."`,
    labs: [
      {
        id: "l07-lab-1-prorate-utc",
        title: "Lab 1: Exact UTC Billing-Window Overlap (Half-Open & Open-Ended Safe)",
        badge: "Time Math",
        badgeClass: "badge-plum",
        filename: "billingWindow.js",
        promptHtml: `<p>Given a UTC billing period <code>[periodStartMs, periodEndMs)</code> and a user subscription window <code>[subStartMs, subEndMs)</code> (where <code>subEndMs === null</code> means still active indefinitely), return the exact overlap duration in milliseconds:</p>
          <ul>
            <li>Throw an <code>Error</code> mentioning <code>"invalid"</code> if <code>periodStartMs</code>, <code>periodEndMs</code>, or <code>subStartMs</code> is non-finite, if <code>periodEndMs &lt;= periodStartMs</code>, or if non-null <code>subEndMs</code> is non-finite or <code>&lt;= subStartMs</code>.</li>
            <li>Touching half-open windows (e.g. <code>[100, 200)</code> and <code>[200, 300)</code>) have <code>0</code> overlap.</li>
          </ul>`,
        starterCode: `function activeOverlapMs(periodStartMs, periodEndMs, subStartMs, subEndMs) {
  // Handle null open-ended subscriptions, disjoint windows, and invalid bounds
  return 0;
}`,
        exportNames: ["activeOverlapMs"],
        hints: [
          `Validate finite bounds first; treat <code>subEndMs === null</code> as <code>Infinity</code> after checking non-null validity.`,
          `Intersection of two half-open intervals is <code>[Math.max(aStart, bStart), Math.min(aEnd, bEnd))</code>.`,
          `Return <code>Math.max(0, end - start)</code>.`,
        ],
        solutionNote: `Pure UTC epoch math avoids local <code>Date</code> timezone getters completely, making billing proration immune to server or device timezone settings.`,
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
          { name: "Computes partial overlap duration accurately", run: ({ activeOverlapMs }, { assertEq }) => assertEq(activeOverlapMs(100, 200, 150, 250), 50) },
          { name: "Open-ended subscription (null end) covers rest of billing window", run: ({ activeOverlapMs }, { assertEq }) => assertEq(activeOverlapMs(100, 200, 120, null), 80) },
          { name: "Disjoint and touching windows return 0", run: ({ activeOverlapMs }, { assertEq }) => {
            assertEq(activeOverlapMs(100, 200, 200, 300), 0);
            assertEq(activeOverlapMs(100, 200, 0, 100), 0);
          }},
          { name: "Rejects inverted period or inverted non-null subscription", run: ({ activeOverlapMs }, { assertThrows }) => {
            assertThrows(() => activeOverlapMs(200, 100, 120, 180), "invalid");
            assertThrows(() => activeOverlapMs(100, 200, 180, 120), "invalid");
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l07-q1",
        tag: "JVM BigDecimal",
        prompt: "What subtle bug hides inside this Java / Kotlin payment check?",
        code: `BigDecimal expected = new BigDecimal("25.0");
BigDecimal actual = invoiceService.computeTotal(); // returns 25.00
if (!expected.equals(actual)) {
  throw new IllegalStateException("Mismatch!");
}`,
        correctIndex: 0,
        summary: "BigDecimal.equals checks both numeric value AND decimal scale.",
        options: [
          { text: "Equals compares scale so 25.0 mismatches 25.00", why: "`BigDecimal.equals` returns false when scales differ (1 vs 2); use `expected.compareTo(actual) == 0`." },
          { text: "BigDecimal cannot represent twenty five point zero", why: "`BigDecimal` represents arbitrary-precision base-10 decimals accurately." },
          { text: "String constructors round decimals into binary floats", why: "The `String` constructor is exact; the `double` constructor is the unsafe one!" },
          { text: "Runtime exceptions vanish silently inside Spring services", why: "`IllegalStateException` propagates and triggers transaction rollback normally." },
        ],
      },
      {
        id: "l07-q2",
        tag: "DST & Wall Clock",
        prompt: "An Android fitness app schedules a daily 8:00 AM local reminder by adding `86_400_000L` ms each day. What breaks in March?",
        correctIndex: 2,
        summary: "DST spring-forward days are 23 hours long, shifting fixed 24h offsets by an hour.",
        options: [
          { text: "Epoch longs overflow after thirty consecutive days", why: "64-bit `Long` milliseconds hold ~292 million years without overflowing." },
          { text: "Android deletes alarms scheduled using UTC instants", why: "`AlarmManager` and `WorkManager` accept epoch timestamps normally." },
          { text: "Spring-forward day shifts reminder to nine AM", why: "Adding 24 elapsed hours across a 23-hour DST transition lands at 9:00 AM local wall time!" },
          { text: "SQLite converts timestamps into negative zero values", why: "SQLite stores 64-bit integers cleanly with zero sign corruption." },
        ],
      },
      {
        id: "l07-q3",
        tag: "Test Determinism",
        prompt: "Why do Senior engineers inject a `Clock` or `TimeSource` instead of calling `System.currentTimeMillis()` inside business logic?",
        correctIndex: 1,
        summary: "Injected clocks let unit tests verify expiry and boundaries instantaneously without sleeping.",
        options: [
          { text: "System clock calls require root device permissions", why: "Reading system time requires zero special permissions on Android or JVM." },
          { text: "Tests advance virtual time deterministically without sleeping", why: "Eliminates flaky midnight/TTL failures and runs 50 boundary tests in under 1 millisecond." },
          { text: "Hardware clocks stop ticking during coroutine suspension", why: "System clocks continue advancing regardless of thread or coroutine state." },
          { text: "Injected clocks compress network payloads by half", why: "Clock injection is a testability and determinism seam, not payload compression." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Missing 2:30 AM Hour", q: `"A user sets an alarm for 2:30 AM in America/Chicago. On spring-forward Sunday, 2:00 AM jumps straight to 3:00 AM—how does ZonedDateTime resolve that gap?"` },
      { title: "Probe 2 · Device Clock Skew", q: `"Why must an offline Android client never trust device System.currentTimeMillis() alone to order collaborative Last-Write-Wins edits?"` },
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
    lead: "Vague prompts produce bloated, buggy code. Drive AI assistants with the 4-line C-I-C-N formula—and rescue diffs produced by under-specified prompts.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Audit Sheet: C-I-C-N Prompt Templates</a>`,
    conceptHtml: `
      <p>When candidates type <em>"Write a batch invite helper"</em> with zero constraints, the LLM fills every unspecified gap with statistical guesses: mutating input collections, ignoring case-insensitive duplicates, inventing unwanted helper classes, or editing five adjacent files.</p>
      <p>High-signal engineers structure every edit prompt using the 4-line <strong>C-I-C-N Formula</strong> (takes 20 seconds to type and saves 10 minutes of cleanup):</p>
      <ul>
        <li><strong>C — Context:</strong> Exact target file, function signature, and data types (<em>"In <code>InviteService.kt</code>, update only <code>prepareBatchInvites(...)</code>"</em>).</li>
        <li><strong>I — Invariants:</strong> Exact edge-case, normalization, and error contracts (<em>"Trim + lowercase emails, reject missing '@', deduplicate against existing + current batch"</em>).</li>
        <li><strong>C — Constraints:</strong> Complexity, immutability, and concurrency bounds (<em>"<code>O(n + m)</code> using a <code>HashSet</code>, zero mutation of caller lists, cap output at <code>maxBatch</code>"</em>).</li>
        <li><strong>N — Non-Goals:</strong> Explicit blast-radius fence (<em>"Do not touch controller routes, Gradle files, or existing test signatures"</em>).</li>
      </ul>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">InviteService.kt · Vague Prompt Output vs. C-I-C-N Constrained Output</span>
          <span class="badge badge-teal">Prompt Steering</span>
        </div>
        <pre><code><span class="tok-cmt">// Output from vague prompt "filter new invite emails": O(n*m), case-sensitive, mutates!</span>
<span class="tok-bad">fun prepare(existing: MutableList&lt;String&gt;, raw: List&lt;String&gt;): List&lt;String&gt; {</span>
<span class="tok-bad">    raw.forEach { if (!existing.contains(it)) existing.add(it) } // mutates + "Ada@x.com" duplicates "ada@x.com"!</span>
<span class="tok-bad">    return existing</span>
<span class="tok-bad">}</span>

<span class="tok-cmt">// Output from C-I-C-N prompt: O(n+m) Set, normalized lowercase, non-mutating, capped</span>
<span class="tok-good">fun prepareBatchInvites(existing: List&lt;String&gt;, raw: List&lt;String&gt;, maxBatch: Int): List&lt;String&gt; {</span>
<span class="tok-good">    require(maxBatch &gt;= 1) { "Invalid maxBatch" }</span>
<span class="tok-good">    val seen = existing.mapTo(HashSet()) { it.trim().lowercase() }</span>
<span class="tok-good">    return buildList {</span>
<span class="tok-good">        for (item in raw) {</span>
<span class="tok-good">            if (size &gt;= maxBatch) break</span>
<span class="tok-good">            val norm = item.trim().lowercase()</span>
<span class="tok-good">            require('@' in norm &amp;&amp; !norm.startsWith('@') &amp;&amp; !norm.endsWith('@')) { "Invalid email" }</span>
<span class="tok-good">            if (seen.add(norm)) add(norm)</span>
<span class="tok-good">        }</span>
<span class="tok-good">    }</span>
<span class="tok-good">}</span></code></pre>
        <div class="code-caption">
          <strong>Notice the difference:</strong> Four explicit constraints turned a buggy, caller-mutating <code>O(n*m)</code> draft into a production-ready <code>O(n+m)</code> implementation on the first pass.
        </div>
      </div>`,
    langTabs: {
      kotlin: `// Kotlin idiomatic O(n+m) normalization using HashSet.add() (returns true only if newly added)
fun prepareBatchInvites(existingEmails: List<String>, rawCandidates: List<String>, maxBatch: Int): List<String> {
    require(maxBatch >= 1) { "Invalid maxBatch" }
    val seen = existingEmails.mapTo(HashSet()) { it.trim().lowercase() }
    val accepted = ArrayList<String>(minOf(rawCandidates.size, maxBatch))
    for (raw in rawCandidates) {
        val email = raw.trim().lowercase()
        require(email.indexOf('@') in 1 until email.lastIndex) { "Invalid email: $raw" }
        if (accepted.size < maxBatch && seen.add(email)) accepted.add(email)
    }
    return accepted
}`,
      java: `public List<String> prepareBatchInvites(List<String> existing, List<String> raw, int maxBatch) {
    if (maxBatch < 1) throw new IllegalArgumentException("Invalid maxBatch");
    Set<String> seen = existing.stream().map(s -> s.trim().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
    List<String> out = new ArrayList<>();
    for (String candidate : raw) {
        String email = candidate == null ? "" : candidate.trim().toLowerCase(Locale.ROOT);
        int at = email.indexOf('@');
        if (at <= 0 || at != email.lastIndexOf('@') || at == email.length() - 1) {
            throw new IllegalArgumentException("Invalid email");
        }
        if (out.size() < maxBatch && seen.add(email)) out.add(email);
    }
    return List.copyOf(out);
}`,
      python: `def prepare_batch_invites(existing: list[str], raw_candidates: list[str], max_batch: int) -> list[str]:
    if max_batch < 1:
        raise ValueError("Invalid max_batch")
    seen = {e.strip().lower() for e in existing}
    accepted: list[str] = []
    for raw in raw_candidates:
        email = raw.strip().lower() if isinstance(raw, str) else ""
        if email.count("@") != 1 or email.startswith("@") or email.endswith("@"):
            raise ValueError("Invalid email")
        if len(accepted) < max_batch and email not in seen:
            seen.add(email)
            accepted.append(email)
    return accepted`,
    },
    juniorTrap: `"I typed 'fix the invite function' without specifying case-insensitivity, mutation rules, or batch limits."`,
    midSay: `"I'll specify the exact function signature, lowercase email normalization, maxBatch limit, and non-goals in my prompt."`,
    seniorSay: `"I'm priming C-I-C-N upfront: target signature, normalized uniqueness invariant, O(n+m) Set constraint with zero caller mutation, and explicit non-goals so the diff stays surgical."`,
    labs: [
      {
        id: "l08-lab-1-constrained-invite",
        title: "Lab 1: Rescue an Under-Constrained AI Batch-Invite Normalizer",
        badge: "Constrained Diff",
        badgeClass: "badge-teal",
        filename: "invites.js",
        promptHtml: `<p>A vague prompt produced a buggy <code>prepareBatchInvites(existingEmails, rawCandidates, maxBatch)</code>. Enforce all C-I-C-N invariants:</p>
          <ul>
            <li>Throw an <code>Error</code> mentioning <code>"invalid"</code> if <code>!Number.isSafeInteger(maxBatch) || maxBatch &lt; 1</code>, or if <strong>any</strong> entry in <code>rawCandidates</code> is not a string or (after trimming) fails basic email structure (must contain <strong>exactly one <code>"@"</code></strong> with at least 1 char before and 1 char after <code>"@"</code>, and no spaces).</li>
            <li>Normalize emails by trimming whitespace and lowercasing (<code>" Ada@Acme.com " → "ada@acme.com"</code>).</li>
            <li>Deduplicate case-insensitively against both <code>existingEmails</code> and earlier items in <code>rawCandidates</code> in <code>O(n + m)</code> time using a <code>Set</code>—<strong>without mutating</strong> <code>existingEmails</code> or <code>rawCandidates</code>!</li>
            <li>Preserve first-seen candidate order and return at most <code>maxBatch</code> new normalized emails (still validate all candidates in <code>rawCandidates</code>!).</li>
          </ul>`,
        starterCode: `function prepareBatchInvites(existingEmails, rawCandidates, maxBatch) {
  // Under-constrained AI draft: mutates existingEmails, case-sensitive, ignores maxBatch & validation!
  for (const email of rawCandidates) {
    if (!existingEmails.includes(email)) {
      existingEmails.push(email);
    }
  }
  return existingEmails;
}`,
        exportNames: ["prepareBatchInvites"],
        hints: [
          `Validate <code>maxBatch</code> first, then build <code>const seen = new Set(existingEmails.map((e) =&gt; e.trim().toLowerCase()));</code> so <code>existingEmails</code> is never mutated.`,
          `Write a small validator: <code>typeof raw === "string"</code>, <code>norm = raw.trim().toLowerCase()</code>, no whitespace (<code>!/\\s/.test(norm)</code>), <code>parts = norm.split("@")</code> has <code>parts.length === 2 &amp;&amp; parts[0].length &gt; 0 &amp;&amp; parts[1].length &gt; 0</code>.`,
          `Validate every candidate in the loop; when <code>out.length &lt; maxBatch &amp;&amp; !seen.has(norm)</code>, add <code>norm</code> to <code>seen</code> and push to <code>out</code>.`,
        ],
        solutionNote: `Validating all inputs while capping accepted invites at <code>maxBatch</code> and indexing via <code>Set</code> hits every C-I-C-N invariant cleanly in <code>O(n + m)</code>.`,
        solutionCode: `function isValidNormalizedEmail(norm) {
  if (!norm || /\\s/.test(norm)) return false;
  const parts = norm.split("@");
  return parts.length === 2 && parts[0].length > 0 && parts[1].length > 0;
}

function prepareBatchInvites(existingEmails, rawCandidates, maxBatch) {
  if (
    !Array.isArray(existingEmails) ||
    !Array.isArray(rawCandidates) ||
    !Number.isSafeInteger(maxBatch) ||
    maxBatch < 1
  ) {
    throw new Error("Invalid batch invite arguments");
  }

  const seen = new Set(existingEmails.map((e) => String(e).trim().toLowerCase()));
  const accepted = [];

  for (const raw of rawCandidates) {
    if (typeof raw !== "string") {
      throw new Error("Invalid non-string email candidate");
    }
    const norm = raw.trim().toLowerCase();
    if (!isValidNormalizedEmail(norm)) {
      throw new Error("Invalid email format: " + raw);
    }
    if (accepted.length < maxBatch && !seen.has(norm)) {
      seen.add(norm);
      accepted.push(norm);
    }
  }
  return accepted;
}`,
        tests: [
          {
            name: "Normalizes, deduplicates against existing + batch, and caps at maxBatch",
            run: ({ prepareBatchInvites }, { assertEq }) => {
              const existing = ["Admin@Acme.com"];
              const raw = [" admin@acme.com ", "Bob@Acme.com", "bob@acme.com", "Cara@Acme.com", "Dan@Acme.com"];
              assertEq(prepareBatchInvites(existing, raw, 2), ["bob@acme.com", "cara@acme.com"]);
              assertEq(existing, ["Admin@Acme.com"]);
            },
          },
          {
            name: "Rejects malformed emails (missing @, double @, edge @, internal space)",
            run: ({ prepareBatchInvites }, { assertThrows }) => {
              assertThrows(() => prepareBatchInvites([], ["not-an-email"], 5), "invalid");
              assertThrows(() => prepareBatchInvites([], ["@domain.com"], 5), "invalid");
              assertThrows(() => prepareBatchInvites([], ["user@"], 5), "invalid");
              assertThrows(() => prepareBatchInvites([], ["a@b@c.com"], 5), "invalid");
            },
          },
          {
            name: "Rejects invalid maxBatch <= 0 or non-integer",
            run: ({ prepareBatchInvites }, { assertThrows }) => {
              assertThrows(() => prepareBatchInvites([], ["a@b.com"], 0), "invalid");
              assertThrows(() => prepareBatchInvites([], ["a@b.com"], -2), "invalid");
            },
          },
        ],
      },
    ],
    quizzes: [
      {
        id: "l08-q1",
        tag: "C-I-C-N Prompting",
        prompt: "Which prompt clause best prevents an IDE agent from rewriting unrelated files during a live interview?",
        correctIndex: 2,
        summary: "Explicit target filenames plus non-goals fence the edit blast radius.",
        options: [
          { text: "Ask the assistant to make everything look cleaner", why: "Vague aesthetic prompts invite sweeping renames and formatting churn across files." },
          { text: "Paste the problem description three times in caps", why: "Repetition adds token noise without specifying any file or contract boundary." },
          { text: "Name exact target file and explicit non-goal files", why: "Scopes the diff to one module so every generated line is fast to audit." },
          { text: "Request enterprise design patterns for all helper methods", why: "Triggers bloated factory/wrapper boilerplate that wastes precious interview minutes." },
        ],
      },
      {
        id: "l08-q2",
        tag: "2027 Context Hygiene",
        prompt: "Why does dumping 15 unrelated repository files into an AI prompt degrade output quality in multi-file rounds?",
        correctIndex: 1,
        summary: "Irrelevant context dilutes attention on core invariants and increases hallucinated cross-edits.",
        options: [
          { text: "Modern models crash whenever prompts exceed fifty lines", why: "2027 context windows are large; signal-to-noise dilution, not a 50-line crash, is the problem." },
          { text: "Irrelevant files dilute invariants and invite stray edits", why: "Curating only the 1–3 participating files keeps generated code aligned with exact types." },
          { text: "CoderPad deletes your repository when context is large", why: "CoderPad never deletes files due to prompt size." },
          { text: "Compilers run slower after reading long chat threads", why: "Chat history has zero effect on `javac`, `kotlinc`, or Python execution speed." },
        ],
      },
      {
        id: "l08-q3",
        tag: "When NOT to Prompt",
        prompt: "You spot a 1-character `<=` vs `<` off-by-one bug inside a 6-line function. What is the highest-signal move?",
        correctIndex: 0,
        summary: "Fix trivial surgical edits directly instead of wasting 90 seconds prompting.",
        options: [
          { text: "Narrate the boundary bug and edit it directly", why: "Takes 5 seconds, proves direct code ownership, and moves straight to running tests." },
          { text: "Spend three minutes writing a long multi-part prompt", why: "Over-prompting a 1-character fix wastes time and looks overly dependent on AI." },
          { text: "Ask AI to regenerate the entire class anew", why: "Risks introducing fresh bugs in adjacent working methods for a 1-character fix." },
          { text: "Leave the bug unfixed until the final minute", why: "Builds Phase 2 on top of a broken Phase 1 foundation." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Manual vs Prompt Threshold", q: `"What is your personal rule of thumb for typing code directly vs. sending a C-I-C-N prompt?"` },
      { title: "Probe 2 · Style Matching", q: `"How do you stop an AI from introducing RxJava or Jackson annotations into a repo that uses Kotlin Coroutines and kotlinx.serialization?"` },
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
    lead: "Ask an AI for 250 lines across ViewModel, Repository, DAO, and UI in one shot and you will spend 25 minutes untangling compound bugs. Build in 3 verified slices.",
    sourceHtml: `<a href="https://www.canva.dev/blog/engineering/ai-interview-success-an-interviewers-inside-guide/" target="_blank" rel="noopener">Canva Engineering: Development Phase Guide</a>`,
    conceptHtml: `
      <p><strong>One-Shot Collapse</strong> happens when a candidate asks AI to generate domain math, persistence queries, and UI/HTTP error mapping in a single giant prompt. When tests fail, you don't know whether the bug lives in the window boundary math, the SQL query, coroutine dispatching, or JSON serialization.</p>
      <p>Decompose every Phase 2 feature into <strong>3 Independent Vertical Slices</strong>, locking down green tests after each slice:</p>
      <ol>
        <li><strong>Slice 1 — Pure Domain Policy (Zero Framework / Zero I/O):</strong> Extract a pure function taking plain values + an injected timestamp/clock. Test every boundary in milliseconds!</li>
        <li><strong>Slice 2 — State / Storage Seam:</strong> Wire the proven pure helper into Room DAO, JPA Repository, or thread-safe state store.</li>
        <li><strong>Slice 3 — Transport / UI Edge:</strong> Connect the Compose <code>ViewModel</code> or Spring <code>@RestController</code>, mapping domain outcomes to UI states or HTTP status codes.</li>
      </ol>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">QuotaPolicy.kt · Tangled I/O Monolith vs. Pure Slice-1 Seam</span>
          <span class="badge badge-sage">Vertical Slicing</span>
        </div>
        <pre><code><span class="tok-cmt">// One-shot tangle: hardcodes System clock, Room DB, and Toast inside one untestable method!</span>
<span class="tok-bad">suspend fun trySendOtp(ctx: Context, dao: OtpDao): Boolean {</span>
<span class="tok-bad">    val hits = dao.loadHits(System.currentTimeMillis() - 60_000) // hard to test boundary!</span>
<span class="tok-bad">    if (hits.size &gt; 3) { Toast.makeText(ctx, "Wait", 0).show(); return false } // off-by-one + UI leak!</span>
<span class="tok-bad">    return true</span>
<span class="tok-bad">}</span>

<span class="tok-cmt">// Slice 1 pure domain helper: 100% deterministic unit tests in &lt;1 ms, zero emulator needed</span>
<span class="tok-good">fun evaluateQuota(timestampsMs: List&lt;Long&gt;, nowMs: Long, windowMs: Long, limit: Int): QuotaDecision</span></code></pre>
        <div class="code-caption">
          <strong>Why interviewers love Slice 1:</strong> Even if time runs tight at minute 42, your pure domain policy is 100% verified and passing unit tests instead of half-broken inside framework plumbing.
        </div>
      </div>`,
    langTabs: {
      kotlin: `data class QuotaDecision(val allowed: Boolean, val retryAfterMs: Long, val activeTimestamps: List<Long>)

fun evaluateQuota(timestampsMs: List<Long>, nowMs: Long, windowMs: Long, limit: Int): QuotaDecision {
    val active = timestampsMs.filter { it <= nowMs && nowMs - it < windowMs }.sorted()
    if (limit <= 0) return QuotaDecision(false, windowMs, active)
    if (active.size >= limit) {
        val retryAfter = maxOf(0L, windowMs - (nowMs - active.first()))
        return QuotaDecision(allowed = false, retryAfterMs = retryAfter, activeTimestamps = active)
    }
    return QuotaDecision(allowed = true, retryAfterMs = 0L, activeTimestamps = active + nowMs)
}`,
      java: `public record QuotaDecision(boolean allowed, long retryAfterMs, List<Long> activeTimestamps) {}

public QuotaDecision evaluateQuota(List<Long> timestampsMs, long nowMs, long windowMs, int limit) {
    List<Long> active = timestampsMs.stream()
        .filter(t -> t <= nowMs && nowMs - t < windowMs)
        .sorted()
        .toList();
    if (limit <= 0) return new QuotaDecision(false, windowMs, active);
    if (active.size() >= limit) {
        return new QuotaDecision(false, Math.max(0L, windowMs - (nowMs - active.get(0))), active);
    }
    List<Long> next = new ArrayList<>(active);
    next.add(nowMs);
    return new QuotaDecision(true, 0L, List.copyOf(next));
}`,
      python: `def evaluate_quota(timestamps_ms: list[int], now_ms: int, window_ms: int, limit: int) -> dict:
    active = sorted(t for t in timestamps_ms if t <= now_ms and now_ms - t < window_ms)
    if limit <= 0:
        return {"allowed": False, "retry_after_ms": window_ms, "kept_timestamps": active}
    if len(active) >= limit:
        retry_after = max(0, window_ms - (now_ms - active[0]))
        return {"allowed": False, "retry_after_ms": retry_after, "kept_timestamps": active}
    return {"allowed": True, "retry_after_ms": 0, "kept_timestamps": [*active, now_ms]}`,
    },
    juniorTrap: `"I asked AI to generate the Compose screen, ViewModel, Retrofit API, and rate-limiter math in one 220-line prompt."`,
    midSay: `"I'll build and test the pure sliding-window helper first, then wire it into the service layer."`,
    seniorSay: `"Extracting the rate-limit policy as a pure clock-injected function first lets us prove exact boundary eviction in milliseconds and keeps our AI diffs under 35 lines per slice."`,
    labs: [
      {
        id: "l09-lab-1-pure-seam",
        title: "Lab 1: Extract Pure Sliding-Window Quota Logic (Slice 1)",
        badge: "Vertical Slice",
        badgeClass: "badge-teal",
        filename: "quota.js",
        promptHtml: `<p>Implement pure domain helper <code>evaluateQuota(timestampsMs, nowMs, windowMs, limit)</code> (zero globals, zero input mutation) returning <code>{ allowed, retryAfterMs, keptTimestamps }</code>:</p>
          <ul>
            <li>Keep only timestamps inside the active half-open window: <code>t &lt;= nowMs &amp;&amp; nowMs - t &lt; windowMs</code>, sorted ascending.</li>
            <li>If <code>limit &lt;= 0</code>, return <code>{ allowed: false, retryAfterMs: windowMs, keptTimestamps: active }</code>.</li>
            <li>If <code>active.length &gt;= limit</code>, block the request: return <code>{ allowed: false, retryAfterMs: Math.max(0, windowMs - (nowMs - active[0])), keptTimestamps: active }</code>.</li>
            <li>Otherwise allow the request and append <code>nowMs</code> to <code>keptTimestamps</code>.</li>
          </ul>`,
        starterCode: `function evaluateQuota(timestampsMs, nowMs, windowMs, limit) {
  return { allowed: true, retryAfterMs: 0, keptTimestamps: [] };
}`,
        exportNames: ["evaluateQuota"],
        hints: [
          `Filter active timestamps into a new array and sort numerically: <code>.sort((a, b) =&gt; a - b)</code>.`,
          `Handle <code>limit &lt;= 0</code> before checking <code>active.length &gt;= limit</code> (so <code>active[0]</code> is guaranteed defined when <code>limit &gt;= 1</code>!).`,
          `Notice exact expiry at <code>nowMs - t === windowMs</code> is evicted because we require strict <code>nowMs - t &lt; windowMs</code>.`,
        ],
        solutionNote: `Pure functions like <code>evaluateQuota</code> decouple tricky off-by-one time math from Android emulators and Spring contexts.`,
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
          { name: "Allows requests below limit and appends current timestamp", run: ({ evaluateQuota }, { assertEq }) => assertEq(evaluateQuota([100, 200], 300, 1000, 3), { allowed: true, retryAfterMs: 0, keptTimestamps: [100, 200, 300] }) },
          { name: "Blocks when active count reaches limit and computes retryAfterMs", run: ({ evaluateQuota }, { assertEq }) => assertEq(evaluateQuota([100, 200, 300], 400, 1000, 3), { allowed: false, retryAfterMs: 700, keptTimestamps: [100, 200, 300] }) },
          { name: "Evicts timestamp at exact window boundary (nowMs - t === windowMs)", run: ({ evaluateQuota }, { assertEq }) => assertEq(evaluateQuota([0, 200, 300], 1000, 1000, 3), { allowed: true, retryAfterMs: 0, keptTimestamps: [200, 300, 1000] }) },
          { name: "Handles limit <= 0 and never mutates input array", run: ({ evaluateQuota }, { assertEq }) => {
            const input = [300, 100];
            assertEq(evaluateQuota(input, 400, 1000, 0), { allowed: false, retryAfterMs: 1000, keptTimestamps: [100, 300] });
            assertEq(input, [300, 100]);
          }},
        ],
      },
    ],
    quizzes: [
      {
        id: "l09-q1",
        tag: "Vertical Slicing",
        prompt: "You need to add a rate-limited action across Android ViewModel/Repository or Spring Boot using AI. Which order minimizes debugging risk?",
        correctIndex: 1,
        summary: "Prove pure domain math first before wiring persistence or UI/HTTP layers.",
        options: [
          { text: "Generate UI, database, network, and unit tests together", why: "Creates a 250-line diff where framework wiring errors mask domain off-by-one bugs." },
          { text: "Verify pure quota policy first then wire layers", why: "Locks down tricky window boundary math in milliseconds before touching I/O plumbing." },
          { text: "Style error screens before picking core data types", why: "Burns Phase 2 clock on cosmetics while core invariants remain unbuilt." },
          { text: "Vendor an external gateway library without reading it", why: "Adds heavy unfamiliar code you cannot debug or defend under interviewer probing." },
        ],
      },
      {
        id: "l09-q2",
        tag: "Clock & Time Progress",
        prompt: "Why does incremental checkpointing protect your Hire verdict if an interviewer calls time 5 minutes earlier than expected?",
        correctIndex: 2,
        summary: "Every completed slice leaves working, tested software rather than a broken half-rewrite.",
        options: [
          { text: "Interviewers forgive broken code when prompts look polite", why: "Broken non-compiling code at time expiry heavily hurts coding rubric scores." },
          { text: "Checkpointing hides slow quadratic loops from code review", why: "Reviewers still inspect complexity; slicing simply keeps working checkpoints green." },
          { text: "You always hold a green verified working baseline", why: "A verified domain + service slice scores far higher than 300 uncompiled half-wired lines." },
          { text: "Platforms grant ten extra minutes after test execution", why: "Interview timers are fixed; disciplined slicing protects your fixed 60-minute budget." },
        ],
      },
      {
        id: "l09-q3",
        tag: "Android Unit Speed",
        prompt: "On Android, why does keeping Slice 1 pure Kotlin (no `android.content.Context`) accelerate TDD during a live BYOE interview?",
        correctIndex: 0,
        summary: "Pure JVM unit tests execute in milliseconds without launching an Android emulator.",
        options: [
          { text: "Standard JVM unit tests execute fast without emulators", why: "Local JUnit tests run in <100ms vs 20–40 seconds for instrumented device deploys!" },
          { text: "Android Studio blocks coroutines in instrument test folders", why: "Coroutines run in both unit and instrumented tests via `runTest`." },
          { text: "Pure functions skip Kotlin nullability checks at compile", why: "Kotlin enforces strict null safety everywhere." },
          { text: "Context classes cannot be imported inside ViewModel packages", why: "You *can* import Context, though avoiding it in ViewModels/Domain prevents leaks and speeds tests." },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Deque Upgrade", q: `"In Slice 2, if each user makes 5,000 requests per window, how do you avoid re-filtering and sorting the whole list on every request?"` },
      { title: "Probe 2 · Android Offline Quota", q: `"If you enforce a UX rate-limit on Android, why must the backend still enforce its own authoritative rate limiter?"` },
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
    lead: "Every candidate hits a moment where the AI invents a non-existent Kotlin Flow operator, wrong JDK API, or circular patch. Execute the 2-Strike Reset without losing composure.",
    sourceHtml: `<a href="../reference/audit-checklist.html">Audit Sheet: Prompt 5 Two-Strike Reset</a>`,
    stageGateNote: `Pause here and run Timed Mock <a href="../mocks/m01-android-mid-feed-cache.html">M01 (Android Mid Feed Cache)</a> before starting Phase 3!`,
    conceptHtml: `
      <p>Interviewers watch <em>how you react when the AI fails</em> even more closely than when it succeeds. Common 2027 hallucinations include inventing non-existent Room/Compose parameters, mixing Python 3.12 stdlib helpers (<code>datetime.UTC</code>, <code>itertools.batched</code>) into a Python 3.9 CoderPad runtime, calling <code>.add()</code> on Java's immutable <code>List.of(...)</code>, or proposing circular patches that oscillate between two broken tests.</p>
      <p>Enforce the <strong>2-Strike Reset Protocol</strong> without hesitation:</p>
      <ol>
        <li><strong>Strike 1:</strong> Feed back the <em>exact compiler error or failing assertion</em> (expected vs. actual)—never vague complaints like <em>"still broken, try again."</em></li>
        <li><strong>Strike 2 (Hard Stop!):</strong> If the second attempt still loops or hallucinates, <strong>stop prompting that thread immediately</strong>. Polluted chat context anchors the model to its own wrong assumption.</li>
        <li><strong>Reset &amp; Take the Wheel:</strong> Say calmly: <em>"The model is anchored on a wrong assumption—I'll isolate this 12-line helper directly."</em> Taking manual control for 90 seconds projects unmistakable Senior confidence.</li>
      </ol>`,
    workedDiffHtml: `
      <div class="code-figure">
        <div class="code-header">
          <span class="file-tag">TagGrouping.kt · Hallucinated Mutable Patch vs. Clean Manual Rescue</span>
          <span class="badge badge-rust">2-Strike Rescue</span>
        </div>
        <pre><code><span class="tok-cmt">// Hallucinated AI loop: case-drift ("Kotlin" != "kotlin"), duplicate IDs, unsorted!</span>
<span class="tok-bad">fun groupByTag(items: List&lt;TaggedItem&gt;): Map&lt;String, List&lt;String&gt;&gt; =</span>
<span class="tok-bad">    items.groupBy({ it.tag.trim() }, { it.id }) // keeps duplicates, mixed case, random order!</span>

<span class="tok-cmt">// 60-second manual rescue: normalized lowercase tag, sorted unique IDs, sorted tag output</span>
<span class="tok-good">fun groupByTag(items: List&lt;TaggedItem&gt;): List&lt;TagGroup&gt; =</span>
<span class="tok-good">    items.mapNotNull { item -&gt; item.tag.trim().lowercase().takeIf { it.isNotEmpty() }?.to(item.id) }</span>
<span class="tok-good">        .groupBy({ it.first }, { it.second })</span>
<span class="tok-good">        .map { (tag, ids) -&gt; TagGroup(tag, ids.distinct().sorted()) }</span>
<span class="tok-good">        .sortedBy { it.tag }</span></code></pre>
        <div class="code-caption">
          <strong>Key takeaway:</strong> Typing 6 clean lines of standard collection operators beats arguing with a confused chat thread for 8 minutes.
        </div>
      </div>`,
    langTabs: {
      kotlin: `data class TaggedItem(val id: String, val tag: String?)
data class TagGroup(val tag: String, val ids: List<String>)

fun groupByTag(items: List<TaggedItem>): List<TagGroup> {
    val buckets = HashMap<String, MutableSet<String>>()
    for (item in items) {
        val norm = item.tag?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: continue
        buckets.getOrPut(norm) { HashSet() }.add(item.id)
    }
    return buckets.entries
        .sortedBy { it.key }
        .map { (tag, ids) -> TagGroup(tag, ids.sorted()) }
}`,
      java: `// Beware AI calling List.of().add(...) -> throws UnsupportedOperationException!
public record TagGroup(String tag, List<String> ids) {}

public List<TagGroup> groupByTag(List<TaggedItem> items) {
    Map<String, Set<String>> map = new TreeMap<>(); // TreeMap keeps tags sorted ascending!
    for (TaggedItem item : items) {
        if (item == null || item.tag() == null) continue;
        String key = item.tag().trim().toLowerCase(Locale.ROOT);
        if (!key.isEmpty()) map.computeIfAbsent(key, k -> new TreeSet<>()).add(item.id());
    }
    return map.entrySet().stream()
        .map(e -> new TagGroup(e.getKey(), List.copyOf(e.getValue())))
        .toList();
}`,
      python: `# Python 3.9+ safe (no 3.12-only stdlib calls!)
def group_by_tag(items: list[dict]) -> list[dict]:
    buckets: dict[str, set[str]] = {}
    for item in items:
        raw_tag = item.get("tag") if isinstance(item, dict) else None
        if not isinstance(raw_tag, str):
            continue
        key = raw_tag.strip().lower()
        if key:
            buckets.setdefault(key, set()).add(item["id"])
    return [{"tag": k, "ids": sorted(buckets[k])} for k in sorted(buckets)]`,
    },
    juniorTrap: `"I pasted 'that still failed, please fix' five times in a row while the interviewer watched the clock burn."`,
    midSay: `"The model suggested an API missing in this runtime twice, so I'll close the chat and write this helper with standard collections."`,
    seniorSay: `"Two strikes show the assistant's context is polluted. I'm discarding that thread and writing the 10-line Map+Set aggregation directly to protect our Phase 2 schedule."`,
    labs: [
      {
        id: "l10-lab-1-hallucinated-fix",
        title: "Lab 1: Rescue a Broken AI 'Fix' for Case-Insensitive Tag Grouping",
        badge: "2-Strike Rescue",
        badgeClass: "badge-rust",
        filename: "grouping.js",
        promptHtml: `<p>An AI assistant looped twice trying to implement <code>groupByTag(items)</code> and left behind case-drift, duplicate IDs, and unsorted output. Take the keyboard and implement <code>groupByTag(items)</code> cleanly so that:</p>
          <ul>
            <li>Each valid item has <code>{ id: string, tag: string }</code>. Ignore nullish items, non-string tags, or tags that are empty after trimming whitespace.</li>
            <li>Normalize tags via <code>tag.trim().toLowerCase()</code>.</li>
            <li>Return an array of <code>{ tag, ids }</code> objects sorted <strong>ascending by <code>tag</code></strong>, where each <code>ids</code> array contains <strong>unique</strong> item IDs sorted <strong>ascending lexicographically</strong>.</li>
            <li>Do <strong>not</strong> mutate the input array or item objects.</li>
          </ul>`,
        starterCode: `function groupByTag(items) {
  // Broken AI patch: fails to lowercase, keeps duplicate IDs, returns unsorted object!
  const groups = {};
  for (const item of items) {
    const key = item.tag.trim();
    if (!groups[key]) groups[key] = [];
    groups[key].push(item.id);
  }
  return Object.entries(groups).map(([tag, ids]) => ({ tag, ids }));
}`,
        exportNames: ["groupByTag"],
        hints: [
          `Use <code>const buckets = new Map();</code> mapping normalized <code>lowerTag -&gt; new Set()</code> of IDs.`,
          `Skip invalid entries safely: <code>if (!item || typeof item.tag !== "string") continue; const key = item.tag.trim().toLowerCase(); if (!key) continue;</code>.`,
          `Convert entries and sort both tags and IDs with standard code-point comparison: <code>(a, b) =&gt; (a &lt; b ? -1 : a &gt; b ? 1 : 0)</code>.`,
        ],
        solutionNote: `<code>Map&lt;string, Set&lt;string&gt;&gt;</code> is the universal cross-language rescue primitive (` + "`HashMap<String, MutableSet<String>>`" + ` in Kotlin, ` + "`TreeMap<String, TreeSet<String>>`" + ` in Java, ` + "`dict[str, set[str]]`" + ` in Python).`,
        solutionCode: `function cmpStr(a, b) {
  return a < b ? -1 : a > b ? 1 : 0;
}

function groupByTag(items) {
  const buckets = new Map();
  for (const item of items || []) {
    if (!item || typeof item.tag !== "string") continue;
    const key = item.tag.trim().toLowerCase();
    if (!key) continue;
    if (!buckets.has(key)) buckets.set(key, new Set());
    buckets.get(key).add(item.id);
  }

  return Array.from(buckets.entries())
    .sort((a, b) => cmpStr(a[0], b[0]))
    .map(([tag, idSet]) => ({
      tag,
      ids: Array.from(idSet).sort(cmpStr),
    }));
}`,
        tests: [
          {
            name: "Groups case-insensitively, deduplicates IDs, and sorts tags + IDs",
            run: ({ groupByTag }, { assertEq }) => {
              const res = groupByTag([
                { id: "p2", tag: " Kotlin " },
                { id: "p1", tag: "kotlin" },
                { id: "p1", tag: "KOTLIN" },
                { id: "p3", tag: "Android" },
              ]);
              assertEq(res, [
                { tag: "android", ids: ["p3"] },
                { tag: "kotlin", ids: ["p1", "p2"] },
              ]);
            },
          },
          {
            name: "Skips blank, nullish, and non-string tags without crashing",
            run: ({ groupByTag }, { assertEq }) => {
              assertEq(
                groupByTag([{ id: "1", tag: "   " }, null, { id: "2", tag: null }, { id: "3", tag: "Compose" }]),
                [{ tag: "compose", ids: ["3"] }]
              );
            },
          },
          {
            name: "Handles reserved words like 'constructor' safely via Map",
            run: ({ groupByTag }, { assertEq }) => {
              assertEq(groupByTag([{ id: "b", tag: "constructor" }, { id: "a", tag: "Constructor" }]), [
                { tag: "constructor", ids: ["a", "b"] },
              ]);
            },
          },
        ],
      },
    ],
    quizzes: [
      {
        id: "l10-q1",
        tag: "2-Strike Rule",
        prompt: "Your AI assistant failed twice in a row to fix a Kotlin type mismatch inside a long chat thread. What is your best move?",
        correctIndex: 3,
        summary: "Stop feeding a polluted context loop—reset or fix the minimal line directly.",
        options: [
          { text: "Switch across four models pasting identical vague text", why: "Repeats the exact same under-specified prompt while burning valuable interview minutes." },
          { text: "Keep typing try again until tests turn green", why: "Signals helplessness and fills your Prompt Playback with blind trial-and-error." },
          { text: "Delete the failing test assertion and move ahead", why: "Triggers an automatic No-Hire red flag on engineering integrity." },
          { text: "Discard the loop and patch the minimal error", why: "Demonstrates calm ownership and resolves the compiler mismatch in under a minute." },
        ],
      },
      {
        id: "l10-q2",
        tag: "Runtime Hallucinations",
        prompt: "An LLM generates `List.of(\"a\", \"b\").add(\"c\")` in Java or `listOf(\"a\"). Mutable` cast in Kotlin. What happens at runtime?",
        correctIndex: 1,
        summary: "`List.of` returns an unmodifiable list that throws `UnsupportedOperationException` on mutation.",
        options: [
          { text: "Java runtime silently resizes immutable lists in place", why: "`List.of` collections strictly forbid structural mutation at runtime." },
          { text: "Calling add throws runtime exception on immutable lists", why: "`List.of` compiles against `java.util.List` (which has `add`), then throws at runtime!" },
          { text: "Garbage collection deletes every element inside the list", why: "GC never clears reachable objects; the `add` call throws immediately." },
          { text: "Compilers convert fixed lists into concurrent thread queues", why: "No automatic collection replacement happens at compile time." },
        ],
      },
      {
        id: "l10-q3",
        tag: "Android API Drift",
        prompt: "In an Android interview, Gemini invents a non-existent Compose modifier parameter that fails to compile. What scores highest?",
        correctIndex: 0,
        summary: "Use IDE autocomplete / real parameter signatures rather than guessing fake overloads.",
        options: [
          { text: "Inspect actual signature in IDE and adjust directly", why: "Shows real framework fluency and grounds your code in the project's actual Compose version." },
          { text: "Argue with chat insisting the parameter should exist", why: "Wastes clock time debating a probabilistic token predictor." },
          { text: "Downgrade your Gradle and Kotlin versions right away", why: "Destabilizes the build setup over a simple one-line call signature." },
          { text: "Wrap that compiler syntax error inside a try-catch", why: "Compile-time unresolved reference errors cannot be caught at runtime!" },
        ],
      },
    ],
    probes: [
      { title: "Probe 1 · Version Drift", q: `"Why do LLMs regularly mix Python 3.12 or Compose experimental APIs into older interview sandboxes, and how do you guard against it in 10 seconds?"` },
      { title: "Probe 2 · Stage Gate Check", q: `"Before moving to Phase 3, are you ready to start the 60-minute timer on Mock M01 (Android Mid Feed Cache)?"` },
    ],
  },
];
