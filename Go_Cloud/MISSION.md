# Mission: Junior Android &rarr; Mid-Level Go Cloud Engineer (2027) &rarr; Senior

## Why
Move from a junior Android role to a **mid-level Go cloud engineer job in 2027**, and to senior after that. The course teaches the knowledge and gives practice on a real service. Senior also needs time running production systems, which only a job can give.

## Success looks like
**Stage 1, mid-level (2027)**
- Write idiomatic, tested, race-free Go services with `net/http`, PostgreSQL (`pgx` + `sqlc`), `context` and structured logs, without looking up the basics.
- Ship the CloudScale Ledger through Milestone 5: real database and outbox, integration tests, login, CI, Kubernetes, tracing and an AWS deployment made with Terraform.
- Explain every design choice in that project, with numbers measured by the learner, and pass mid-level interviews.

**Stage 2, toward senior (alongside a job)**
- Diagnose production problems with profiles and traces, and explain how the Go runtime behaves under load.
- Build event-driven systems that stay correct when processes and networks fail.
- Extend the platform (controllers, supply chain, progressive delivery) and lead through design documents and incident reviews.

## Constraints
- **Starting point**: junior Android developer. Knows Kotlin or Java basics, Retrofit, some Room and coroutines. New to Go, servers, Linux containers, SQL at depth and cloud.
- **Order**: what the daily job needs comes first. Runtime internals wait until there is a real service to profile.
- **Real verification**: each lesson has a browser pre-check (text scan only), quizzes, and a real Go lab with tests in `labs/`.
- **All 41 lessons are written** (since 2026-12-24, at the learner's request). Adapt them, and add practice, based on `learning-records/`.
- **Current Go**: calibrated to Go 1.27. Go releases every February and August, so recheck when a module is written.

## Out of scope
- Web framework tours (Gin, Echo, Fiber), heavy ORMs, `plugin`, CGO, HTML templates and GUI toolkits.
- Topics the sibling courses teach in depth: SQL theory, networking, Linux administration, algorithms, behavioral interviews.
