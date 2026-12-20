# Learning Notes & Conventions

## Learner preferences (confirmed 2026-12-19)
- **Pace:** ~3–5 hours per week. Lessons honestly state 60–90 min (Part 1) or 90–180 min (Part 2), not "~25 min".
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
- **Part 2 labs:** OrbStack runs an arm64 Linux VM. Containerlab, `ip netns` and `nft` run inside it; FRR uses the `frr` kind.
- **No `kotlinc` installed.** Kotlin snippets are not compile-verified; Java snippets are.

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
6. **Learners see "Step N"** (learner order, `audit/lesson-order.md`). Filenames keep their 00NN numbers so links and localStorage keys stay stable. Cross-references use `Step N (Title)`.
7. **Verification before shipping a lesson change:**
   - `python3 scripts/validate_labs.py` (solutions pass)
   - `python3 scripts/check_starters.py | grep -v '^ok'` (starters fail; empty output = good)
   - `python3 scripts/audit_course.py` (links, hints JSON, quiz integrity)

## Course version history
- **v1–v2:** 72-session syllabus, 7 reference sheets, Java lab validation.
- **v3 (2026-11-15):** 89 sessions in two parts, benchmarked against roadmap.sh.
- **v4 (2026-12-19, in progress):** full audit (`audit/`) and overhaul.
  - Runner fixed and secured.
  - Hints JSON fixed in 14 lessons.
  - Quiz verdicts de-duplicated.
  - Lesson-by-lesson correctness and 2027 currency.
  - Containerlab labs throughout Part 2; capstones rebuilt; new sessions.
  - Mission restated with milestones.
