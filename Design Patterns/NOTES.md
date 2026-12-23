# Teaching Notes & Learner Preferences

- **Baseline:** Junior Android developer targeting Senior Android Engineer level by 2027; currently knows zero design patterns.
- **Format:**
  - `master-plan.html` acts as the comprehensive Master Plan & Legend + live progress dashboard.
  - `./lessons/0001-<slug>.html` follows the benchmark format: Mental Shift -> Deep Dive -> JS Labs (the Kotlin/Java tab is the answer, opened after passing) -> Balanced Code Quizzes (with why-right AND why-wrong explanations) -> 2027 Interview Corner -> Capstone Tie-In.
  - `./reference/*.html` holds printable compressed cheat sheets for quick review.
- **Practice project:** `practice/` has starter and solution modules that share their tests. When an exercise changes, run the tests of both: the solution must pass and the starter must fail.
- **Quiz Design Rule (from `/teach` skill):** Keep all 4 MCQ options matched in word count/length and formatting so option length never leaks the answer. `app.js` mixes the display order, so authors may list the correct option first. Wrong options must be plausible misconceptions, never jokes.
- **Capstone Domain:** **PayVault** — Offline-First Fintech Wallet & Payment Engine (Auth, Ledger, Sync, Retry, Modular SDK).
