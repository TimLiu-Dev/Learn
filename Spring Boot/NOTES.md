# Teaching Notes & User Preferences

## Learner Profile & Target
- **Current Starting Point:** Junior Android Developer (Kotlin), starting from **0 backend experience** (do NOT remove Phase 0 entry-level foundations!).
- **Target Outcome:** **Mid-Level → Senior Spring Boot Backend Engineer (2027 Industry Standard)** with **80/20 production ownership** across telemetry, Linux, networking, cloud, infra, and DevOps (without drifting into dedicated DevOps/networking specialist bloat).
- **Progressive Capstone Preference:** **One unified growing polyglot repository (`nexus-commerce`) across every single section (Phases 0–17 → `v3.0` Resume Capstone, plus optional Phases 18–20 `v4.0`)**, splitting **`core-api` in Java 25 LTS** and **`fulfillment-worker` in Kotlin 2.5** (`reference/nexus-commerce-progressive-plan.html`). Leave creating `nexus-commerce/` on disk to the learner during Phase 0/1 for hands-on muscle memory.
- **Primary Stack Baseline (Dec 2026 / 2027 sync):** **Spring Boot 4.2.1 + Spring Framework 7.1 + Spring Security 7 + Hibernate ORM 7 + JUnit 6 + Jackson 3 (`tools.jackson.databind.json.JsonMapper`) + Java 25 LTS (JEP 491, `ScopedValue`, Generational ZGC `-XX:+UseZGC`, Compact Object Headers, Leyden AOT) + Kotlin 2.5 (Dec 2026; Boot 4.2 `2.2+` baseline; Context Parameters & `kotlin.uuid.Uuid`) + PostgreSQL 19 (PG 18/17 callouts) + `pgvector 1.0.0` + Valkey 9.2.2 (Redis 8/7 compatible) + Kafka 4.4.0 (KRaft) + Temporal (Spring Boot SDK) + Gateway API v1.5 + OpenTelemetry (CNCF Graduated May 2026) + Spring AI 2.1.1 / MCP `2026-07-28` + OpenTofu 1.13.11**.
- **Sequential 4-Stage Roadmap (92 Lessons Total: 78 Core + 14 Optional):**
  - **Stage 1 (Zero → Mid-Level Core, 27 Lessons: `0001`–`0027`, Phases 0–5) → `nexus-commerce v1.0` (`reference/mid-level-capstone-spec.html`)**
  - **Stage 2 (Mid-Level → Senior Distributed Core, 31 Lessons: `0028`–`0058`, Phases 6–13) → `nexus-commerce v2.0` (`reference/capstone-project-spec.html`)**
  - **Stage 3 (80/20 Senior Production Engineering, 20 Lessons: `0059`–`0078`, Phases 14–17) → `nexus-commerce v3.0` Final Resume Capstone (`reference/stage3-production-milestone-spec.html` & `reference/oncall-cli-and-incident-runbook.html`)**
  - **Stage 4 (Optional Deep-Dive Shelf, 14 Lessons: `0079`–`0092`, Phases 18–20) → `nexus-commerce v4.0` Optional Extensions (`reference/pro-cloud-capstone-spec.html`)**
- **Retention & Interview Conversion Tools:**
  - **Dashboard UX (`index.html`):** Global `Java 25 LTS` / `Kotlin 2.5` preference switch, smart **Continue Lesson `00XX`** button, instant keyword/status filter (`/` shortcut), and 1-click JSON Progress Backup/Restore (`Export Backup` / `Import Backup`).
  - **Weekly Spaced Recall & Senior Interview Defense (`reference/spaced-review-and-interview-defense.html`):** 30 interleaved cross-phase synthesis cards (filterable by `Completed Lessons Only` & `Needs Review`) + 10 Mid-vs-Senior `nexus-commerce` architectural defense answers + `STAR + Guardrail` postmortem template.
  - **Printable Production Triage Desk Sheet (`reference/oncall-cli-and-incident-runbook.html`):** 1-page symptom-driven PostgreSQL 19, Java 25 `jcmd`/JFR, Linux `curl`/`ss`, Kafka/SQS, and Kubernetes rollback runbook.

---

## Complete Sequential Curriculum (`0001`–`0092` across Phases 0–20)

