# Systems & Embedded + On-Device AI (Path B + Path C, 2027 Edition)

A self-paced, **simulation-first**, zero-hardware-required learning workspace taking you from Kotlin/Android beginner baseline → **Mid-Level → Senior Embedded Systems & On-Device AI Engineer**.

## Quick Start
1. Open **`index.html`** in your browser to browse all **30 interactive lessons**, **8 printable reference sheets** (including the Master Roadmap and Mac Setup Guide), **automatic spaced-repetition review tracking**, and the **30-Lesson Mixed Review Lab** (`review.html`).
2. Run hands-on C17 & C++20 coding labs natively on your Mac (`clang` + AddressSanitizer/UBSan):
   ```bash
   cd labs
   make lab01             # Build & test Lab 01 as you study Lesson 0001
   make verify-solutions  # Run built-in reference solutions across all 6 labs
   ```

## Workspace Layout
- `index.html` — Course Hub with search, tag filters (`Core`, `2027`, `Optional`, `Path C`, `Due for Review`, `Remaining`), quiz mastery badges, smart Core-first Resume button, and JSON backup export/import.
- `review.html` — Randomized, interleaved 30-lesson mixed retrieval exam (updates spaced review intervals automatically).
- `lessons/0001–0030-*.html` — Self-contained interactive lessons featuring domain simulators, active-recall Spot-the-Bug drills, worked code/diagrams, and retrieval quizzes (Path B: `0001–0024`, Path C: `0025–0030`).
- `labs/` — 6 progressive, self-checking Mac C17 / C++20 coding labs (`Makefile` + ASan/UBSan).
- `reference/*.html` — Print-friendly cheat sheets (`Cmd+P`), Master Roadmap, Mac/Docker Setup Guide, and living Glossary.
- `assets/` — Shared Tufte stylesheet + reusable JS components (memory stepper, bit/MMIO lab, CRC-8/COBS packet lab, D-cache/DMA & RTOS & OTA & NPU/router simulators, active-recall bug-triage widget, KV-cache calculator, quiz engine, spaced-repetition progress tracker).
- `CURRICULUM.md`, `MISSION.md`, `RESOURCES.md`, `NOTES.md` & `learning-records/` — Master syllabus, goal compass, verified primary docs, study preferences, and mastery log.
