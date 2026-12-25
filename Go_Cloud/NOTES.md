# Learner Preferences & Workspace Notes

## Learner Profile & Objectives
- **Current Baseline**: Junior Android Developer (familiar with Kotlin/Java, basic OOP, Gradle, Retrofit/JSON clients, Room/SQLite, basic coroutines; new to Go, server-side Linux/cgroups, SQL pooling/migrations, and Kubernetes).
- **Target Role**: mid-level Go cloud engineer in 2027, then senior after production experience. Never present finishing the course as reaching senior.
- **Status**: as of 2026-12-24 no lesson has been started.
- **Roadmap Calibration (`https://roadmap.sh/golang`)**:
  - **Added**: Module 00 bridge, including syntax, interfaces and goroutines/channels; authentication, integration tests, CI, Terraform/AWS and controllers in later modules.
  - **Removed / Trimmed**: Overlapping web framework churn (`Beego`/`Buffalo`/`Fiber`/`Echo`), heavy ORMs (`GORM`/`Ent`), deep CLI/TUI frameworks (`Bubble Tea`/`Lip Gloss`), `plugin`, `encoding/xml`, SSR `html/template`, deep `CGO`.
- **Verification Preference**:
  - Browser lessons provide interactive code editors with honest **static semantic pre-checks** (never faking `go test` output) plus balanced A/B/C/D quizzes with all-options rationales.
  - Every live lesson is backed by real runnable `.go` + `_test.go` packages in `./labs/` verified with real `go test -v -race -bench=. -benchmem` on macOS.
- **Rollout**:
  - All 41 lessons are live: Module 00 (`0000-0`..`0000-8`), 01 (`0001`..`0005`), 02 (`0006`..`0010`), 03 (`0011`..`0015`, then `0015-1`), 04 (`0016`..`0020`), 05 (`0021`..`0025`), 06 (`0026`..`0031`).
  - Labs use only the standard library, so they run offline in seconds. Real tools (PostgreSQL, Docker, Kubernetes, AWS) are used in the "Now Do It for Real" step of each lesson, which builds the capstone.
  - Lab folders follow the module number: lesson `0016` uses `labs/m04_01_memory_layout`.

## Architectural Conventions for Lessons & Assets
- Reusable components live strictly in `./assets/` (`style.css`, `lesson-engine.js`).
- Light and Dark themes must both remain high-contrast across editors, terminals, and callouts.
- Quizzes strictly distribute correct keys across A/B/C/D, include `.quiz-option-key` badges, balance option lengths, and provide itemized rationales for every option.
- `GLOSSARY.md` is built incrementally—only add terms once the learner demonstrates mastery of them (per `GLOSSARY-FORMAT.md`).
- Master plan & syllabus live in `index.html`; progress tracker tracks only actual lessons (never non-lesson pages like `capstone` or `ref-01`).
- A lesson is complete only when both quizzes and the learner's "I ran this command and every test passed" box are done. The browser pre-check is a hint and does not count. Reviews fall due after 3, 10 and 30 days (1 day after a missed quiz). Only first quiz answers count as recall. Logic lives in `assets/lesson-engine.js`.
- Labs are committed **unsolved**, so `go test ./...` in `labs/` is expected to fail. Every reference solution shown in a lesson must pass its lab, with and without `-race`.
- When changing a lesson: recheck versions against the source, compile the snippets, and keep the solution passing its lab.
- Library versions used when the samples were compiled (2026-12-24): Go 1.27, pgx 5.13, go-redis 9.24, franz-go 1.22, controller-runtime 0.25, MCP Go SDK 1.9, OpenTelemetry 1.48, Terraform 1.17 with AWS provider 6, AWS SDK for Go v2 (config 1.34, s3 1.119, sqs 1.55), golangci-lint 2.16. Recheck before relying on them.
- Login for the capstone: `capstone/dev/realm.json` (users ann/bob, audience `ledger-api`). The issuer is `http://keycloak:8180/realms/ledger` everywhere, which needs the `/etc/hosts` line from Lesson 0010.
- Never tested on this Mac (no Docker, kubectl or AWS account in use): image builds, Compose start, kind, Redpanda, Argo, a real AWS deployment. Lesson `0015-1` was run against local S3 and SQS servers, not against AWS. If a step fails there, suspect the lesson first and correct it.
