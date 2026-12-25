# Teaching Notes & Preferences

## Learner
- Junior Android developer: Activities, `Looper`/`Handler`, Binder/AIDL as a user, coroutines, some NDK, ANRs, OOM. New to C, assembly and the kernel, so Lesson 00 comes first.
- Goal: mid-level in 2027, senior later through production work. Do not present the course as "senior in one year".
- Wants: check everything, comprehensive, current for 2027. Prefers plain English and short sentences.
- As of 2026-12-23 no lesson was started.

## Course structure
- File numbers are fixed. The **study order** is different: 00 01 02 03 17 · M1 · 04 05 06 · M2 · 07 08 09 · M3 · 10 11 18 · M4 · 12 13 14 15 · M5 · 19 20 21 22 · 16. It is stored in `master-plan.html` (`STUDY_PATH` and the table) and in the previous/next links of each lesson. Change all of them together.
- `assets/os-course.js` runs labs, quizzes, drafts and progress. Lab tests run in a Web Worker, so they must not use anything outside the test function.
- `practice/`: one exercise per lesson in a Lima VM (`oslab`). Outputs on the page are real, from Debian 13 on Apple Silicon.
- `reference/`: daily review (cards in `assets/review-cards.js`), career plan, glossary, cheat sheet, Android map.
- `aegis-os/`: starter code of the capstone. `solutions/milestone-1.patch` to `-5.patch` are tested solutions that build on each other. If the starter changes, make the patches again and test every stage with all older markers. Do not show them before a serious try: give hints first.
- `localStorage`: `os2027_progress_v1`, `os2027_drafts_v1`, `os2027_review_v1`, `os2027_capstone_ms_v1`, `os2027_theme`.

## Rules for new content
- Three labs with three hints each and a solution. The starter must fail, the solution must pass.
- Six quiz questions. Options of about the same length, correct answers spread over A–D, a reason for every option.
- Every lesson has a primary source, a practice exercise, review cards, and the reminder to ask the teacher.
- Say what a number was measured on, or leave the number out.
- In a session: start with a few review questions, and ask the learner to guess before running anything.
