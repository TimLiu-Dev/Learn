# Learning Notes & Conventions

## Learner preferences (confirmed 2026-12-24)
- **Goal & Cert Path (Option A):** Junior Android Dev → **Mid-Level Network / Cloud Network / NetDevOps Engineer in 2027** → **Senior-Level capability + CCNP Enterprise in 2028**. Skip paid CompTIA Network+ (`N10-009`, use free self-check only) → **CCNA `200-301 v2.0`** (~May 2027) → **CCNP Enterprise** (`350-401 ENCOR v1.2` in Q4 2027 + one concentration: `300-435 ENAUTO`, `300-410 ENARSI`, or `300-440 ENCC` in H1 2028).
- **Pace:** **6–8 hours per week** (upgraded from 3–5 h/wk on 2026-12-24). Lessons honestly state 60–90 min (Part 1) or 90–180 min (Part 2), so all 94 steps finish inside ~26 weeks (Jan–Aug 2027).
- **Study Order:** **NetEng & CCNA Accelerated Path** by default (`Stage 1: Steps 1–24, 30–32, 39` → `Stage 2: Steps 42–69 [CCNA v2.0]` → `Stage 3: Steps 70–94 [Cloud/K8s/NetDevOps & Capstone 2]` → `Stage 4: Steps 25–29, 33–38, 40–41 [App/Mobile Edge & Capstone 1]`). Canonical `Step 1–94` numbers stay fixed so `labs/*/step-NN` and cross-references never churn; `index.html` and `assets/progress.js` guide the accelerated sequence and allow toggling to sequential `1→94`.
- **Code examples must be real, runnable Java 25 + Kotlin**, never placeholder `println` panels and **never spoilers of the graded lab below them**.
- **Progress tracking:** `index.html` checkboxes and the in-lesson **Mark Step N complete** toggle (`assets/progress.js`) share `localStorage["course_progress_v1"]`; `assets/quiz.js` persists quiz scores in `localStorage["quiz_state_v1:*"]` with a reset button for spaced-review retakes; durable mastery goes into `learning-records/` only on demonstrated learner evidence.

## Environment (macOS Apple Silicon)
- **Java:** OpenJDK 25 at `/opt/homebrew/opt/openjdk@25/bin`. Note: the default `java` on PATH may be a newer JDK.
- **Lab runner:** `./scripts/runner.sh start`, or `./scripts/open-lesson.sh N` (also supports `./scripts/open-lesson.sh path`), which auto-starts it.
  - Recompiles automatically when `LabRunner.java` changes.
  - Accepts only local `file://` pages (`Origin: null`) plus a per-start token written to `assets/runner-token.js` (gitignored).
  - After restarting the runner, reload any open lesson.
- **Stock macOS tools fall short in places:**
  - `/usr/bin/openssl` is LibreSSL and `/usr/bin/curl` lacks HTTP/3 and a usable `SSLKEYLOGFILE`.
  - Lessons use Homebrew `openssl@3`/`openssl@4` and `$(brew --prefix)/opt/curl/bin/curl` (keg-only).
  - `nc -G` (not `-w`) bounds connect time; `ping -z` sets TOS; `airport` is gone (use `wdutil` / `system_profiler SPAirPortDataType`); there is no `telnet`.
- **Part 2 labs:** OrbStack Ubuntu machine `clab` created in Step 42; Docker + Containerlab installed inside it in Step 43. Shared topologies live in `labs/` (see `labs/README.md`; `labs/preflight.sh` checks kernel features). FRR uses the `frr` kind.
- **No `kotlinc`, by learner choice.** Kotlin snippets stay simple and idiomatic (top-level `fun main()`); Java snippets are compile-verified on JDK 25.

## Teaching conventions
1. **Why before how.** Every concept opens with the operational failure that forced it into existence.
2. **Layer terminology:** Application *message/request*, TCP *segment* / UDP *datagram*, IP *packet*, Ethernet *frame*.
3. **Colour-coded layers** (`assets/course.css`): `.app`/`.l5`, `.transport`/`.l4`, `.network`/`.l3`, `.link`/`.l2`, `.physical`/`.l1`.
4. **No raw math or markdown in HTML.** No `$...$` and no backticks in prose or `data-why`; use `<code>`, `<sup>` and Unicode. Write dollar prices in HTML as plain `$`, never `\$`.
5. **Quiz integrity** (`assets/quiz.js`):
   - `data-answer` is a 0-based index; each `data-why` explains *its own* option.
   - Options have similar length and never refer to positions; answer positions stay balanced across the course.
6. **Learners see "Step N"** (`scripts/lesson-order.txt` is the source of truth; `audit/lesson-order.md` is the readable table; `open-lesson.sh N` opens Step N). Filenames keep their `00NN` numbers. Cross-references use `Step N (Title)` and every lesson links to at least one `../reference/*.html` sheet.
7. **Warm-up vs Spaced review:**
   - **Warm-up** recalls 1–2 ideas from recent prerequisite steps.
   - **Spaced review** (`<!-- spaced-review:start/end -->`) asks retrieval questions from older steps (`N−6`, `N−15`, `N−35`). On the NetEng-First track, `assets/progress.js` automatically collapses any prompt whose source step is deferred to Stage 4 until that step is marked complete.
8. **Verification before shipping any change:**
   - `python3 scripts/validate_labs.py` (94/94 solutions pass)
   - `python3 scripts/check_starters.py | grep -v '^ok'` (94/94 starters fail; empty = good)
   - `python3 scripts/audit_course.py` (links, hints JSON, quiz integrity)

## Course version history
- **v1–v3 (2026-10 → 2026-11):** 72 → 89 sessions in two parts.
- **v4–v4.1 (2026-12-19 → 2026-12-22):** Full audit and overhaul to 94 steps (added `0090` MPLS L3VPN/VRF, `0091` AI/RoCEv2 fabrics, `0092` Observability, `0093` Network Design, `0094` K8s Gateway API & NetworkPolicy), reusable Containerlab topologies in `labs/`, 212 spaced-review prompts, 459-term glossary, independent Part 1 & Part 2 reviews.
- **v4.2 (2026-12-24):** Final pre-start alignment & UX/reference completion:
  - Restated `MISSION.md` & `CURRICULUM.md` for **6–8 h/week**, **Option A Cert Ladder** (Free Network+ Check → CCNA v2.0 → CCNP ENCOR + Concentration), and the **4-Stage NetEng-Accelerated Study Order**.
  - Added [`reference/switching-and-routing.html`](reference/switching-and-routing.html) and [`reference/cert-roadmap-2027.html`](reference/cert-roadmap-2027.html) (12 reference sheets total), and linked reference sheets in all 94/94 lessons.
  - Replaced lab-spoiler code examples in Steps 1, 2, and 4 with non-spoiler JDK 25-verified programs.
  - Added quiz persistence + reset (`assets/quiz.js`), in-lesson completion + NetEng-path guidance + deferred spaced-review handling (`assets/progress.js`), Tufte `37rem` column & `.layer.l1–l5` CSS fixes (`assets/course.css`), and Stage/Cert tracking on `index.html`.
