# Teaching notes

## The learner
- Junior Android developer. Asked for this course on 2026-12-24. The folder was empty before that, so there was nothing to audit.
- Chose: AppSec + mobile as the goal, cloud security optional. Master plan first, then Lesson 1 as the benchmark.
- **State on 2026-12-24:** Lessons 1 to 14 and 16 to 42 are done, with cards, cheat sheets and exercises (page checks pass, starters fail, solutions pass). Projects: `splitsafe-android` (Lesson 23), `splitsafe-pipeline` (32), `splitsafe-capstone` (36), `splitsafe-cloud` (42, optional).
- **Project 1 (Lesson 15) is code only, on purpose.** `projects/splitsafe-api`: `./gradlew :starter:test` fails 14 checks, `:solution:test` passes. It has no guide, report template or lesson page. The curriculum entry says "code only", and the Next button skips it.
- `judge/`, `judge_world/` and `solution/` contain spoilers.
- **Never tested:** a real phone (only an emulator with API 34), the GitHub Actions workflow on GitHub, ZAP, nmap (ex03), Docker and kind (ex28, ex39), a real cloud account, real Terraform.
- The learner's usual next step is an audit ("is anything missing, any bugs, up to date for 2027?").

## How lessons are made
`tools/AUTHORING.md` holds the template and all rules. `node tools/check.mjs --links` tests every page in Chrome: starter code fails, final answers pass, quiz options are fair, links work, pages fit a phone.

## Facts to check again
- OWASP API Top 10: is there an edition after 2023?
- Google Play's target API rule for 2027 (Android 17, API 37) was not on the official page in December 2026.
- Pin GitHub Actions by commit SHA in Lessons 26 and 27. Trivy's action tags were hijacked in March 2026 (GHSA-69fq-xp46-6x23).
- Frida 17 no longer bundles the Java bridge, so older scripts need changes (Lesson 21).
- Practice ports: this course uses 8099, 8181 (Project 1) and 8282 (capstone). Testing uses 8080, 8090, 56418 and 56419.
