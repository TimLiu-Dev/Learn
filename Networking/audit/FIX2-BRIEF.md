# Fixing the independent Part 2 review (brief for fixers)

An independent reviewer read your lessons and wrote `audit/review2-steps-AA-BB.md`. Your job is to fix what is confirmed. The course lives in `/Users/tl/Documents/Learns/Networking`. Today is 2026-12-22.

## Rules
- **Re-verify every finding first.** Reviewers can be wrong. Use the cited source, a primary source, or a reproducible check.
  - **Confirmed:** fix it.
  - **Wrong:** reject it, and give the reason in your report.
  - **Partly right:** fix the part that's right.
- **Fix every severity.** P3 items are usually one-line fixes, so do them too.
- **Uncertain items** are things only a real run can settle. Don't guess an answer and present it as fact. Make the lesson robust instead: add a short note like "If you see X instead, that's because Y", or change the step so it works either way (e.g. an explicit `kill -INT`, or an explicit config that enables the feature).
- **Graded Java labs** (see `scripts/validate_labs.py` for how starter, solution and tests are stored):
  - Where a reviewer showed that a wrong solution passes, or a case goes untested, add tests that catch it.
  - Mutation-check each lab you touch: write one or two plausible wrong solutions in a scratch copy and confirm they fail. Then confirm the real solution passes and the starter fails.
  - Keep the `SUMMARY:x/y` harness output.
- **Keep the style.**
  - Lab sections keep their "Verified against docs; not yet run on your Mac" note.
  - Quiz rules: 4 options of similar length; the correct one is never the longest; a `data-why` on every option; `data-answer` is 0-based. Don't create 3 identical answer positions in a row within a quiz.
  - Cisco IOS equivalents stay where they are.
- **Scope.**
  - Edit only the lessons and `labs/` files in your range.
  - If a finding needs a change in another lesson, or in `reference/glossary.html`, `reference/*.html`, `CURRICULUM.md` or `index.html`, don't edit it. List it under "Shared changes needed".
  - Never touch `<nav class="lesson-nav">` blocks, `scripts/` or git, and install nothing.

## Verify before reporting
- `python3 scripts/validate_labs.py | tail -1`: all pass.
- `python3 scripts/check_starters.py | grep -v '^ok'`: empty.
- `python3 scripts/audit_course.py`: none of your lessons listed.
- `bash -n` on any `.sh` you change.
- Re-run any Java code example whose code or printed output you changed.

## Report (your final message)
- A table: `Finding ID | Outcome (fixed / partly fixed / rejected / mitigated) | What changed, or why rejected`.
- Mutation checks you ran.
- Shared changes needed.
- Anything still uncertain.
