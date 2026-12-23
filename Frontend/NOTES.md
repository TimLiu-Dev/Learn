# Teaching Notes & User Preferences

- **Background:** Junior Android + Junior Java/Kotlin Spring Boot Developer targeting **Senior Frontend / Fullstack Engineer in 2027**. Use Android & Spring Boot analogies as bridges, **without skipping foundational general backend/web concepts** (such as REST semantics, Dependency Injection from first principles, ACID transactions, auth fundamentals).
- **Curriculum Structure & Project Cadence:** `master-plan.html` covers Part 1 Frontend (24 lessons, React + Next.js) + Part 2 Node.js Backend (13 lessons B01–B13), aligned with all 10 `roadmap.sh` roadmaps (`frontend`, `html`, `css`, `javascript`, `typescript`, `react`, `angular`, `nextjs`, `ux-design`, `nodejs`).
  - Milestone 1 (after Phase 2): Vanilla HTML/CSS/JS app
  - Milestone 2 (after Phase 4): Pure React SPA
  - Milestone 3 (started after B08, finished after B11): OpsDeck API, a standalone Fastify + Drizzle + PostgreSQL service.
  - Milestone 4 (Fullstack Capstone): Next.js App Router web app on top of that API, in one `OpsDeck` monorepo.
- **Goal order (2026-12-23):** Gate 1 mid-level frontend, Gate 2 full-stack JavaScript, Gate 3 senior. See `learning-records/0003` and `0004`. The learner skips Angular: do not extend 11A–16A or offer it unless asked.
- **Labs simulate, gyms are real:** browser labs model libraries in plain JS. Real TypeScript and React practice lives in `projects/typescript-gym`, `projects/react-gym` and `projects/node-gym`; new framework lessons should send the learner there or to a milestone project.
- **Authoring rules:** the engine shuffles quiz options, so never refer to an option by letter or position, and never make the correct one conspicuously longest. Lab titles, prompts, hints and test messages render only `code`, `strong`, `em`, `br`; other tags show as text. Invented statistics are not allowed.
- **Last content audit:** 2026-12-23, against React 19.3, Next 16.5, Angular 22.3, TypeScript 7.1, Vite 8.4, Vitest 5.1, Node 26 LTS. Re-check version-specific claims before teaching a lesson more than about six months later.
- **Required Lesson Features (Benchmark established in Lesson 01):**
  1. **Runnable Code Examples** embedded directly inside the HTML.
  2. **Interactive Code Practice Labs** inside the HTML that execute in-browser, run automated assertion checks, and offer progressive hints plus a revealed final answer with explanation.
  3. **Diagnostic Multiple-Choice Quizzes** with balanced option lengths (no formatting giveaways) and explicit explanations of *why the right choice is correct* AND *why each wrong choice is wrong*.
  4. **Reusable Assets (`./assets/`)** so all lessons share one cohesive stylesheet, sandboxed lab runner, and quiz engine.
  5. **Reference Sheets (`./reference/`)** for compressed, printable quick review.
