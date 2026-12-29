/* Golden HTML Renderer & Strict Build-Time Verifier for Lessons L02-L32 and Mocks M01-M08 */
const fs = require("fs");
const path = require("path");

const ROOT = path.resolve(__dirname, "..");
const TOTAL_LESSONS = 32;
const BANNED_SUBSTRINGS = [
  "— wait:",
  "— wait,",
  "Let's return a Object.create",
  "Store tokens in EncryptedSharedPreferences",
];

function esc(str) {
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function renderNavbar(prefix) {
  return `      <nav class="nav-links">
        <a href="${prefix}/index.html">Master Plan</a>
        <a href="${prefix}/reference/company-matrix.html">Companies</a>
        <a href="${prefix}/reference/audit-checklist.html">Audit Sheet</a>
        <a href="${prefix}/reference/system-design-cheat-sheet.html">SysDesign</a>
        <a href="${prefix}/reference/glossary.html">Glossary</a>
        <a href="${prefix}/capstone/ledgerflow.html">Capstone</a>
      </nav>`;
}

function renderLangTabs(tabs) {
  if (!tabs) return "";
  // Option A order: Kotlin (Android/JVM) primary default -> Java (Spring Boot) -> Python
  const items = [];
  if (tabs.kotlin) items.push({ key: "kotlin", label: "Kotlin · Android / JVM", code: tabs.kotlin });
  if (tabs.java) items.push({ key: "java", label: "Java · Spring Boot", code: tabs.java });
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
    const ka = Object.keys(a),
      kb = Object.keys(b);
    return (
      ka.length === kb.length &&
      ka.every((k) => Object.prototype.hasOwnProperty.call(b, k) && deepEqual(a[k], b[k]))
    );
  }
  return false;
}

const helpers = {
  assertEq: (a, b, msg) => {
    if (!deepEqual(a, b))
      throw new Error(`${msg || ""} expected ${JSON.stringify(b)} got ${JSON.stringify(a)}`);
  },
  assertThrows: (fn, sub) => {
    let ok = false,
      m = "";
    try {
      fn();
    } catch (e) {
      ok = true;
      m = e && e.message ? e.message : String(e);
    }
    if (!ok) throw new Error("Expected throw");
    if (sub && !m.toLowerCase().includes(sub.toLowerCase()))
      throw new Error(`Wrong message: ${m}`);
  },
};

function verifyNoBannedText(ctxId, rawJson) {
  for (const banned of BANNED_SUBSTRINGS) {
    if (rawJson.includes(banned)) {
      throw new Error(`BANNED TEXT [${ctxId}]: contains "${banned}"`);
    }
  }
}

