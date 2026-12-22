/* Golden HTML Renderer & Build-Time Verifier for Lessons L02-L24 and Mocks M01-M06 */
const fs = require("fs");
const path = require("path");

const ROOT = path.resolve(__dirname, "..");

function esc(str) {
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function renderLangTabs(tabs) {
  if (!tabs) return "";
  const items = [];
  if (tabs.java) items.push({ key: "java", label: "Java · Spring Boot", code: tabs.java });
  if (tabs.kotlin) items.push({ key: "kotlin", label: "Kotlin · Android / JVM", code: tabs.kotlin });
  if (tabs.python) items.push({ key: "python", label: "Python", code: tabs.python });
  if (!items.length) return "";
  return `
    <div class="lang-tabs">
      <div class="lang-tab-bar" role="tablist">
        ${items
          .map(
            (it, i) =>
              `<button type="button" class="lang-tab-btn${i === 0 ? " active" : ""}" data-lang="${it.key}">${esc(it.label)}</button>`
          )
          .join("")}
      </div>
      ${items
        .map(
          (it, i) =>
            `<pre data-lang-panel="${it.key}"${i === 0 ? "" : " hidden"}><code>${esc(it.code)}</code></pre>`
        )
        .join("")}
    </div>`;
}

function serializeJsConfig(obj) {
  // Properly serialize functions inside test objects
  if (typeof obj === "function") return obj.toString();
  if (Array.isArray(obj)) return "[" + obj.map(serializeJsConfig).join(",") + "]";
  if (obj && typeof obj === "object") {
    return (
      "{" +
      Object.entries(obj)
        .map(([k, v]) => `${JSON.stringify(k)}:${serializeJsConfig(v)}`)
        .join(",") +
      "}"
    );
  }
  return JSON.stringify(obj);
}

function deepEqual(a, b) {
  if (Object.is(a, b)) return true;
  if (typeof a !== typeof b || a === null || b === null) return false;
  if (Array.isArray(a) && Array.isArray(b)) {
    return a.length === b.length && a.every((v, i) => deepEqual(v, b[i]));
  }
  if (typeof a === "object" && typeof b === "object") {
    const ka = Object.keys(a), kb = Object.keys(b);
    return ka.length === kb.length && ka.every((k) => Object.prototype.hasOwnProperty.call(b, k) && deepEqual(a[k], b[k]));
  }
  return false;
}

const helpers = {
  assertEq: (a, b, msg) => {
    if (!deepEqual(a, b)) throw new Error(`${msg || ""} expected ${JSON.stringify(b)} got ${JSON.stringify(a)}`);
  },
  assertThrows: (fn, sub) => {
    let ok = false, m = "";
    try { fn(); } catch (e) { ok = true; m = e && e.message ? e.message : String(e); }
    if (!ok) throw new Error("Expected throw");
    if (sub && !m.toLowerCase().includes(sub.toLowerCase())) throw new Error(`Wrong message: ${m}`);
  },
};

function verifyLab(lab) {
  const exp = lab.exportNames.map((n) => `${n}: (typeof ${n} !== "undefined" ? ${n} : undefined)`).join(", ");
  const starterMod = new Function(`"use strict";\n${lab.starterCode}\nreturn { ${exp} };`)();
  const solMod = new Function(`"use strict";\n${lab.solutionCode}\nreturn { ${exp} };`)();
  let sPass = 0, solPass = 0;
  for (const t of lab.tests) {
    try { t.run(starterMod, helpers); sPass++; } catch (_) {}
    try {
      t.run(solMod, helpers);
      solPass++;
    } catch (e) {
      throw new Error(`SOLUTION FAILED [${lab.id} :: ${t.name}]: ${e.message}`);
    }
  }
  if (sPass === lab.tests.length) {
    throw new Error(`STARTER UNEXPECTEDLY PASSED ALL [${lab.id}]`);
  }
  if (solPass !== lab.tests.length) {
    throw new Error(`SOLUTION INCOMPLETE [${lab.id}]: ${solPass}/${lab.tests.length}`);
  }
}

function verifyQuizzes(lessonId, quizzes) {
  for (const q of quizzes) {
    const counts = q.options.map((o) => o.text.trim().split(/\s+/).length);
    const unique = new Set(counts);
    if (unique.size !== 1) {
      throw new Error(`UNEQUAL WORD COUNTS [${lessonId} :: ${q.id}]: [${counts.join(",")}] -> ${q.options.map((o) => o.text).join(" | ")}`);
    }
  }
}

function renderLesson(lesson, prev, next) {
  lesson.labs.forEach(verifyLab);
  verifyQuizzes(lesson.id, lesson.quizzes);

  const labsHtml = lesson.labs.map((_, i) => `<div id="lab-${i + 1}"></div>`).join("\n        ");
  const labScripts = lesson.labs
    .map(
      (lab, i) =>
        `createCodeLab(document.getElementById("lab-${i + 1}"), ${serializeJsConfig({
          ...lab,
          lessonId: lesson.id,
        })});`
    )
    .join("\n    ");

  const quizScript = `createQuizSuite(document.getElementById("quiz-suite"), ${serializeJsConfig({
    id: `${lesson.id}-quiz`,
    lessonId: lesson.id,
    questions: lesson.quizzes,
  })});`;

  const html = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Lesson ${lesson.num}: ${esc(lesson.title)}</title>
  <link rel="stylesheet" href="../assets/styles.css" />
</head>
<body>
  <header class="topbar">
    <div class="topbar-inner">
      <a class="brand" href="../index.html">
        <span class="brand-mark">AI</span>
        <span>AI-Assisted Coding Interviews · 2027</span>
      </a>
      <nav class="nav-links">
        <a href="../index.html">Master Plan</a>
        <a href="../reference/company-matrix.html">Companies</a>
        <a href="../reference/audit-checklist.html">Audit Sheet</a>
        <a href="../reference/glossary.html">Glossary</a>
        <a href="../capstone/ledgerflow.html">Capstone</a>
      </nav>
      <div class="nav-progress" data-lesson-progress="${esc(lesson.id)}" data-expected-labs="${lesson.labs.length}" data-expected-quiz="${lesson.quizzes.length}">
        <span>L${lesson.num}</span>
        <span class="progress-track"><span class="progress-fill" data-role="progress-fill"></span></span>
        <span data-role="progress-text">0%</span>
      </div>
    </div>
  </header>

  <main class="page">
    <div class="article-grid">
      <article class="main-col">
        <div class="eyebrow">${esc(lesson.phaseLabel)} · Lesson ${lesson.num} of 24</div>
        <h1>${esc(lesson.title)}</h1>
        <p class="lead">${lesson.lead}</p>

        <div class="meta-strip">
          <span><strong>Level:</strong> ${esc(lesson.levelLabel)}</span>
          <span><strong>Time:</strong> ${esc(lesson.timeLabel || "20–30 min")}</span>
          <span><strong>Hands-on:</strong> ${lesson.labs.length} runnable lab${lesson.labs.length === 1 ? "" : "s"} · ${lesson.quizzes.length} code quizzes</span>
          <span><strong>Stack:</strong> Java · Kotlin · Python</span>
        </div>

        <h2 class="no-rule" id="concept">1. Core Concept &amp; Rubric Signal</h2>
        ${lesson.conceptHtml}

        ${lesson.langTabs ? `<h2 id="idioms">2. Your Stack in Practice (Java · Kotlin · Python)</h2>
        ${lesson.idiomsIntro ? `<p>${lesson.idiomsIntro}</p>` : ""}
        ${renderLangTabs(lesson.langTabs)}` : ""}

        <div class="callout senior">
          <div class="callout-label">Mid (L4/E4) vs. Senior (L5/E5) Narration</div>
          <p><strong>Mid L4 sounds like:</strong> <em>${lesson.midSay}</em></p>
          <p><strong>Senior L5 sounds like:</strong> <em>${lesson.seniorSay}</em></p>
        </div>

        <h2 id="labs">${lesson.langTabs ? "3" : "2"}. Runnable Code Practice (In-Browser + Checks)</h2>
        <p>Run directly in the browser with <code>Cmd/Ctrl + Enter</code>. Try without hints first, then use progressive hints and inspect the final reference answer after passing.</p>
        ${labsHtml}

        <h2 id="quizzes">${lesson.langTabs ? "4" : "3"}. Code &amp; Judgment Quizzes (Equal-Length Choices)</h2>
        <p>Every choice has the exact same word count—zero formatting clues. Answer to see why the right choice succeeds <em>and</em> why every distractor fails.</p>
        <div id="quiz-suite"></div>

        <h2 id="defense">${lesson.langTabs ? "5" : "4"}. Solo Verbal Defense Drill</h2>
        <div class="grid-2">
          ${lesson.probes
            .map(
              (p) => `<div class="card"><h4>${esc(p.title)}</h4><p><em>${p.q}</em></p></div>`
            )
            .join("")}
        </div>

        <div class="teacher-box">
          <h4>Ask Your Teacher Anything</h4>
          <p style="margin:0;">Practice saying your Probe answers out loud, or paste them into chat and I'll grill you like a Mid/Senior interviewer. Reference links: <a href="../reference/audit-checklist.html">Audit Sheet</a> · <a href="../reference/glossary.html">Glossary</a> · <a href="../reference/company-matrix.html">Company Matrix</a>.</p>
        </div>

        <div class="lesson-footer">
          <div class="lesson-nav-cards">
            ${
              prev
                ? `<a class="nav-card" href="./${prev.slug}.html"><div class="nav-card-label">← Previous</div><div class="nav-card-title">L${prev.num}: ${esc(prev.title)}</div></a>`
                : `<a class="nav-card" href="../index.html"><div class="nav-card-label">← Legend</div><div class="nav-card-title">Master Plan</div></a>`
            }
            ${
              next
                ? `<a class="nav-card" href="./${next.slug}.html"><div class="nav-card-label">Next Lesson →</div><div class="nav-card-title">L${next.num}: ${esc(next.title)}</div></a>`
                : `<a class="nav-card" href="../mocks/m01-android-mid-feed-cache.html"><div class="nav-card-label">Next Phase →</div><div class="nav-card-title">Start Mock AI Interview #1</div></a>`
            }
          </div>
        </div>
      </article>

      <aside class="side-col">
        <div class="toc-card">
          <div class="toc-title">On this page</div>
          <ul class="toc-list">
            <li><a href="#concept">1. Core Concept</a></li>
            ${lesson.langTabs ? `<li><a href="#idioms">2. Java · Kotlin · Python</a></li>` : ""}
            <li><a href="#labs">${lesson.langTabs ? "3" : "2"}. Runnable Code Labs</a></li>
            <li><a href="#quizzes">${lesson.langTabs ? "4" : "3"}. Code Quizzes</a></li>
            <li><a href="#defense">${lesson.langTabs ? "5" : "4"}. Verbal Defense</a></li>
          </ul>
        </div>
        <div class="sidenote">
          <strong>Primary Source:</strong><br />
          ${lesson.sourceHtml}
        </div>
        <div class="sidenote">
          <strong>Persistence:</strong> Edits, test passes, and quiz scores auto-save in your browser and update the <a href="../index.html">Master Plan</a>.
        </div>
      </aside>
    </div>
  </main>

  <script src="../assets/code-lab.js"></script>
  <script src="../assets/quiz.js"></script>
  <script src="../assets/lang-tabs.js"></script>
  <script src="../assets/master-plan.js"></script>
  <script>
    ${labScripts}
    ${quizScript}
  </script>
</body>
</html>`;

  const outPath = path.join(ROOT, "lessons", `${lesson.slug}.html`);
  fs.writeFileSync(outPath, html, "utf8");
  return outPath;
}

function renderMock(mock, prev, next) {
  if (mock.lab) verifyLab(mock.lab);
  if (mock.quizzes && mock.quizzes.length) verifyQuizzes(mock.id, mock.quizzes);

  const html = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>${esc(mock.code)}: ${esc(mock.title)}</title>
  <link rel="stylesheet" href="../assets/styles.css" />
</head>
<body>
  <header class="topbar">
    <div class="topbar-inner">
      <a class="brand" href="../index.html">
        <span class="brand-mark">AI</span>
        <span>AI-Assisted Coding Interviews · 2027</span>
      </a>
      <nav class="nav-links">
        <a href="../index.html">Master Plan</a>
        <a href="../reference/company-matrix.html">Companies</a>
        <a href="../reference/audit-checklist.html">Audit Sheet</a>
        <a href="../reference/glossary.html">Glossary</a>
        <a href="../capstone/ledgerflow.html">Capstone</a>
      </nav>
    </div>
  </header>

  <main class="page">
    <div class="article-grid">
      <article class="main-col">
        <div class="eyebrow">Mock AI Interview · ${esc(mock.code)} · ${esc(mock.track)}</div>
        <h1>${esc(mock.title)}</h1>
        <p class="lead">${mock.lead}</p>

        <div class="meta-strip">
          <span><strong>Level:</strong> ${esc(mock.levelLabel)}</span>
          <span><strong>Clock:</strong> 60 minutes (3-Phase Arc)</span>
          <span><strong>Company Style:</strong> ${esc(mock.companyStyle)}</span>
          <span><strong>Local Companion:</strong> <code>${esc(mock.localPath)}</code></span>
        </div>

        <div id="mock-hud"></div>

        <div class="callout">
          <div class="callout-label">How to Run This Solo Mock (Pretend I'm Watching Your Screen)</div>
          <p>${mock.rules}</p>
        </div>

        <h2 class="no-rule" id="phase1">Phase 1 · Read &amp; Diagnose (Min 0–18)</h2>
        <div class="mock-phase-box">
          ${mock.phase1Html}
          ${mock.phase1Tabs ? renderLangTabs(mock.phase1Tabs) : ""}
        </div>

        <div style="margin:1rem 0;">
          <button type="button" class="btn btn-primary" data-reveal-target="phase2-panel" data-show-label="Unlock Phase 2 (After Phase 1 Works)" data-hide-label="Hide Phase 2">Unlock Phase 2 (After Phase 1 Works)</button>
        </div>
        <div id="phase2-panel" hidden>
          <h2 id="phase2">Phase 2 · Feature Extension (Min 18–42)</h2>
          <div class="mock-phase-box">
            ${mock.phase2Html}
            ${mock.phase2Tabs ? renderLangTabs(mock.phase2Tabs) : ""}
          </div>
          <div style="margin:1rem 0;">
            <button type="button" class="btn btn-primary" data-reveal-target="phase3-panel" data-show-label="Unlock Phase 3 + Curveball" data-hide-label="Hide Phase 3">Unlock Phase 3 + Curveball</button>
          </div>
        </div>

        <div id="phase3-panel" hidden>
          <h2 id="phase3">Phase 3 · Scale, Optimization &amp; Curveball (Min 42–60)</h2>
          <div class="mock-phase-box curveball">
            <div class="callout-label" style="color:var(--rust);">Live Requirement Curveball</div>
            ${mock.phase3Html}
          </div>
        </div>

        ${mock.lab ? `<h2 id="sandbox">Runnable Browser Checkpoint (Core Logic)</h2>
        <p>Verify the core invariant right here in your browser (or run the full companion test suite in <code>${esc(mock.localPath)}</code>).</p>
        <div id="mock-lab"></div>` : ""}

        <h2 id="grill">Interviewer Follow-Up Grill (Answer Out Loud)</h2>
        <div class="grid-2">
          ${mock.grill.map((g) => `<div class="card"><h4>${esc(g.title)}</h4><p><em>${g.q}</em></p></div>`).join("")}
        </div>

        ${mock.quizzes && mock.quizzes.length ? `<h2 id="quiz">Post-Mock Audit Quiz</h2><div id="mock-quiz"></div>` : ""}

        <h2 id="scorecard">Self-Scorecard (Mid L4 vs. Senior L5 Rubric)</h2>
        <div class="card" id="mock-scorecard"></div>

        <div class="teacher-box">
          <h4>Want Me to Grade Your Real Mock Run?</h4>
          <p style="margin:0;">Paste your prompt sequence, final diff (Java/Kotlin/Python), and answers to the grill questions into chat—I'll score you line-by-line against the target company rubric.</p>
        </div>

        <div class="lesson-footer">
          <div class="lesson-nav-cards">
            ${prev ? `<a class="nav-card" href="./${prev.slug}.html"><div class="nav-card-label">← Previous Mock</div><div class="nav-card-title">${esc(prev.code)}: ${esc(prev.title)}</div></a>` : `<a class="nav-card" href="../lessons/0024-hybrid-loop-survival.html"><div class="nav-card-label">← Lessons</div><div class="nav-card-title">L24: Hybrid-Loop Survival</div></a>`}
            ${next ? `<a class="nav-card" href="./${next.slug}.html"><div class="nav-card-label">Next Mock →</div><div class="nav-card-title">${esc(next.code)}: ${esc(next.title)}</div></a>` : `<a class="nav-card" href="../capstone/ledgerflow.html"><div class="nav-card-label">Final Build →</div><div class="nav-card-title">Capstone: LedgerFlow End-to-End</div></a>`}
          </div>
        </div>
      </article>

      <aside class="side-col">
        <div class="toc-card">
          <div class="toc-title">Mock Structure</div>
          <ul class="toc-list">
            <li><a href="#phase1">Phase 1 · Fix (0–18m)</a></li>
            <li><a href="#phase2">Phase 2 · Extend (18–42m)</a></li>
            <li><a href="#phase3">Phase 3 · Curveball (42–60m)</a></li>
            ${mock.lab ? `<li><a href="#sandbox">Browser Checkpoint</a></li>` : ""}
            <li><a href="#grill">Follow-Up Grill</a></li>
            <li><a href="#scorecard">Rubric Scorecard</a></li>
          </ul>
        </div>
        <div class="sidenote">
          <strong>Local Run Command:</strong><br />
          <code>${esc(mock.localCmd)}</code>
        </div>
      </aside>
    </div>
  </main>

  <script src="../assets/code-lab.js"></script>
  <script src="../assets/quiz.js"></script>
  <script src="../assets/lang-tabs.js"></script>
  <script src="../assets/mock-timer.js"></script>
  <script>
    initMockInterview(${serializeJsConfig({ id: mock.id, minutes: 60, rubric: mock.rubric })});
    ${mock.lab ? `createCodeLab(document.getElementById("mock-lab"), ${serializeJsConfig({ ...mock.lab, lessonId: mock.id })});` : ""}
    ${mock.quizzes && mock.quizzes.length ? `createQuizSuite(document.getElementById("mock-quiz"), ${serializeJsConfig({ id: mock.id + "-quiz", lessonId: mock.id, questions: mock.quizzes })});` : ""}
  </script>
</body>
</html>`;

  const outPath = path.join(ROOT, "mocks", `${mock.slug}.html`);
  fs.mkdirSync(path.dirname(outPath), { recursive: true });
  fs.writeFileSync(outPath, html, "utf8");
  return outPath;
}

if (require.main === module) {
  const lessons = [
    ...require("./data_p0_p2.js"),
    ...require("./data_p3_p4.js"),
    ...require("./data_p5_p6.js"),
  ];
  const mocks = require("./data_mocks.js");

  lessons.sort((a, b) => Number(a.num) - Number(b.num));
  const lesson01Meta = { num: "01", slug: "0001-anatomy-of-ai-assisted-rounds", title: "The Anatomy of an AI-Assisted Coding Round" };

  console.log(`Rendering & verifying ${lessons.length} lessons...`);
  lessons.forEach((lesson, idx) => {
    const prev = idx === 0 ? lesson01Meta : lessons[idx - 1];
    const next = idx === lessons.length - 1 ? null : lessons[idx + 1];
    renderLesson(lesson, prev, next);
    console.log(`  OK L${lesson.num} -> lessons/${lesson.slug}.html (${lesson.labs.length} labs, ${lesson.quizzes.length} quizzes)`);
  });

  console.log(`Rendering & verifying ${mocks.length} mock AI interviews...`);
  mocks.forEach((mock, idx) => {
    const prev = idx === 0 ? null : mocks[idx - 1];
    const next = idx === mocks.length - 1 ? null : mocks[idx + 1];
    renderMock(mock, prev, next);
    console.log(`  OK ${mock.code} -> mocks/${mock.slug}.html`);
  });
  console.log("ALL LESSONS & MOCKS GENERATED AND VERIFIED!");
}
