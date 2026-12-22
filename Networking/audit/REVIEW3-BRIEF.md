# Independent review of Part 1 (brief for reviewers)

You are an independent technical reviewer of an interactive networking course in `/Users/tl/Documents/Learns/Networking`. Today is 2026-12-22. The course must be correct and current for 2027.

**The learner:**
- a junior Android developer (Java/Kotlin) aiming for senior developer roles, then network engineer;
- also preparing for CCNA 200-301 v2.0, which goes live on 2027-02-03;
- works on a Mac (Apple Silicon, current macOS) and is about to start Step 1.

## Independence
- Read nothing in `audit/` except this brief, and don't read `learning-records/`. We want your fresh read, not a re-check of earlier conclusions.
- You may read the lessons, `reference/`, `assets/`, `scripts/`, `MISSION.md`, `NOTES.md` (conventions and environment only) and `CURRICULUM.md`.
- Step N is line N of `scripts/lesson-order.txt` (ignore `#` lines). Part 1 is Steps 1–41.

## Rules
- **Report only.** Edit nothing except your own report file. Don't touch git, don't install anything, and don't use `sudo`.
- **Allowed checks:**
  - `python3 scripts/validate_labs.py`, `python3 scripts/check_starters.py`, `python3 scripts/audit_course.py`;
  - `java File.java` on a scratch copy (JDK 25: `/opt/homebrew/opt/openjdk@25/bin/java`);
  - web fetches to check sources;
  - read-only macOS commands that a lesson tells the learner to run (`ipconfig getifaddr en0`, `dig`, `curl -sI`, `netstat -rn`, `route -n get default`, …), to confirm syntax and output shape.
  - Don't run anything that changes network settings, and don't paste the machine's real public IP or MAC into your report.
- `kotlinc` is not installed, by the learner's choice. Review Kotlin by careful reading.

## What to check, for each lesson in your range
1. **Facts.** Check every technical claim: numbers, defaults, timers, header sizes, port numbers, RFC numbers and titles, standards and product status, dates, versions, OS behaviour (macOS, Linux, Android), and Java/Kotlin API behaviour.
   - Verify against primary sources: RFC Editor and IETF datatracker, IEEE, man pages, Apple and Android developer docs, docs.oracle.com / openjdk.org (JDK 25), kotlinlang.org, OkHttp/Ktor docs, vendor docs, and operators' own incident posts.
   - Do not rely on memory. Search the web whenever a claim is about status or "current" state (Dec 2026).
   - Flag claims that are wrong, outdated, overstated or not verifiable.
2. **Hands-on steps on macOS.** Would a learner following the lesson literally succeed on current macOS?
   - Check flags and command syntax.
   - Check that expected outputs are plausible.
   - Watch for macOS gotchas:
     - `/usr/bin/openssl` is LibreSSL;
     - there's no `telnet` or `airport`;
     - Homebrew curl is keg-only;
     - `nc -G` bounds the connect time;
     - BSD vs GNU tool differences.
   - Check that the Homebrew packages a step needs are named.
3. **Graded Java lab** (code-practice widget; see `scripts/validate_labs.py` for how starter, solution and tests are stored).
   - Do the tests match the task statement, and are they correct?
   - Could a correct solution fail, or a wrong one pass? Try one or two plausible wrong solutions in a scratch copy.
   - Is the spec ambiguous?
4. **Code examples** (Java and Kotlin tabs).
   - Are they correct, and do they illustrate the claim made?
   - Run the Java on JDK 25 where practical, and compare its output with any output shown.
   - Is the Kotlin idiomatic, and would it compile? Check imports, nullability and coroutine usage.
5. **Pedagogy:**
   - No concept is used before the step that teaches it, unless it carries a forward reference.
   - The time estimate (60–90 min) is realistic.
   - The "win" is achievable.
   - Quiz:
     - exactly one defensible correct answer;
     - plausible distractors;
     - every `data-why` accurate;
     - `data-answer` points at the right option (0-based).
   - Warm-up, recall prompts and hints are useful.
6. **Spaced review box** (`<!-- spaced-review:start -->`, near the end of each lesson). Its questions come from *earlier* steps, named in each "From Step N" line. For each question, check:
   - it is answerable from that earlier step;
   - the key points are correct and complete enough;
   - the link goes to the right step;
   - it isn't a near-duplicate of that lesson's own warm-up.
7. **Consistency:**
   - with the other lessons in your range and with the earlier steps they reference;
   - with `reference/glossary.html` and the reference sheets for the terms used;
   - CCNA v2.0 § badges match the official blueprint wording: https://learningcontent.cisco.com/documents/marketing/exam-topics/200-301_CCNA_v2.0_Exam_Topics_PDF.pdf

## Before you report
Re-verify every finding. Drop any you can't back with a source or a reproducible check, or mark them `uncertain`. Precision matters more than volume. Don't pad the report with style nits.

## Report
Write `audit/review3-steps-AA-BB.md`, using your range:
- **Summary:** overall verdict per lesson (Ready / Needs fixes / Major problems), plus counts.
- **Findings table:** `ID | Sev | Step/file:line | Problem | Evidence (quote + source URL or check run) | Suggested fix`.
  - **P1:** a wrong fact a learner would learn, a hands-on step that would fail or mislead, or a broken quiz or lab.
  - **P2:** an inaccurate detail, an inconsistency or a pedagogy gap.
  - **P3:** minor.
- **Uncertain items**, listed separately.
- **What you checked and found correct:** one line per lesson, so the coverage is visible.

Your final message: the report path, the P1/P2/P3 counts, and the P1 list in one line each.
