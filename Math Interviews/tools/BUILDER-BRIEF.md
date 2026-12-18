# Lesson Builder Brief (shared by all builder subagents)

Workspace: `/Users/tl/Documents/Learns/Math Interviews` — a `/teach` workspace training a learner (starting fresh on timed math AND coding) to pass 2027 SWE math/logic/coding assessments, anchored on Epic Systems' 4-part SWE assessment (2-minute speed sprint, exact-entry word problems + LSAT-style logic, MIIS invented-language section, 3–4 plain-text Easy–Medium coding problems with no compiler), plus CCAT/SHL and algorithmic math coding. Language for all code: native JavaScript running offline in-browser.

## Read first (required)
1. `MISSION.md`, `NOTES.md`, `RESOURCES.md`
2. **The benchmark:** `lessons/0001-fraction-anchors-and-scaling-in-code.html` — copy its structure, tone, and markup exactly.
3. `assets/styles.css`, `assets/code-lab.js`, `assets/quiz-engine.js` — the components and the exact JSON config schemas they read (`example-config`, `lab-config`, `quiz-config`, `drill-config`, `mock-config`).
4. `master-plan.html` — the legend row for your lesson(s) (topic, benchmark, capstone module).

## Every lesson MUST contain (same order as Lesson 0001)
1. Header (eyebrow "Lesson 00NN · Phase X · ~N Minutes", h1, subtitle, badges for Track / Capstone module / Reference link).
2. Knowledge section(s) in `tufte-section` grid with `sidenote`s; tables where useful. Only the knowledge needed for the skill. Cite sources inline with links (prefer the RESOURCES.md entries, MDN, AoPS, official docs). Never invent facts about Epic's test; describe it as "candidates report…".
3. A `retrieval-drill` warm-up (5 items, exact numeric answers, each with a fastest-shortcut). For lessons ≥0003, include 1–2 interleaved items from EARLIER lessons (spacing/interleaving).
4. At least one `code-example` (runnable, uses console.log).
5. **Two `code-lab`s** (Capstone module tie-in in the title): starter code with comments (must NOT already pass tests), ≥3 progressive hints, ≥5 tests incl. edge cases, `solutionNote`, solution. Use `"tolerance"` on tests with float results. Unique lab `id`s prefixed `l<lessonnum>_`.
6. A `quiz-host` MCQ with **4–5 questions**, 4 options each, **exactly one correct**, every option with an explanation of why it is right/wrong, option texts within ±2 words of each other and similar length (no formatting clues), and **vary the correct position** (never all the same letter). At least 2 questions must include a `code` snippet to read/trace.
7. Where the lesson is a test-format lesson (sprint/word problems/logic/MIIS/CCAT/SHL/EV), add a lesson-specific timed `mock-engine` (fixed mode) with realistic items. Optional otherwise.
8. Section "Primary Source, Daily Drill & Your Tutor": one recommended highest-quality primary source, a daily drill instruction, and the "Ask Follow-Up Questions Anytime" callout naming the NEXT lesson.
9. Footer with prev / next lesson links and Master Plan link. Nav bar: Master Plan · this lesson (active) · its reference sheet.

## Also create one reference sheet per lesson
`reference/NN-<slug>.html` where NN is the two-digit lesson number (e.g. `reference/04-work-rates-pipes-ages.html`). Printable cheat sheet in the style of `reference/01-mental-math-and-js-toolkit.html` (formulas, templates, worked examples, JS snippets). Link it from the lesson. Only link to Reference 01, your own references, lessons, and master-plan.

## Canonical lesson filenames (use these exact names for prev/next links)
0001-fraction-anchors-and-scaling-in-code.html, 0002-percent-chunking-and-sprint-generators.html, 0003-number-and-letter-series.html, 0004-work-rates-pipes-and-ages.html, 0005-relative-speed-and-clock-offsets.html, 0006-doubling-traps-and-mixtures.html, 0007-lsat-logic-puzzles.html, 0008-miis-spec-parsing.html, 0009-plain-text-coding-and-trace-tables.html, 0010-epic-coding-archetypes.html, 0011-ccat-rapid-switching.html, 0012-shl-data-tables.html, 0013-algorithmic-math-modulo-gcd-combinatorics.html, 0014-bayes-and-monte-carlo.html, 0015-expected-value-and-speed-discipline.html, 0016-capstone-preppulse.html

## Rules
- Do NOT edit `assets/styles.css`, `assets/code-lab.js`, `assets/quiz-engine.js`, `master-plan.html`, other builders' lessons, or MISSION/NOTES/RESOURCES. If you truly need a new reusable component, add a NEW file `assets/<descriptive-name>.js|css` and report it.
- Double-check every math answer by computing it (use `node -e`). Wrong answers are the worst possible bug in this course.
- JSON inside `<script type="application/json">` must be valid JSON (escape `"` and newlines inside strings; do not use `</script>` inside strings). HTML in quiz `prompt` is allowed; `options[].text` is plain text.
- Difficulty: learner is starting fresh — teach concretely, but labs should feel like real interview tasks by the later lessons.
- **Verify before finishing:** `node tools/verify-lessons.js lessons/<yours>.html reference/<yours>.html` must report 0 errors and ideally 0 warnings. Fix and rerun until clean.
- Final reply: list files created, verifier output summary, any new assets, and any notes for the coordinator (e.g. new glossary terms worth adding). Keep it short.
