# Fixing the independent Part 1 review (brief for fixers)

An independent reviewer read Part 1 lessons and wrote `audit/review3-steps-AA-BB.md`. Your job is to fix what is confirmed. The course lives in `/Users/tl/Documents/Learns/Networking`. Today is 2026-12-22. The learner is about to start Step 1.

## Rules
- **Re-verify every finding first.** Reviewers can be wrong. Use the cited source, a primary source, or a reproducible check.
  - **Confirmed:** fix it.
  - **Wrong:** reject it, and give the reason in your report.
  - **Partly right:** fix the part that's right.
- **Fix every severity.** P3 items are usually one-line fixes, so do them too.
- **Uncertain items:** don't guess an answer and present it as fact. Make the lesson robust instead: add a short note like "If you see X instead, that's because Y", or change the step so it works either way.
- **Graded Java labs** (see `scripts/validate_labs.py` for how starter, solution and tests are stored):
  - Where a reviewer showed that a wrong solution passes, or a case goes untested, add tests that catch it.
  - Mutation-check each lab you touch: write one or two plausible wrong solutions in your own scratch file (use a unique name; others work in parallel) and confirm they fail. Then confirm the real solution passes and the starter fails.
  - Keep the `SUMMARY:x/y` harness output.
- **Code examples:** run any Java example you change on JDK 25 (`/opt/homebrew/opt/openjdk@25/bin/java`) and update the shown output to match. Kotlin can't be compiled here, so keep Kotlin changes simple and read them twice.
- **Keep the style.**
  - Follow the conventions in `NOTES.md`.
  - Quiz rules:
    - 4 options of similar length;
    - the correct one is never the longest;
    - a `data-why` on every option;
    - `data-answer` is 0-based;
    - no 3 identical answer positions in a row within a quiz.
  - Spaced review items (between `<!-- spaced-review:start -->` and `<!-- spaced-review:end -->`) may be edited in place. The HTML is their source of truth. Keep the markup and the `data-key`.
- **Scope.**
  - Edit only the lessons in your range.
  - If a finding needs a change in another lesson, or in `reference/*.html`, `CURRICULUM.md` or `index.html`, don't edit it. List it under "Shared changes needed".
  - If you change a fact that a later lesson's Warm-up or Spaced review box relies on, also list it there. Find those with `grep -l 'href="00NN-' lessons/*.html`.
  - Never touch `<nav class="lesson-nav">` blocks, `scripts/` or git, and install nothing.

## Verify before reporting
- `python3 scripts/validate_labs.py | tail -1`: all pass.
- `python3 scripts/check_starters.py | grep -v '^ok'`: empty.
- `python3 scripts/audit_course.py`: none of your lessons listed.

## Report (your final message)
- A table: `Finding ID | Outcome (fixed / partly fixed / rejected / mitigated) | What changed, or why rejected`.
- Mutation checks you ran.
- Shared changes needed.
- Anything still uncertain.
