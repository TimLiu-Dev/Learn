# Plan upgraded: Stage 3 (JVM/Spring Boot & Full-Stack) + 2027 gaps

On 2026-12-27 the learner shared a full-stack "Path A" tech stack and noted they are already studying Spring Boot alongside their Kotlin Android background.

**Evidence:** The learner's own message (2026-12-27). No lesson has been completed yet.

**Changes made:**
- **Kept Stages 1 and 2 as the FDE core** (Python, PostgreSQL, integrations, applied AI, evals, security, customers). Added the missing backend and production fundamentals directly where they belong: `0045` (Postgres transactions, isolation, deadlocks, pooling, zero-downtime migrations), `0046` (Redis caching and SQS/Kafka queues), `0047` (SOC 2/GDPR questionnaires and ROI/TCO modeling), and `0048` (production profiling, `pg_stat_statements`, and blameless postmortems).
- **Upgraded existing lessons** with late-2026/2027 updates: `mypy`/`pyright` static typing (`0040`), CORS/rate limiting/API-key rotation (`0011`), Kubernetes HPA and Gateway API noting `ingress-nginx` EOL in March 2026 (`0012`, `0028`), non-API data pipelines (`0001`), LangGraph 1.2 vs Pydantic AI comparison (`0018`), `llama.cpp` + open-weight benchmark pointer (`0030`), and CLI-vs-MCP guidance (`0032`).
- **Added Stage 3 (`0049`–`0053`)** for Java 25 & Kotlin 2.5.0, Spring Boot 4.1 & Spring Security (noting Spring Boot 3.5 OSS EOL in June 2026), Spring Data JPA/Flyway/Testcontainers/JUnit 6, Spring AI 2.0.2 & MCP Java SDK 2.0.x hybrid gateway, and Next.js + both Path A capstones.
- **Clarification:** Stages 1 and 2 are the Python + Postgres + Applied AI track (not "the JavaScript route"). Stage 3 supports the learner's current Spring Boot study, but does not replace Stage 1's Python, data, AI, and customer lessons.
