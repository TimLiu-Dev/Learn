# User Learning Preferences & Workspace Notes

- **Learner Profile**: Junior Android developer starting backend system design from scratch, targeting **Part 1: L3/L4 (Junior → Mid)** first and **Part 2: L5+ (Senior)** second in 2027 (`MISSION.md` is canonical).
- **Primary Stack (2027 Baseline)**:
  - **Kotlin 2.2+ & Spring Boot (3.4+ / 4.x)** primary, running on **Java 21 / 25 LTS** with **Virtual Threads** (`spring.threads.virtual.enabled=true`).
  - **Java + Spring Boot on the side** in collapsible `<details class="java-side">` blocks so Java-heavy docs and interviews feel natural.
  - **PostgreSQL 17/18** (with Flyway, `uuidv7()`, GIN FTS), **Valkey / Redis** (cache, Lua rate limits, Pub/Sub), **Apache Kafka 4.0+ (KRaft, no ZooKeeper)**, **OpenTelemetry + Micrometer/Prometheus**.
- **Leverage Android Strengths**:
  - Bridge backend concepts from client-side mental models the learner already owns: Retrofit/OkHttp ↔ `@RestController`, Room ↔ Postgres + Flyway, Paging 3 ↔ Keyset/Cursor pagination, Doze + FCM ↔ SSE/WebSockets + push fan-out, `CredentialManager` ↔ OAuth 2.1 + Passkeys + JWT refresh rotation.
- **Pedagogy & Format Requirements (`/teach`)**:
  - 100% offline, zero-external-dependency HTML lessons (`./lessons/*.html`) with Tufte-inspired typography (`assets/style.css`) and clean HTML math (`.formula-box`, `<sub>`, `<sup>` — never raw `$...$` LaTeX).
  - In-browser `CodeRunner` sandboxes (`assets/code-runner.js`) with async-capable test suites, progressive hints, benchmark solutions, and `localStorage` mastery persistence.
  - Active recall `QuizEngine` checks (`assets/quiz.js`) with **strictly equal word counts** per option, **varied `correctIndex` positions** across A/B/C/D, and plausible engineering distractors (storage strength over fluency strength).
  - Real-world "Do it on your machine" curl/Docker/Spring steps + explicit milestone links to **PulseOrder** (Part 1, M1–M8) and **NexusPulse** (Part 2, S1–S5).
  - `GLOSSARY.md` starts clean and only records compressed terms *after* the learner demonstrates mastery in sessions.