function verifyLab(lab) {
  const exp = lab.exportNames
    .map((n) => `${n}: (typeof ${n} !== "undefined" ? ${n} : undefined)`)
    .join(", ");
  const starterMod = new Function(`"use strict";\n${lab.starterCode}\nreturn { ${exp} };`)();
  const solMod = new Function(`"use strict";\n${lab.solutionCode}\nreturn { ${exp} };`)();
  let sPass = 0,
    solPass = 0;
  for (const t of lab.tests) {
    try {
      t.run(starterMod, helpers);
      sPass++;
    } catch (_) {}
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

function verifyQuizzes(ctxId, quizzes, minCount) {
  if (!quizzes || quizzes.length < minCount) {
    throw new Error(`TOO FEW QUIZZES [${ctxId}]: expected >= ${minCount}, got ${quizzes ? quizzes.length : 0}`);
  }
  for (const q of quizzes) {
    if (!q.options || q.options.length < 4) {
      throw new Error(`QUIZ OPTIONS < 4 [${ctxId} :: ${q.id}]`);
    }
    const counts = q.options.map((o) => o.text.trim().split(/\s+/).length);
    const unique = new Set(counts);
    if (unique.size !== 1) {
      throw new Error(
        `UNEQUAL WORD COUNTS [${ctxId} :: ${q.id}]: [${counts.join(",")}] -> ${q.options
          .map((o) => o.text)
          .join(" | ")}`
      );
    }
    const charCounts = q.options.map((o) => o.text.trim().length);
    const spread = Math.max(...charCounts) - Math.min(...charCounts);
    if (spread > 12) {
      throw new Error(
        `CHAR SPREAD > 12 (${spread}) [${ctxId} :: ${q.id}]: [${charCounts.join(",")}] -> ${q.options
          .map((o) => `"${o.text}" (${o.text.trim().length})`)
          .join(" | ")}`
      );
    }
  }
}

function renderLesson(lesson, prev, next) {
  verifyNoBannedText(lesson.id, serializeJsConfig(lesson));
  if (!lesson.langTabs || !lesson.langTabs.kotlin || !lesson.langTabs.java || !lesson.langTabs.python) {
    throw new Error(`MISSING LANG TABS (kotlin/java/python required) [${lesson.id}]`);
  }
  lesson.labs.forEach(verifyLab);
  verifyQuizzes(lesson.id, lesson.quizzes, 3);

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

  const hasWorkedDiff = Boolean(lesson.workedDiffHtml);
  let sec = 1;
  const conceptNum = sec++;
  const diffNum = hasWorkedDiff ? sec++ : null;
  const idiomsNum = sec++;
  const labsNum = sec++;
  const quizzesNum = sec++;
  const defenseNum = sec++;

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
        <span>2027 Tech Interviews · Android &amp; Backend</span>
      </a>
${renderNavbar("..")}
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
        <div class="eyebrow">${esc(lesson.phaseLabel)} · Lesson ${lesson.num} of ${TOTAL_LESSONS}</div>
        <h1>${esc(lesson.title)}</h1>
        <p class="lead">${lesson.lead}</p>

        <div class="meta-strip">
          <span><strong>Level:</strong> ${esc(lesson.levelLabel)}</span>
          <span><strong>Time:</strong> ${esc(lesson.timeLabel || "25–35 min")}</span>
          <span><strong>Hands-on:</strong> ${lesson.labs.length} runnable lab${lesson.labs.length === 1 ? "" : "s"} · ${lesson.quizzes.length} code quizzes</span>
          <span><strong>Stack:</strong> Kotlin (Primary) · Java · Python</span>
        </div>

        <h2 class="no-rule" id="concept">${conceptNum}. Core Mental Model &amp; Rubric Signal</h2>
        ${lesson.conceptHtml}

        ${
          hasWorkedDiff
            ? `<h2 id="worked-diff">${diffNum}. Worked Audit: Confidently Wrong vs. Production-Safe</h2>
        ${lesson.workedDiffHtml}`
            : ""
        }

        <h2 id="idioms">${idiomsNum}. Your Stack in Practice (Kotlin · Java · Python)</h2>
        ${lesson.idiomsIntro ? `<p>${lesson.idiomsIntro}</p>` : `<p>Inspect the <strong>Kotlin · Android / JVM</strong> primary idiom first, then compare how the exact same invariant translates to <strong>Java · Spring Boot</strong> and <strong>Python</strong>.</p>`}
        ${renderLangTabs(lesson.langTabs)}

        <div class="callout senior">
          <div class="callout-label">Junior Trap vs. Mid (L4/E4) vs. Senior (L5/E5) Narration</div>
          ${lesson.juniorTrap ? `<p><strong>Junior L3 trap to avoid:</strong> <em>${lesson.juniorTrap}</em></p>` : ""}
          <p><strong>Mid L4 sounds like:</strong> <em>${lesson.midSay}</em></p>
          <p><strong>Senior L5 sounds like:</strong> <em>${lesson.seniorSay}</em></p>
        </div>

        <h2 id="labs">${labsNum}. Runnable Code Practice (In-Browser + Cold Retry)</h2>
        <p>Run directly in the browser with <code>Cmd/Ctrl + Enter</code>. After passing, rewrite the core invariant cold in <strong>Kotlin</strong> (and click <strong>↻ Cold Retry</strong> 3+ days later to lock in long-term storage strength).</p>
        ${labsHtml}

        <h2 id="quizzes">${quizzesNum}. Code &amp; Judgment Quizzes (${lesson.quizzes.length} Equal-Length MCQs)</h2>
        <p>Every option has the exact same word count and tightly matched character length—zero formatting clues. Select an answer to inspect why the right option succeeds <em>and</em> why every distractor fails.</p>
        <div id="quiz-suite"></div>

        <h2 id="defense">${defenseNum}. Solo Verbal Defense Drill</h2>
        <div class="grid-2">
          ${lesson.probes
            .map(
              (p) => `<div class="card"><h4>${esc(p.title)}</h4><p><em>${p.q}</em></p></div>`
            )
            .join("")}
        </div>

        <div class="teacher-box">
          <h4>Ask Your Teacher Anything</h4>
          <p style="margin:0;">Say your Probe answers out loud first, then paste your answers or your Kotlin translation of today's lab into chat so I can review and grill you like a FAANG Mid/Senior interviewer. Quick sheets: <a href="../reference/audit-checklist.html">Audit Sheet</a> · <a href="../reference/system-design-cheat-sheet.html">System Design Sheet</a> · <a href="../reference/glossary.html">Glossary</a>.</p>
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
                : `<a class="nav-card" href="../mocks/m01-android-mid-feed-cache.html"><div class="nav-card-label">Next Phase →</div><div class="nav-card-title">Run Timed Mock Suite (M01–M08)</div></a>`
            }
          </div>
        </div>
      </article>

      <aside class="side-col">
        <div class="toc-card">
          <div class="toc-title">On this page</div>
          <ul class="toc-list">
            <li><a href="#concept">${conceptNum}. Core Concept</a></li>
            ${hasWorkedDiff ? `<li><a href="#worked-diff">${diffNum}. Worked AI Bug Diff</a></li>` : ""}
            <li><a href="#idioms">${idiomsNum}. Kotlin · Java · Python</a></li>
            <li><a href="#labs">${labsNum}. Runnable Code Labs (${lesson.labs.length})</a></li>
            <li><a href="#quizzes">${quizzesNum}. Code Quizzes (${lesson.quizzes.length})</a></li>
            <li><a href="#defense">${defenseNum}. Verbal Defense</a></li>
          </ul>
        </div>
        <div class="sidenote">
          <strong>Primary Source:</strong><br />
          ${lesson.sourceHtml}
        </div>
        ${lesson.stageGateNote ? `<div class="sidenote"><strong>Stage Gate Milestone:</strong><br />${lesson.stageGateNote}</div>` : ""}
        <div class="sidenote">
          <strong>Spaced Retrieval:</strong> Edits, test passes, and quiz scores save locally and flag <code>↻ Review Due</code> on the <a href="../index.html">Master Plan</a> after 3 days.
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
  verifyNoBannedText(mock.id, serializeJsConfig(mock));
  const labs = mock.labs || (mock.lab ? [mock.lab] : []);
  labs.forEach(verifyLab);
  verifyQuizzes(mock.id, mock.quizzes, 2);

  const minutes = mock.minutes || 60;
  const rubricCount = (mock.rubric || []).length;

  const labsHtml = labs.map((_, i) => `<div id="mock-lab-${i + 1}"></div>`).join("\n        ");
  const labScripts = labs
    .map(
      (lab, i) =>
        `createCodeLab(document.getElementById("mock-lab-${i + 1}"), ${serializeJsConfig({
          ...lab,
          lessonId: mock.id,
        })});`
    )
    .join("\n    ");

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
        <span>2027 Tech Interviews · Android &amp; Backend</span>
      </a>
${renderNavbar("..")}
      <div class="nav-progress" data-lesson-progress="${esc(mock.id)}" data-expected-labs="${labs.length}" data-expected-quiz="${mock.quizzes.length}" data-expected-rubric="${rubricCount}">
        <span>${esc(mock.code)}</span>
        <span class="progress-track"><span class="progress-fill" data-role="progress-fill"></span></span>
        <span data-role="progress-text">0%</span>
      </div>
    </div>
  </header>

  <main class="page">
    <div class="article-grid">
      <article class="main-col">
        <div class="eyebrow">Timed Mock Interview · ${esc(mock.code)} · ${esc(mock.track)}</div>
        <h1>${esc(mock.title)}</h1>
        <p class="lead">${mock.lead}</p>

        <div class="meta-strip">
          <span><strong>Level:</strong> ${esc(mock.levelLabel)}</span>
          <span><strong>Clock:</strong> ${minutes} minutes (${esc(mock.arcLabel || "3-Phase Arc")})</span>
          <span><strong>Company Style:</strong> ${esc(mock.companyStyle)}</span>
          <span><strong>Local Companion:</strong> <code>${esc(mock.localPath)}</code></span>
        </div>

        <div id="mock-hud"></div>

        <div class="callout">
          <div class="callout-label">How to Run This Solo Mock (Pretend I'm Watching Your Screen)</div>
          <p>${mock.rules}</p>
        </div>

        <h2 class="no-rule" id="phase1">${esc(mock.phase1Title || "Phase 1 · Read & Diagnose (Min 0–18)")}</h2>
        <div class="mock-phase-box">
          ${mock.phase1Html}
          ${mock.phase1Tabs ? renderLangTabs(mock.phase1Tabs) : ""}
        </div>

        <div style="margin:1rem 0;">
          <button type="button" class="btn btn-primary" data-reveal-target="phase2-panel" data-show-label="Unlock Phase 2 (After Phase 1)" data-hide-label="Hide Phase 2">Unlock Phase 2 (After Phase 1)</button>
        </div>
        <div id="phase2-panel" hidden>
          <h2 id="phase2">${esc(mock.phase2Title || "Phase 2 · Feature Extension (Min 18–42)")}</h2>
          <div class="mock-phase-box">
            ${mock.phase2Html}
            ${mock.phase2Tabs ? renderLangTabs(mock.phase2Tabs) : ""}
          </div>
          <div style="margin:1rem 0;">
            <button type="button" class="btn btn-primary" data-reveal-target="phase3-panel" data-show-label="Unlock Phase 3 + Curveball" data-hide-label="Hide Phase 3">Unlock Phase 3 + Curveball</button>
          </div>
        </div>

        <div id="phase3-panel" hidden>
          <h2 id="phase3">${esc(mock.phase3Title || "Phase 3 · Scale, Optimization & Curveball (Min 42–60)")}</h2>
          <div class="mock-phase-box curveball">
            <div class="callout-label" style="color:var(--rust);">Live Interviewer Curveball</div>
            ${mock.phase3Html}
          </div>
        </div>

        ${
          labs.length
            ? `<h2 id="sandbox">Runnable Browser Checkpoint${labs.length > 1 ? "s" : ""} (${labs.length})</h2>
        <p>Verify the core invariants right here in your browser${mock.localPath !== "Browser-native timed simulation" ? ` (and pair with <code>${esc(mock.localPath)}</code>)` : ""}.</p>
        ${labsHtml}`
            : ""
        }

        <h2 id="grill">Interviewer Follow-Up Grill (Answer Out Loud)</h2>
        <div class="grid-2">
          ${mock.grill.map((g) => `<div class="card"><h4>${esc(g.title)}</h4><p><em>${g.q}</em></p></div>`).join("")}
        </div>

        <h2 id="quiz">Post-Mock Audit Quiz (${mock.quizzes.length} Equal-Length MCQs)</h2>
        <div id="mock-quiz"></div>

        <h2 id="scorecard">Self-Scorecard (Mid L4 vs. Senior L5 Rubric)</h2>
        <div class="card" id="mock-scorecard"></div>

        <div class="teacher-box">
          <h4>Want Me to Grade Your Real Mock Run?</h4>
          <p style="margin:0;">Paste your prompt sequence (or design notes), final diff (Kotlin/Java/Python), and answers to the grill questions into chat—I'll score you line-by-line against a strict 2027 L4/L5 hiring rubric.</p>
        </div>

        <div class="lesson-footer">
          <div class="lesson-nav-cards">
            ${
              prev
                ? `<a class="nav-card" href="./${prev.slug}.html"><div class="nav-card-label">← Previous Mock</div><div class="nav-card-title">${esc(prev.code)}: ${esc(prev.title)}</div></a>`
                : `<a class="nav-card" href="../lessons/0032-junior-android-to-senior-leveling-defense.html"><div class="nav-card-label">← Lessons</div><div class="nav-card-title">L32: Junior Android → Mid/Senior Defense</div></a>`
            }
            ${
              next
                ? `<a class="nav-card" href="./${next.slug}.html"><div class="nav-card-label">Next Mock →</div><div class="nav-card-title">${esc(next.code)}: ${esc(next.title)}</div></a>`
                : `<a class="nav-card" href="../capstone/ledgerflow.html"><div class="nav-card-label">Final Build →</div><div class="nav-card-title">Capstone: LedgerFlow End-to-End</div></a>`
            }
          </div>
        </div>
      </article>

      <aside class="side-col">
        <div class="toc-card">
          <div class="toc-title">Mock Structure</div>
          <ul class="toc-list">
            <li><a href="#phase1">Phase 1</a></li>
            <li><a href="#phase2">Phase 2</a></li>
            <li><a href="#phase3">Phase 3 · Curveball</a></li>
            ${labs.length ? `<li><a href="#sandbox">Browser Checkpoint (${labs.length})</a></li>` : ""}
            <li><a href="#grill">Follow-Up Grill</a></li>
            <li><a href="#quiz">Audit Quiz (${mock.quizzes.length})</a></li>
            <li><a href="#scorecard">Rubric Scorecard</a></li>
          </ul>
        </div>
        <div class="sidenote">
          <strong>Local Practice Info:</strong><br />
          <code>${esc(mock.localCmd)}</code>
        </div>
      </aside>
    </div>
  </main>

  <script src="../assets/code-lab.js"></script>
  <script src="../assets/quiz.js"></script>
  <script src="../assets/lang-tabs.js"></script>
  <script src="../assets/mock-timer.js"></script>
  <script src="../assets/master-plan.js"></script>
  <script>
    initMockInterview(${serializeJsConfig({ id: mock.id, minutes, phases: mock.phases || null, rubric: mock.rubric })});
    ${labScripts}
    createQuizSuite(document.getElementById("mock-quiz"), ${serializeJsConfig({ id: mock.id + "-quiz", lessonId: mock.id, questions: mock.quizzes })});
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
    ...require("./data_p7_p9.js"),
  ];
  const mocks = require("./data_mocks.js");

  lessons.sort((a, b) => Number(a.num) - Number(b.num));
  if (lessons.length !== TOTAL_LESSONS - 1) {
    throw new Error(`Expected ${TOTAL_LESSONS - 1} generated lessons (L02-L32), got ${lessons.length}`);
  }
  const lesson01Meta = {
    num: "01",
    slug: "0001-anatomy-of-ai-assisted-rounds",
    title: "The Anatomy of an AI-Assisted Coding Round",
  };

  console.log(`Rendering & strictly verifying ${lessons.length} lessons (L02-L${TOTAL_LESSONS})...`);
  lessons.forEach((lesson, idx) => {
    const prev = idx === 0 ? lesson01Meta : lessons[idx - 1];
    const next = idx === lessons.length - 1 ? null : lessons[idx + 1];
    renderLesson(lesson, prev, next);
    console.log(
      `  OK L${lesson.num} -> lessons/${lesson.slug}.html (${lesson.labs.length} labs, ${lesson.quizzes.length} quizzes)`
    );
  });

  console.log(`Rendering & strictly verifying ${mocks.length} mock interviews (M01-M0${mocks.length})...`);
  mocks.forEach((mock, idx) => {
    const prev = idx === 0 ? null : mocks[idx - 1];
    const next = idx === mocks.length - 1 ? null : mocks[idx + 1];
    renderMock(mock, prev, next);
    const labCount = (mock.labs || (mock.lab ? [mock.lab] : [])).length;
    console.log(
      `  OK ${mock.code} -> mocks/${mock.slug}.html (${labCount} labs, ${mock.quizzes.length} quizzes)`
    );
  });
  console.log("ALL 32 LESSONS & 8 MOCKS GENERATED AND STRICTLY VERIFIED!");
}

module.exports = { verifyLab, verifyQuizzes, verifyNoBannedText, serializeJsConfig };
