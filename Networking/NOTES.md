# Learning Notes & Conventions

## Learner preferences (confirmed 2026-12-19)
- **Pace:** ~3–5 hours per week. Lessons honestly state 60–90 min (Part 1) or 90–180 min (Part 2), not "~25 min". A few dense Part 1 steps (30, 32, 35) honestly state ~75–100 min.
- **Wants the course end-to-end correct and current for 2027** before and while learning. Chose the full overhaul (correctness, currency, hands-on labs, new sessions).
- **Code examples must be real, runnable Java 25 + Kotlin**, never placeholder `println` panels.
- **Progress has to be tracked.** Index checkboxes are stored in the browser; durable progress goes in learning records, written only on evidence of learning.

## Environment (macOS Apple Silicon)
- **Java:** OpenJDK 25 at `/opt/homebrew/opt/openjdk@25/bin`. Note: the default `java` on PATH may be a newer JDK.
- **Lab runner:** `./scripts/runner.sh start`, or `./scripts/open-lesson.sh N`, which also starts it.
  - It recompiles itself when `LabRunner.java` changes.
  - It accepts only the local `file://` pages, using a per-start token written to `assets/runner-token.js` (gitignored).
  - After restarting the runner, reload any open lesson.
- **Stock macOS tools fall short in places.**
  - `/usr/bin/openssl` is LibreSSL and `/usr/bin/curl` lacks HTTP/3 and a usable SSLKEYLOGFILE.
  - Lessons use Homebrew `openssl@3`/`openssl@4` and `$(brew --prefix)/opt/curl/bin/curl` (keg-only).
  - Other commands:
    - `nc -G` (not `-w`) bounds connect time.
    - `ping -z` sets TOS.
    - `airport` is gone; use `wdutil`.
    - There is no `telnet`.
- **Part 2 labs:** OrbStack Ubuntu machine `clab` created in Step 42; Docker + Containerlab installed inside it in Step 43. Shared topologies live in `labs/` (see `labs/README.md`; `labs/preflight.sh` checks kernel features). FRR uses the `frr` kind.
- **No `kotlinc`, by learner choice (2026-12-21).** Kotlin snippets stay simple and are not compile-verified; Java snippets are.

## Teaching conventions
1. **Why before how.** Every concept opens with the operational failure that forced it into existence.
2. **Layer terminology:**
   - Application: message / request
   - Transport: TCP *segment* / UDP *datagram*
   - Network: IP *packet*
   - Link: Ethernet *frame*
3. **Colour-coded layers** (`assets/course.css`): `l5`/`app`, `l4`/`transport`, `l3`/`network`, `l2`/`link`, `l1`.
4. **No raw math or markdown in HTML.** No `$...$` and no backticks in prose or `data-why`; use `<code>`, `<sup>` and Unicode. Write dollar prices as plain `$`, never `\$`.
5. **Quiz integrity** (`assets/quiz.js`):
   - `data-answer` is a 0-based index.
   - Each `data-why` explains *its own* option. The widget adds the verdict prefix, so authored "Correct!"/"Incorrect:" lead-ins are stripped.
   - Options have similar length and never refer to positions. Answer positions are kept balanced across the course.
6. **Learners see "Step N"** (learner order: `scripts/lesson-order.txt` is the source of truth; `audit/lesson-order.md` is the readable table; `open-lesson.sh N` opens Step N). Filenames keep their 00NN numbers so links and localStorage keys stay stable. Cross-references use `Step N (Title)`.
7. **Warm-up vs Spaced review.**
   - The **Warm-up** (top of the lesson) recalls 1–2 ideas from the last few steps that today builds on.
   - The **Spaced review** (near the end, between `<!-- spaced-review:start/end -->`) asks one question each from Steps N−6, N−15 and N−35, using the `.recall` widget with a "From Step N" link.
   - Review sessions (Steps 3, 12, 20, 35, 69, 85) and Step 94 have none.
   - The HTML is the source of truth: edit items in place. If you change a fact in Step N, `grep -l 'href="00NN-' lessons/*.html` finds the boxes that quote it.
8. **Verification before shipping a lesson change:**
   - `python3 scripts/validate_labs.py` (solutions pass)
   - `python3 scripts/check_starters.py | grep -v '^ok'` (starters fail; empty output = good)
   - `python3 scripts/audit_course.py` (links, hints JSON, quiz integrity)

## Course version history
- **v1–v2:** 72-session syllabus, 7 reference sheets, Java lab validation.
- **v3 (2026-11-15):** 89 sessions in two parts, benchmarked against roadmap.sh.
- **v4 (2026-12-19 → 2026-12-21):** full audit (`audit/`) and overhaul; status in `audit/SUMMARY.md`.
  - Runner fixed and secured.
  - Hints JSON fixed in 14 lessons.
  - Quiz verdicts de-duplicated.
  - Lesson-by-lesson correctness and 2027 currency.
  - Containerlab labs throughout Part 2; capstones rebuilt; new sessions.
  - Result: 94 steps. New sessions: Steps 55 (MPLS L3VPN/VRF), 62 (AI fabrics), 64 (observability), 68 (network design) and 82 (Gateway API + NetworkPolicy).
  - Containerlab topologies are in `labs/`. They are verified against docs only and will first run when the learner sets up OrbStack at Step 42; record any differences as learner feedback.
  - Glossary has 432+ terms. `CURRICULUM.md` is the 94-step map.
  - After changing order or titles, run `scripts/build_nav.py` and `scripts/sync_index.py`.
  - Checks: `scripts/audit_course.py`, `scripts/validate_labs.py`, `scripts/check_starters.py`.
  - Mission restated with milestones.
- **v4.1 (2026-12-22):**
  - Independent second review of Part 2, with fixes (`audit/review2-*`).
  - Spaced review added to 82 lessons (212 questions; each key point checked against a verbatim quote from its source step).
  - Independent second review of Part 1 (`audit/review3-*`).