### STAGE 1: Zero → Mid-Level Java 25 LTS & Kotlin 2.5 Spring Boot 4.2 (`0001`–`0027`) → `nexus-commerce v1.0`
- **Phase 0 (`v0.1` — Foundations, HTTP/2 & Jackson 3, Modern Java 25 / Kotlin 2.5):** `0001`–`0003`
- **Phase 1 (`v0.2` — Build Systems, Local Docker Compose Workflow, IoC/DI & AOP):** `0004`–`0010`
- **Phase 2 (`v0.3` — REST WebMvc, Validation, ProblemDetail, Money/UTC/Clock/PII & OpenAPI/`oasdiff`):** `0011`–`0016`
- **Phase 3 (`v0.4` — PostgreSQL 19, HikariCP/PgBouncer, Production SQL & `JdbcClient`, Indexes, Flyway & Keyset Pagination):** `0017`–`0021`
- **Phase 4 (`v0.5` — Hibernate 7 JPA, N+1 Defense, Projections, Specifications & ACID Transactions):** `0022`–`0025`
- **Phase 5 (`v1.0` — JUnit 6 Slice Testing `RestTestClient`/`@MockitoBean` & Testcontainers `@ServiceConnection`):** `0026`–`0027`

### STAGE 2: Mid-Level → Senior Distributed Backend Engineering (`0028`–`0058`) → `nexus-commerce v2.0`
- **Phase 6 (`v1.1` — Edge HTTP, SSE/WebSockets & Read-Replica/Partitioning/Sharding Scaling):** `0028`–`0030`
- **Phase 7 (`v1.2` — Valkey/Redis Caching, Locks, Idempotency, Multi-Tier L1/L2, Bucket4j & Internals):** `0031`–`0036`
- **Phase 8 (`v1.3` — Resilience4j, Retry Budgets & Spring 7 `@Retryable` / `@ConcurrencyLimit`):** `0037`
- **Phase 9 (`v1.4` — Event-Driven Architecture, Kafka 4.4 KRaft, Transactional Outbox, Schema Registry/EOS & Ops):** `0038`–`0042`
- **Phase 10 (`v1.5` — Spring Security 7, JWT RTR, RBAC/BOLA, OAuth2 PKCE, Passkeys, mTLS & OWASP):** `0043`–`0047`
- **Phase 11 (`v1.6` — Java 25 Virtual Threads & JEP 491, Locking, ShedLock & JFR Diagnostics):** `0048`–`0051`
- **Phase 12 (`v1.7` — DDD & Spring Modulith 2, Sagas, Temporal Durable Execution, HMAC Webhooks/WireMock, System Design & ADRs):** `0052`–`0056`
- **Phase 13 (`v2.0` — Enterprise Migration Boot 3 → 4.2 / `ScopedValue` & Kotlin 2.5 Coroutines / Context Parameters / `MockK`):** `0057`–`0058`

### STAGE 3: 80/20 Senior Production Engineering (`0059`–`0078`) → `nexus-commerce v3.0` (Final Resume Capstone)
- **Phase 14 (`v2.1` — PostgreSQL 19 MVCC/Locks/Deadlocks, Linux Container Diagnostics & Networking):** `0059`–`0061`
- **Phase 15 (`v2.2` — Actuator, W3C Tracing, ECS JSON Logs, PromQL SLOs, Native OTel LGTM, `k6` & `@Async`):** `0062`–`0068`
- **Phase 16 (`v2.3` — GitHub Actions CI + OIDC/SBOM, Java 25 Distroless/Buildpacks/ZGC, K8s Workloads/Probes/Gateway API v1.5 & Zero-Downtime):** `0069`–`0074`
- **Phase 17 (`v3.0` — AWS 80/20 Backend Surface: VPC/IAM/OIDC, SQS+DLQ & ECS Fargate/ALB, S3 Presigned URLs, RDS Proxy/Secrets Manager/Restore Drills):** `0075`–`0078`

### STAGE 4: Optional On-Demand Deep-Dive Shelf (`0079`–`0092`) → `nexus-commerce v4.0`
- **Phase 18 (`v4.0-opt` — K8s CPU/HPA/PDB, Helm/Cosign/SBOM & OpenTofu 1.13 / Terraform IaC):** `0079`–`0081`
- **Phase 19 (`v4.0-opt` — gRPC/GraphQL, Postgres FTS/`pgvector 1.0.0`/ES/CQRS, Multi-Tenancy/OpenFeature, NoSQL & Debezium CDC):** `0082`–`0086`
- **Phase 20 (`v4.0-opt` — GraalVM/Leyden AOT, Spring AI 2.1.1 + MCP `2026-07-28`, Spring Data JDBC/jOOQ, Gateway, Batch 6 & ArchUnit):** `0087`–`0092`
