# Teaching Notes & Learner Preferences

- **Background**: Junior Android developer aiming for a mid-level database job in 2027, then senior after production experience. Barely knows Android Room. Had not started any lesson on 2026-12-23.
- **Teaching Workflow (`/teach` skill active)**:
  - Ground every lesson in `MISSION.md`, `RESOURCES.md`, and `learning-records/*.md` (Zone of Proximal Development).
  - Build storage strength via retrieval practice, spacing, interleaving, and positive + negative verification tests.
  - Keep `reference/glossary.html` and `reference/postgres-sqlite-cheatsheet.html` as canonical quick-reference artifacts.
- **Format Preferences**:
  - Prefers interactive HTML files that run SQL directly in the browser (`assets/sql-asm.js` SQLite 3.45.2 engine, works offline via `file://`).
  - Wants automated verification checks (`Check Answer`) with positive + negative test assertions (non-cheatable, testing `EXPLAIN QUERY PLAN` and boundary failures where applicable).
  - Wants progressive hints (step-by-step) and a toggleable final answer with explanation.
  - Wants multiple-choice quizzes where **every option** explains why it is correct or wrong.
  - Wants a Master Plan HTML acting as a legend for the entire course, plus an end-to-end resume-grade capstone project (`PulseLedger`).
- **Quiz Design Rule (per `teach` skill)**: Keep all 4 options balanced in word count, character length, and technical formatting so option length or style never leaks the correct answer, and distribute correct answers evenly across A, B, C, and D.
- **Pedagogical Reminders**: Include a primary source recommendation and a reminder to ask follow-up questions to the AI teacher in lessons and references.

## Course structure (since 2026-12-23)
- Lessons 00–21 (4 labs + 6 quizzes each), then the capstone (5 + 5): 230 exercises. `master-plan.html` is the entry page.
- `practice/`: eight practices on a local PostgreSQL 19, run and checked by `db.sh`. Each belongs to one lesson (04, 07, 08, 10, 11, 13, 18, 20), which links to it.
- `reference/review.html`: spaced review. Cards live in `assets/review-cards.js` as `[lesson id, question, answer]`; the question is the storage key, so rewording it resets that card. Add about two cards for every new lesson.
- `reference/career-plan.html`: timeline, job titles, interview questions, mid-level against senior.

## Rules for changes
- A lab checker must accept every correct answer (also typed below the starter comments, or in lowercase) and must run SELECT answers on a second data set, so typed-in results fail. `assets/lab-kit.js` helps with this.
- No invented numbers. A figure needs a source, or it is a blank for the learner to fill in.
- Do not say that finishing the course makes someone senior.
- New PostgreSQL major versions come out each autumn: update the version text and Practice 8 then.
- `practice/` was checked piece by piece, not on a live server from start to finish. If a step fails for the learner, treat it as a course bug and fix it.
