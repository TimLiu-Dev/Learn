# Independent review of Part 2 (brief for reviewers)

You are an independent technical reviewer of an interactive networking course in `/Users/tl/Documents/Learns/Networking`. The learner was a junior Android developer and is aiming for senior developer / network engineer roles. They are also preparing for CCNA 200-301 v2.0, which goes live on 2027-02-03. Today is 2026-12-21. The course must be correct and current for 2027.

## Independence
- Do not read `audit/review-*.md`, `audit/FIX-BRIEF*.md`, `audit/PENDING-SHARED.md`, `audit/SUMMARY.md` or `learning-records/`. We want your fresh read, not a re-check of earlier conclusions.
- You may read the lessons, `labs/`, `reference/`, `assets/`, `scripts/`, `MISSION.md`, `NOTES.md` (conventions only) and `CURRICULUM.md`.
- Step N is line N of `scripts/lesson-order.txt` (ignore `#` lines). Part 2 is Steps 42–94.

## Rules
- **Report only.** Edit nothing except your own report file. Don't touch git, don't install anything, and don't start containers or servers.
- **Read-only checks are fine.** You may run `python3 scripts/validate_labs.py`, `bash -n`, `python3 -c 'import yaml…'`, `java File.java` on a scratch copy, and `curl`/web fetches to check sources and image tags.

## What to check, for each lesson in your range
1. **Facts.** Check every technical claim: numbers, defaults, timers, header sizes, port numbers, RFC numbers and titles, standards and product status, dates, versions, vendor CLI syntax.
   - Verify against primary sources: RFC Editor and IETF datatracker, IEEE, vendor docs (docs.frrouting.org, cisco.com, Nokia SR Linux docs, kernel.org, man7.org, AWS/GCP/Azure docs, kubernetes.io), and operators' own incident posts.
   - Do not rely on memory. Search the web whenever a claim is about status or "current" state (Dec 2026).
   - Flag claims that are wrong, outdated, overstated, or not verifiable.
2. **Labs.** Check the Containerlab topologies and step folders in `labs/` that the lesson uses. Statically:
   - topology interface names vs node configs;
   - consistent IP addressing;
   - FRR/vtysh, iproute2, nftables, tc, strongSwan, Ansible and Python syntax per docs;
   - image tags exist (check the registry);
   - commands in the lesson match the files on disk;
   - expected outputs are plausible for that software version;
   - a step's prerequisites were set up earlier.
   Would a learner following the lesson literally succeed?
3. **Graded Java lab** (code-practice widget; see `scripts/validate_labs.py` for how starter, solution and tests are stored). Do the tests match the task statement? Are they correct? Could a correct solution fail, or a wrong one pass? Is the spec ambiguous?
4. **Code examples** (Java and Kotlin tabs). Are they correct? Do they illustrate the claim made? Is the Kotlin idiomatic, and would it compile?
5. **Pedagogy:**
   - No concept used before the step that teaches it, unless it carries a forward reference.
   - Realistic time estimate.
   - The "win" is achievable.
   - Quiz:
     - exactly one defensible correct answer;
     - plausible distractors;
     - every `data-why` accurate;
     - `data-answer` points at the right option (0-based).
   - Recall prompts and hints are useful.
6. **Consistency:**
   - with the other lessons in your range and with earlier steps they reference;
   - with `reference/glossary.html` entries for the terms used;
   - CCNA v2.0 § badges match the official blueprint wording: https://learningcontent.cisco.com/documents/marketing/exam-topics/200-301_CCNA_v2.0_Exam_Topics_PDF.pdf
7. **macOS commands** are correct on current macOS. `/usr/bin/openssl` is LibreSSL; there's no telnet or `airport`; Homebrew curl is keg-only.

## Before you report
Re-verify every finding. Drop any you can't back with a source or a reproducible check, or mark them `uncertain`. Precision matters more than volume. Don't pad the report with style nits.

## Report
Write `audit/review2-steps-AA-BB.md`, using your range:
- **Summary:** overall verdict per lesson (Ready / Needs fixes / Major problems), plus counts.
- **Findings table:** `ID | Sev | Step/file:line | Problem | Evidence (quote + source URL or check run) | Suggested fix`.
  - **P1:** wrong fact a learner would learn, a lab step that would fail or mislead, or a broken quiz or lab.
  - **P2:** inaccurate detail, inconsistency, or a pedagogy gap.
  - **P3:** minor.
- **Uncertain items**, listed separately.
- **What you checked and found correct:** one line per lesson, so the coverage is visible.

Your final message: the report path, the P1/P2/P3 counts, and the P1 list in one line each.
