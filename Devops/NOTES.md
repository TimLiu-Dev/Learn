# Teaching & Workspace Notes

## User Preferences
- **Curriculum Structure**: Three-tier roadmap in `index.html` (acting as the Master Plan & Legend):
  - **Tier 1 (App DevOps)**: Lessons 0001–0010 + Capstone Project 1 (0011).
  - **Tier 2 (Mid-Level DevOps & SRE)**: Lessons 0012–0020, 0026 (Python SDKs), 0027 (Packer/Ansible), 0028 (Stateful Ops/k6/Chaos) + Capstone Project 2A (0024).
  - **Tier 3 (Senior DevOps, DevSecOps & Platform Engineering)**: Lessons 0021–0023, 0030 (AI-assisted operations) + Capstone Project 2B (0025) + Local Cluster Lab Companion & Senior System Design Prep (0029).
- **Lesson Benchmark Standard** (established in `lessons/0001-linux-permissions-processes-shell.html`):
  - Consistent numbering matching file prefix (`Lesson 0001`..`Lesson 0030`).
  - Runnable code examples directly in the HTML.
  - Editable code practice labs that run in-browser, run automated checks (stripping comments before regex checks where needed so starter TODOs cannot false-pass), provide progressive hints, and reveal an annotated final answer.
  - Multiple-choice code quizzes with balanced option lengths/formatting (no length clues) and explanations for **why the correct choice is right AND why every wrong choice is wrong**.
  - Consistent footer navigation (`Prev`, `Master Plan Legend`, `Cheat Sheet`, `Next`) and topic-matched reference sheets.
- **Target Outcome**: Junior Android Developer (2026) → mid-level DevOps job (2027) → senior after production experience, with comprehensive, resume-ready end-to-end projects and real terminal cluster practice.
- **Study order**: 0001–0011, 0012–0020, 0026–0028, 0024, 0021–0023, 0030, 0025, 0029. File numbers are not the order.
- **Beyond the lessons**: capstone terminal guides (`projects/*-runbook.html`) use the starter repo `projects/orders-platform`; `reference/review.html` is the spaced review (cards in `assets/review-cards.js`: add two when a lesson is added); `reference/career-plan.html` covers job timing.
