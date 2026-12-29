# Pre-launch curriculum audit and end-to-end upgrade

On 2026-12-27, before starting Lesson 0000, the learner asked for a full end-to-end audit and upgrade of the master plan, every lesson, the interactive runtime, and 2027 alignment.

**Evidence:** Automated audit (`tools/check-course.mjs`), full structural scan of all lessons/assets/projects, and live web verification of late-2026/2027 version/spec claims.

**Key fixes and additions:**
- **Engine & UX fixes:** Guarded `code-lab.js` against missing `solutionExplanationHtml` and scoped the reference-answer check so honest learners writing short idiomatic code without viewing the solution are never falsely blocked; updated `course-shell.js` with per-stage progress counters, explicit `Practice to do` status badges, and a spaced-repetition review mode banner with live completion feedback; strengthened `tools/check-course.mjs` to check `solutionExplanationHtml`, `>= 3` hints, sequential `<h2>` numbering, raw Markdown backticks, and `projects/*.html` links.
- **Sequencing & scope alignment:** Added Lesson `0059` (FastAPI, Pydantic v2 & Async HTTP Testing) right before AegisOps M1; moved `0045` and `0046` right after `0012` so Docker Postgres is already running before the deadlock lab; added printable `reference/fde-cli-and-debugging.html`; resolved the `MISSION.md` Android out-of-scope contradiction and separated Stage 1 (`0/32`) readiness from optional Stages 2–4.
- **Lesson quality parity (`0045`–`0058`):** Fixed duplicate `2.` headings, raw Markdown backticks, and the `0054` `DirectByteBuffer` / `onTrimMemory` race condition; added `solutionExplanationHtml`, 3rd hints, glossary links, deeper worked prose, and replaced all straw-man quiz distractors with plausible engineering misconceptions.
- **2027 additions:** Added enterprise cloud model gateway guidance (AWS Bedrock, GCP Vertex AI, Azure AI Foundry) to `0027`/`0041`, context engineering & session compaction to `0017`, and AI-allowed vs. AI-free coding round guidance to `0044`; synced `aegisops/.github/workflows/ci.yml`.
