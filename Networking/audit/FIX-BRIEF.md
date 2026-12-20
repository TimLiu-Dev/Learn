# Fix brief (shared by every lesson fixer)

You are fixing lessons of an interactive HTML networking course in `/Users/tl/Documents/Learns/Networking`. The learner starts it right after your fixes, so correctness matters more than speed.

## Read first
- `MISSION.md` and `NOTES.md` (course style rules: layer terminology segment/datagram/packet/frame; no raw `$…$` math or markdown backticks in HTML; quiz integrity).
- `audit/SUMMARY.md` (overall audit) and **your group's** `audit/review-*.md` (your spec: per-lesson findings with sources).
- `audit/lesson-order.md`: learner order. Learners see **Step N**; filenames keep their 00NN numbers.
- `assets/` widgets you edit markup for: `quiz.js` (`data-answer` = 0-based index; `data-why` per option), `fill-in.js` (check how alternatives are encoded), `recall.js`, `steps.js`, `code-practice.js`, `code-tabs.js`. Copy markup patterns from existing lessons.

## Learner
Junior Android/JVM developer, zero networking background, macOS Apple Silicon (macOS 27), OpenJDK 25 at `/opt/homebrew/opt/openjdk@25/bin`, Homebrew present. About 3–5 hours a week. Goal: senior-level dev and network-engineering knowledge, interview-ready, with Part 1 completed in 2027. Today is 2026-12-19; content must be correct for 2027.

## What to do, per lesson in your group
1. **Apply every finding in your review file — but verify each one first.** Reviewers can be wrong. Check against primary sources (RFCs, official docs) with WebFetch/WebSearch, or run the command on this Mac. If a finding is wrong, skip it and say why in your report.
2. **Quizzes:**
   - Every `data-why` must explain *its own* option.
   - Options must be similar in length (the correct one must not stand out) and must not refer to positions ("both A and B", "all of the above"). Answer positions are shuffled course-wide afterwards.
   - Fix wrong answers.
3. **Replace "Code Example" placeholder panels** (one-line `println`) with a short, real, runnable example matching the panel title:
   - Java 25 tab and Kotlin tab (Kotlin uses top-level `fun main()`).
   - Compile and run the Java with `/opt/homebrew/opt/openjdk@25/bin/java File.java` in the scratchpad. Kotlin can't be compiled here (no kotlinc), so keep it simple and idiomatic.
   - If a panel holds the lab solution (a spoiler), replace it.
4. **Labs** (`starter-code`, `test-harness`, `solution-code` script blocks):
   - Fix labs that contradict the lesson.
   - Harness output must keep a `SUMMARY:passed/total` line.
   - After any lab change, run `python3 scripts/validate_labs.py` (solutions pass) and `python3 scripts/check_starters.py | grep -v '^ok'` (starters must fail; empty output = good).
5. **macOS commands:** correct them; run the safe, quick ones here to confirm. Never use sudo. Don't install anything; where Homebrew tools are needed, say so in the lesson (`brew install curl`, and use `$(brew --prefix)/opt/curl/bin/curl` because Homebrew curl is keg-only).
6. **2027 currency:** apply the review's "outdated" items. Fill gaps called "high" if they fit the lesson's single win. Keep each lesson focused; don't bloat it.
7. **Header and navigation:**
   - Replace the breadcrumb with `Networking · Part 1 — Senior Software Developer · Step N` (or `Part 2 — Senior Network Engineer`).
   - Make the `<title>` and visible lesson number use `Step N`.
   - Set the `~25 minutes` meta to a realistic estimate (Part 1 typically `~60–90 min`; heavy labs more).
   - In `<nav class="lesson-nav">`, change label text to `Step N · Title`, but keep the hrefs.
   - Fix cross-references in prose ("session 34") to `Step N (Title)` using `audit/lesson-order.md`.
8. **Primary source:** each lesson recommends one best high-trust source. Update dated ones (e.g. RFC 9113 over HPBN for HTTP/2) and fix dead links (verify with WebFetch).
9. **HTML hygiene:**
   - Escape `<`/`>` inside `<pre><code>`.
   - Avoid double-escaped entities (`&amp;amp;`).
   - Every `hints-data` block must be valid JSON.

## Don't
- Don't edit shared files: `assets/*`, `index.html`, `reference/*`, `CURRICULUM.md`, `MISSION.md`, `NOTES.md`, `RESOURCES.md`, `scripts/*`. If one needs a change, list it in your report.
- Don't edit lessons outside your group.
- Don't touch git.

## Before you finish
- Run `python3 scripts/audit_course.py`; your lessons should have no issues except "correct option is clearly the longest" lines you deliberately accepted (avoid those).
- Run `python3 scripts/validate_labs.py | tail -1` and `python3 scripts/check_starters.py | grep -v '^ok'`.

## Report (under ~600 words)
- Per lesson: one line of what changed.
- Findings rejected, with reason.
- Requested changes to shared files (exact text where possible).
- Suggested one-line description updates for `CURRICULUM.md` and `index.html` if a lesson's scope changed.
