# Backend, Linux, Cloud & DevOps Engineering Roadmap (2027 Edition)

> **Scope:** On-the-job backend engineering technologies, internals, and workflows only.
> Interview-only tracks (DSA, system design rounds, behavioral prep, AI/live-debugging interview drills) are intentionally excluded so you can track them separately.
>
> **Primary Spine:** **Java 25 LTS / Kotlin 2.5 + Spring Boot 4.2.1** (aligned with your 92-lesson workspace: `MISSION.md`, `NOTES.md`, `lessons/0001`–`0092`, and progressive section-by-section capstone `reference/nexus-commerce-progressive-plan.html`).
> **Cross-Track Boundaries:** Because you maintain **separate tracks** for **Go**, **Cloud**, and **Systems (C / C++ / Rust)**, those deep dives are preserved without deletion in [Section 7: Optional & Accessories Shelf](#7-optional--accessories-shelf-zero-items-deleted) so this roadmap stays strictly 80/20 for backend engineering.
>
> **Baseline date:** December 20, 2026 (targeting 2027 production stacks).

---

## 1. In-Demand Backend Tech Stack (2027 Baseline)

*Go deep on **one** primary language track (**Java 25 LTS / Kotlin 2.2+**). Other ecosystems are cataloged below and preserved in [Section 7.1](#71-polyglot-language-tracks-go-python-node-c-rust) so nothing is lost.*

| Layer | Best Default Pick | Strong Alternatives | Late-2026 Version Baseline | Practical Notes |
| :--- | :--- | :--- | :--- | :--- |
| **Language** | **Java / Kotlin** | Python *(AI roles)*, Go *(separate track)*, TypeScript, C#, Rust *(separate track)* | Java **25 LTS / 21 LTS**; **Kotlin 2.5.0** (Dec 2, 2026; Boot 4.2 baseline `2.2+`); Python **3.14–3.15** (`uv`); Node.js **26 LTS**; Go **1.27.5**; **.NET 10 LTS / 11 STS** | Avoid EOL branches (Kotlin 2.2, Python 3.10, Node.js 20, Go 1.25, .NET 8/9). |
| **Web / API Framework** | **Spring Boot** | FastAPI, Node.js / NestJS / Express, ASP.NET Core, Gin / Echo | **Spring Boot 4.2.1** (OSS to Dec 31, 2027; Framework **7.1.x**, Security **7**, Hibernate **7**) | Avoid Boot 3.5 (EOL Jun 30, 2026) and 4.0 (OSS EOL Dec 31, 2026). Boot 4.x includes Jakarta EE 11, **Jackson 3** (`tools.jackson.*`), **JSpecify** `@NullMarked`, native API versioning, and `spring-boot-starter-opentelemetry`. |
| **Primary Database** | **PostgreSQL** | MySQL, SQL Server, DynamoDB, SQLite | **PostgreSQL 19** (Nov 19, 2026) or PG 18/17; **`pgvector 1.0.0`** (Dec 8, 2026) | PG 19 adds **`REPACK (CONCURRENTLY)`**, **`EXPLAIN (ANALYZE, IO)`**, **`WAIT FOR LSN`**, **`pg_plan_advice`/`pg_stash_advice`**, **parallel autovacuum** on indexes, auto-scaling I/O workers (`io_min_workers`/`io_max_workers`), and restart-free logical replication from `wal_level = replica`. `pgvector 1.0.0` requires **PG 15+** and enables `strict_order` iterative HNSW scans by default (`hnsw.max_scan_tuples = 20000`). |
| **Caching** | **Valkey** *(default)* / Redis | Memcached, Upstash | **Valkey 9.2.2** (Dec 9, 2026; latest major) / **9.0.9** / **8.0.14** *(older 8.0 maintenance)*; **Redis 8.x** (RSALv2/SSPL) | Valkey 9.2 adds forkless snapshots & full syncs, LZ4/zstd replication compression, B+ tree sorted sets, Path Hash, ACL roles, and built-in hot-key detection. Default on AWS ElastiCache & Google Memorystore. |
| **Messaging & Workflows** | **AWS SQS** → **Apache Kafka** | RabbitMQ, Pub/Sub, NATS, **Temporal**, AWS Step Functions | **Kafka 4.4.0** (Oct 2026; KRaft-only; 3.9 was last ZooKeeper bridge) | Use SQS for simple work queues, Kafka for event replay/fan-out, and Temporal for long-running multi-step workflows/agents. Kafka 4.1+ supports dynamic KRaft quorum migration (`kraft.version=1`); **4.4.0** adds share-group DLQs and transactional state stores. |
| **Search & Analytics** | Postgres FTS (`tsvector`) → **OpenSearch / Elasticsearch** | ClickHouse, DuckDB, Snowflake, BigQuery | Pair OLTP with CDC → OLAP only when scale demands it | Avoid standing up Elasticsearch prematurely before Postgres FTS/GIN hits limits. |
| **Containers & Orchestration** | **Docker** + **AWS ECS Fargate** | Kubernetes (EKS/GKE), Cloud Run, Podman | Docker/Compose (~59% SO 2026); Kubernetes (~26% SO 2026) | On Kubernetes, `ingress-nginx` was **archived read-only Mar 24, 2026** — learn **Gateway API v1.5** (released Feb 27, 2026). |
| **Cloud & IaC** | **AWS** *(80/20 surface)* + **Terraform / OpenTofu** | Azure (~25%), GCP (~25%), Cloudflare (~25%), CDK, Pulumi | **OpenTofu 1.13.11** (Nov 30, 2026; security support to Aug 2027) | AWS leads (~42% SO 2026). OpenTofu maintains HCL compatibility under Linux Foundation governance. Deep multi-account/network cloud design lives in your separate Cloud track. |
| **CI/CD & Supply Chain** | **GitHub Actions** (+ OIDC) | GitLab CI, Buildkite, Argo CD | PR gate + Trivy + SBOM + Renovate/Dependabot + lockfiles | OIDC federation removes static cloud credentials from CI secrets. Addresses **OWASP A03:2025 – Software Supply Chain Failures**. |
| **Observability** | **OpenTelemetry** + Grafana / CloudWatch | Datadog, Honeycomb, Jaeger, Prometheus/Loki/Tempo | **OTel graduated CNCF (May 2026)** | HTTP and DB semantic conventions are Stable; `gen_ai.*` remains Development status (pin SDK versions). |
| **Applied AI *(Optional)*** | **`pgvector 1.0.0`**, **MCP**, **Langfuse** / eval harnesses | **Spring AI 2.1.1**, LangGraph, PydanticAI, AWS Bedrock, Qdrant | **MCP `2026-07-28`** (stateless; next target **Mar 30, 2027**); **Spring AI 2.1.1** (Dec 2026) | MCP dropped `Mcp-Session-Id`, `initialize`, and SSE resumability; added `server/discover`, `subscriptions/listen`, `_meta`, and `Mcp-Method`/`Mcp-Name` headers. Spring AI 2.1.1 targets Boot 4.2.x with MCP/PDF security fixes and Bedrock Guardrails. |

---

## 2. Mid-Level Backend Engineer (On-the-Job Scope)

### 2.1 Linux Fundamentals & Diagnostics *(Mid-Level)*
- [ ] **Filesystem & Permissions:** POSIX layout (`/etc`, `/var/log`, `/proc`, `/tmp`), `chmod` (e.g., `644`/`755`), `chown`, hard vs. soft (symbolic) links, reading/editing configs safely.
- [ ] **Shell, Streams & Scripting:** Pipes, stdin/stdout/stderr redirection (`>`, `>>`, `2>&1`), exit codes, environment variables, `curl`, `jq`, safe Bash scripting (`set -euo pipefail`, quoting variables, checking exit status).
- [ ] **Processes & Signals:** Processes vs. threads, `ps`, `top`/`htop`, graceful vs. forced termination (`SIGTERM` exit 143 vs. `SIGKILL` exit 137), background jobs, why container entrypoint PID 1 matters for signal forwarding.
- [ ] **Services & Logs:** `systemd` basics (`systemctl status`, `start`, `restart`, `enable`), `journalctl -u <service> -f`, `cron` schedules and timezone/PATH gotchas.
- [ ] **Disk, Memory & Network Checks:** `free -h`, `df -h` vs. **inode exhaustion** (`df -i`), finding deleted-but-still-open files hogging disk (`lsof | grep deleted`), listening ports/sockets (`ss -tulpn`), DNS lookup (`dig`), SSH basics & port forwarding, hostname/hosts resolution.
- [ ] **Structured Troubleshooting Loop:** Reproduce symptom → check service status → inspect logs → test config syntax (e.g., `nginx -t`) → verify ports/network connectivity → check disk/inodes/RAM.

### 2.2 Networking & Protocols
- [ ] **Core Stack:** DNS records (A, AAAA, CNAME, TXT, TTLs), IP/CIDR/subnetting basics, TCP vs. UDP (3-way handshake, retransmits, keep-alive, timeouts), ports, NAT concept.
- [ ] **HTTP & Edge:** HTTP/1.1 vs. HTTP/2 (multiplexing) vs. HTTP/3 (QUIC) awareness, TLS 1.3 termination & Spring SSL Bundles, certificates/SNI concept, reverse proxy vs. forward proxy (Nginx/ALB), CORS preflight.
- [ ] **Transport Patterns:** REST vs. gRPC/Protobuf, polling vs. **SSE (Server-Sent Events)** vs. WebSockets, basic CDN caching headers (`Cache-Control`, `ETag`).

### 2.3 Backend Core, Spring Boot 4.2, Data Correctness & APIs
- [ ] **Primary Language & Runtime (Java 25 LTS / Kotlin 2.2+):** Records, sealed hierarchies, pattern matching, **JSpecify `@NullMarked`** nullability contracts, concurrency primitives (threads vs. **Virtual Threads / JEP 491** & Kotlin Coroutines, `Semaphore` / `@ConcurrencyLimit` bounds instead of sizing classic thread pools for virtual threads, race conditions, locks).
- [ ] **Build, Local Workflow & Config:** Gradle/Maven BOMs, reproducible lockfiles, semantic versioning, environment-based config (12-Factor App), **`spring-boot-docker-compose`** (`compose.yaml`), `.http` request files, Virtual Thread debugger basics (`Suspend: Thread` / tracepoints).
- [ ] **Spring Boot 4.2 & Framework 7.1 Specifics:** IoC/DI, profiles, **Jackson 3** (`tools.jackson.databind.json.JsonMapper` migration delta from `com.fasterxml.jackson`), declarative outbound clients (`RestClient` / `@HttpExchange` / `@ImportHttpServices`), native API versioning (`ApiVersionConfigurer`).
- [ ] **Data Correctness Essentials:** **Money & decimals** (`BigDecimal` or integer minor units — never `float`/`double`, explicit rounding modes & ISO currency codes); **Time & timezones** (store UTC `Instant`, use monotonic clocks for durations/timeouts, avoid DST traps); **PII & log safety** (redacting/masking PII in logs, traces, and exception payloads).
- [ ] **REST API Craft:** Resource modeling, status codes, offset vs. cursor/keyset pagination, filtering/sorting, error schemas (**RFC 9457 Problem Details**), API versioning/deprecation, idempotency keys, OpenAPI specs & schema diffs.
- [ ] **gRPC & Serialization:** `.proto` schema design, field numbers & backward compatibility, unary vs. streaming RPCs, JSON vs. Protobuf tradeoffs.
- [ ] **Webhooks & External Integrations:** Outbound/inbound **HMAC signature verification** (constant-time comparison + timestamp replay window), stubbing flaky third-party APIs with **WireMock**.
- [ ] **Clean Service Structure:** Layering/hexagonal basics, dependency injection, DTO vs. entity separation, input validation, graceful shutdown (`SIGTERM` drain of in-flight requests).

### 2.4 Databases, Storage & Migrations
- [ ] **PostgreSQL Core (PG 19 / 18 / 17):** Normalization vs. pragmatic denormalization, constraints/foreign keys, JSONB, B-tree / composite / partial / GIN indexes, basic full-text search (`tsvector`).
- [ ] **Pragmatic Data Modeling Patterns:** **Soft-delete traps** (breaking unique constraints unless using partial unique indexes), explicit state-machine columns/transitions, append-only audit tables.
- [ ] **Production SQL & Hibernate 7 JPA:** CTEs, window functions, `UPSERT` (`ON CONFLICT`), `JdbcClient` vs. JPA; Hibernate 7 lazy-loading pitfalls, N+1 prevention, DTO projections vs. entity graphs, batch inserts/updates, **`open-in-view: false`**.
- [ ] **Query & Connection Performance:** `EXPLAIN (ANALYZE, BUFFERS)` (plus **`IO`** in PG 19), seq scan vs. index scan, `pg_stat_statements` basics, connection pool sizing (HikariCP / PgBouncer concept).
- [ ] **Transactions & Concurrency:** ACID, `READ COMMITTED` vs. `REPEATABLE READ` vs. `SERIALIZABLE`, optimistic vs. pessimistic locking (`SELECT ... FOR UPDATE`), deadlock causes & mitigation.
- [ ] **Migrations, Object Storage & Backups:** Flyway or Liquibase versioned additive migrations; S3 buckets, **presigned URLs** for direct client uploads, lifecycle policies; automated backup restore verification (not just enabling backups).

### 2.5 Caching & Async Messaging
- [ ] **Valkey / Redis:** Strings, Hashes, Sets, Sorted Sets; **cache-aside**, TTLs, invalidation strategies, **cache stampede** prevention (jitter/singleflight), basic rate limiting (token bucket / fixed vs. sliding window).
- [ ] **Work Queues (SQS):** Decoupling slow calls, **at-least-once delivery**, idempotent consumers (DB unique constraint + dedupe key), visibility timeouts, retries with backoff, **Dead-Letter Queues (DLQs)** & redrive.
- [ ] **Kafka Mental Model:** Topics, partitions, per-partition ordering, consumer groups, offsets, KRaft (no ZooKeeper in Kafka 4.x), choosing SQS vs. Kafka.

### 2.6 Cloud (AWS 80/20 Backend Surface — 7 Core Services)
*Deferred deep cloud networking, multi-account orgs, and HA/DR engineering live in your separate Cloud track — see [Section 7.3](#73-deep-cloud-track-beyond-backend-8020).*
- [ ] **IAM & Secrets:** Users vs. Roles, least-privilege policies, ECS Task Role vs. Execution Role, GitHub OIDC federation, Secrets Manager vs. SSM Parameter Store.
- [ ] **VPC Foundations (Mental Model):** Public vs. private subnets, Route Tables, Internet Gateway vs. NAT Gateway (and egress cost impact), Security Groups (stateful) vs. NACLs (stateless concept).
- [ ] **Core Managed Services:**
  1. **ECS on Fargate** (+ **ECR**, task defs, health checks, auto-rollback).
  2. **RDS PostgreSQL (+ RDS Proxy)** (private subnet, Multi-AZ, parameter groups, pooling for bursty containers/Lambda, verified backup restores).
  3. **Lambda** (event triggers, cold starts, concurrency, 15-min timeout limits).
  4. **S3** (presigned URLs, versioning, lifecycle rules).
  5. **SQS** (queues, visibility timeouts, DLQ).
  6. **CloudWatch** (logs, metrics, alarms — paired with OpenTelemetry).
  7. **ALB** (L7 host/path routing, TLS termination, target group health checks) vs. NLB (L4 concept).

### 2.7 DevOps, Containers, CI/CD & Kubernetes Literacy
- [ ] **Docker (Go Deep):** Multi-stage builds, layer caching, `.dockerignore`, slim/Distroless hardened base images, non-root user, signal forwarding, `HEALTHCHECK`, `docker-compose` local stack.
- [ ] **GitHub Actions CI/CD:** PR gate (lint, format, unit + slice + Testcontainers integration tests, OpenAPI diff check, **Trivy** / dependency CVE scan) + deploy workflow (OIDC → ECR → rolling ECS Fargate deploy with failing test/health-check rollback).
- [ ] **IaC Literacy (Read-Only Pass):** Read one small AWS Terraform/OpenTofu config (`provider`, `resource`, `variable`, `output`, `state`, `plan`).
- [ ] **Kubernetes Literacy (Weekend Pass — Updated for 2027):** Run `kind`/`minikube` once. Understand `Pod`, `Deployment`, `Service`, `ConfigMap`/`Secret`, readiness/liveness/startup probes, and **Gateway API v1.5** (`GatewayClass`, `Gateway`, `HTTPRoute`, `GRPCRoute`) instead of archived `ingress-nginx` annotations. Debug a broken env var / `CrashLoopBackOff` with `kubectl get`, `describe`, and `logs`.

### 2.8 Security, Auth & Software Supply Chain
- [ ] **AuthN / AuthZ:** Cookies (`HttpOnly`, `Secure`, `SameSite`) vs. JWTs (short-lived access + refresh-token rotation), **OAuth 2.0** (Auth Code + PKCE, Client Credentials), **OIDC**, RBAC & object-ownership checks.
- [ ] **OWASP Essentials:** **OWASP API Security Top 10:2023** (API1 BOLA/IDOR, API2 Broken Auth, API3 Property-Level Auth, API4 Unrestricted Resource Consumption, API5 BFLA) + **OWASP Top 10:2025** (Broken Access Control, Security Misconfiguration, **A03:2025 – Software Supply Chain Failures**).
- [ ] **App & Supply Chain Hygiene:** Parameterized queries (SQLi), Argon2id password hashing, SSRF protection, payload/rate limits, secret scanning in Git, dependency pinning & lockfiles, automated updates (Dependabot/Renovate), never logging secrets/PII, basic **SBOM** generation & artifact integrity checks.

### 2.9 Testing, Observability & Resilience
- [ ] **Testing Stack:** Unit tests (with injected `Clock` for deterministic time), slice tests (`@WebMvcTest` + `RestTestClient`/`@MockitoBean`, `@DataJpaTest`), **Testcontainers** (`@ServiceConnection` with real Postgres/Valkey/Kafka), concurrency/race-condition tests, OpenAPI contract/diff checks, **WireMock** for external stubs, **`k6`** load testing for real p95/p99 bottlenecks.
- [ ] **OpenTelemetry (CNCF Graduated — May 2026):** Traces (W3C `traceparent` propagation across HTTP/gRPC/queues), metrics (duration histograms, error counters), correlated structured JSON logs (`trace_id`, `request_id`). Export via Boot 4 native `spring-boot-starter-opentelemetry` + OTel Collector to Grafana LGTM / Jaeger / CloudWatch.
- [ ] **Resilience & Alerting:** **Four Golden Signals** (Latency p95/p99, Traffic, Errors, Saturation), explicit client/DB timeouts everywhere, retries with **exponential backoff + jitter**, **retry budgets** (preventing multi-hop retry storms — retry at 1 layer + cap total retry % per client), circuit breakers.

### 2.10 Applied AI Backend *(Optional Track — For AI-Enabled Backend Roles)*
- [ ] **LLM APIs & Tooling:** Prompt templates, **structured JSON outputs**, SSE token streaming, tool/function calling, handling 429 rate limits & provider fallbacks. (JVM track: **Spring AI 2.1.1** on Boot 4.2.x — includes Dec 2026 MCP/PDF security patches & Bedrock Guardrails.)
- [ ] **RAG & `pgvector 1.0.0`:** Chunking/embedding pipelines, HNSW indexes, hybrid search (BM25/FTS + vector), **basic pre-retrieval ACL filtering** (never leak unauthorized chunks to the prompt), filtered recall & **iterative index scans** (`strict_order` enabled by default in `pgvector 1.0.0`, `hnsw.max_scan_tuples = 20000`, requires PG 15+; rewrite distance-threshold filters using `MATERIALIZED CTE`).
- [ ] **Stateless MCP (`2026-07-28` Spec):** Build a small Streamable HTTP **MCP server** implementing `server/discover`, **`subscriptions/listen`** (replacing legacy `resources/subscribe` & GET notifications), per-request `_meta` / `Mcp-Method` / `Mcp-Name` headers, and schema-validated tools (no legacy `Mcp-Session-Id` or `initialize` handshake), with user-scoped auth and tool-output validation.
- [ ] **LLM Observability & Evals:** Track tokens, TTFT, latency, and cost/request (e.g., Langfuse; pin OTel `gen_ai.*` SDK versions since conventions are Development status). Maintain a golden eval set (happy path + edge + refusal cases), deterministic assertions first, binary LLM-as-judge checks, CI regression gate.
- [ ] **OWASP LLM Top 10 (Aug 2026) Basics:** Defend against **LLM01 Prompt Injection** (#1 — never pass raw model output into SQL/shell/authz), **LLM02 Sensitive Info Disclosure / PII leakage** (#2), **LLM03 Excessive Agency** (#3, up from #6 in 2025!), and **LLM06 Unbounded Consumption** (#6, up from #10 in 2025! — per-user quotas/budgets).

### 2.11 Day-to-Day Engineering Craft
- [ ] **Git Hygiene:** Small atomic PRs, rebasing, Conventional Commits, Git worktrees for parallel tasks. *(Commit signing preserved in [Section 7.4](#74-specialist-devops-mesh--security-accessories).)*
- [ ] **Spec-Driven / AI-Assisted Workflows:** Writing short implementation specs (requirements, invariants, security boundaries, failure cases) before using coding agents; reviewing generated diffs carefully for N+1 queries, missing authz checks, missing timeouts, and hallucinated dependencies.
- [ ] **Lightweight Documentation:** Crisp README runbooks (how to run locally, deploy, roll back, check logs).

---

## 3. Senior Backend Engineer (On-the-Job Scope)

### 3.1 Linux Internals, Containers & Kernel Plumbing *(Senior-Level — Consumer Literacy)*
*C / C++ / Rust programming, kernel modules, and writing raw eBPF programs are intentionally kept in [Section 7.2](#72-systems--low-level-track-c-c-rust-kernel-internals).*
- [ ] **Resource Accounting & Bottlenecks:** **Load average** vs. CPU core count (runnable + uninterruptible I/O wait), CPU steal vs. iowait, **virtual memory**, **page cache** (why free RAM looks low while healthy), swap thrashing, context switching overhead.
- [ ] **Container Isolation Internals:** Linux **namespaces** (PID, net, mnt, user) and **cgroups v2** (CPU CFS throttling, memory limits, why JVM heaps must respect container limits `-XX:MaxRAMPercentage=75.0` to avoid **OOMKill / Exit code 137** found via `dmesg`/events).
- [ ] **Limits & Process Lifecycle:** `ulimit` soft vs. hard limits (especially open **file descriptors** / `EMFILE` under high concurrency), zombie vs. orphan processes, TCP socket states (`TIME_WAIT`, ephemeral port exhaustion, `CLOSE_WAIT` leaks).
- [ ] **Power CLI & Syscall Inspection:** Fast log slicing (`grep`/`rg`, `sed`, `awk`, `sort | uniq -c`), `strace` basics (watching slow/failing syscalls), `tcpdump` / `wireshark` capture basics, `iostat`/`vmstat` concepts.
- [ ] **eBPF Literacy (Consumer Level):** What **eBPF** does in modern cloud plumbing (no need to write kernel C): **Cilium** CNI/L4 packet forwarding replacing linear `iptables`, zero-instrumentation observability/profiling, runtime security (Falco/Tetragon concepts).

### 3.2 Advanced Networking & Traffic Architecture
- [ ] **Multi-Tier Edge & Routing:** Anycast/GeoDNS, CDN caching (`stale-while-revalidate`, purge invalidation), L4 vs. L7 failover, API Gateway patterns (BFF, Envoy Gateway / Kong / AWS API GW / Spring Cloud Gateway).
- [ ] **Cloud Networking Awareness:** PrivateLink / VPC Endpoints (private traffic + cutting NAT Gateway bills). *(VPC peering & Transit Gateway deep dives live in [Section 7.3](#73-deep-cloud-track-beyond-backend-8020).)*
- [ ] **Hard Protocol Pitfalls:** gRPC HTTP/2 persistent connection load-balancing stickiness (why L4 LBs skew pods and why L7/client-side LB is needed), **mTLS** service-to-service identity, WAF/DDoS protection, distributed rate-limiting tradeoffs (local vs. Valkey sliding window vs. edge).

### 3.3 Runtime Tuning, Concurrency & Distributed Patterns
- [ ] **JVM & Spring Runtime Tuning:** G1 / Generational ZGC pause behavior, container-aware heap/metaspace sizing, **`ScopedValue` (JEP 506)** replacing `ThreadLocal` under virtual threads, **AppCDS / Project Leyden AOT cache** vs. GraalVM Native startup tradeoffs, CPU & allocation flamegraphs (`jcmd` / **JFR** / `async-profiler`).
- [ ] **Consistency & Coordination:** CAP / PACELC tradeoffs, Raft/consensus concepts, linearizability vs. eventual consistency, **clock skew / NTP & monotonic leases**, distributed locks pitfalls (leases, **fencing tokens**).
- [ ] **Modular Monoliths & Resilient Data Flows:** **DDD & Spring Modulith 2** (enforcing clean module boundaries *before* splitting into microservices), **Transactional Outbox**, **Saga** (choreography vs. orchestration), compensating actions, avoiding dual writes, idempotent workflows.
- [ ] **Load Protection & Capacity Math:** Backpressure, load shedding, bulkheads (isolating noisy tenants/dependencies), graceful degradation, tail-latency amplification in fan-out calls, **capacity sizing math** (translating target QPS, payload size, and p99 latency into HikariCP pools, RAM, and Kafka partition counts).

### 3.4 Database Internals, Scale & Data Pipelines
- [ ] **Storage Engine Internals:** **B-tree vs. LSM-tree** read/write/space amplification tradeoffs, Write-Ahead Logging (WAL), fsync/durability, Postgres **MVCC**, bloat, `VACUUM`/autovacuum tuning (**parallel autovacuum** & auto-scaling I/O workers in PG 19), **`REPACK (CONCURRENTLY)`** (PG 19), buffer pool tuning, `pg_plan_advice`/`pg_stash_advice`.
- [ ] **Pooling & Horizontal Scale:** **PgBouncer** transaction-pooling caveats (prepared statements, temp tables, session variables), read replicas & read-after-write consistency (LSN tracking / PG 19 **`WAIT FOR LSN`**), declarative partitioning (time/hash), sharding keys & hotspot avoidance, consistent hashing, Bloom filters.
- [ ] **Zero-Downtime Migrations & Safe Backfills:** **Expand-and-contract** pattern (add nullable → dual-write/backfill → switch reads → drop), `CREATE INDEX CONCURRENTLY`, lock timeouts (`lock_timeout`, `statement_timeout`), **batched throttled backfills** (avoiding replication lag & WAL spikes), rollback safety.
- [ ] **Polyglot Persistence & OLAP:** OLTP → OLAP pipelines (**Debezium CDC** → Kafka → S3/Iceberg/ClickHouse/Snowflake; PG 19 restart-free logical replication from `wal_level = replica`), OpenSearch/Elasticsearch index aliasing & reindexing, DynamoDB single-table tradeoffs, double-entry ledger modeling.
- [ ] **Multi-Tenancy:** Shared schema vs. schema-per-tenant vs. DB-per-tenant, Postgres Row-Level Security (RLS) performance tradeoffs, noisy-neighbor quotas.

### 3.5 Caching at Scale, Kafka 4.x & Durable Execution
- [ ] **Multi-Tier Caching:** L1 in-process (Caffeine) + L2 Valkey/Redis, Cluster vs. Sentinel, hot-key mitigation (Valkey 9.2 built-in hot-key detection), eviction policies (`allkeys-lru`, `volatile-ttl`), cold-start cache warming.
- [ ] **Apache Kafka 4.x (Backend Consumer Ops):** Partition key design, cooperative sticky rebalancing (`CooperativeStickyAssignor`), **Schema Registry** (Avro/Protobuf backward/forward compatibility), poison-pill handling, **share-group DLQs** & transactional state stores (4.4.0), replay/backfill runbooks, EOS limits & overhead. *(Self-hosted KRaft controller quorum administration preserved in [Section 7.4](#74-specialist-devops-mesh--security-accessories).)*
- [ ] **Durable Execution:** Replacing fragile cron + queue + DB-state-table chains with **Temporal** (deterministic workflow replay, activities, signals, timers, workflow versioning) vs. **AWS Step Functions** (AWS-native state machines).

### 3.6 Cloud Architecture, HA/DR & FinOps *(Backend Consumer View)*
*Deep multi-region HA/DR implementation, multi-account org design, and full FinOps live in [Section 7.3](#73-deep-cloud-track-beyond-backend-8020).*
- [ ] **Availability, Recovery & Blast Radius:** Multi-AZ vs. active-passive / active-active multi-region concepts, **cell-based architecture** awareness (blast-radius isolation in large fleets), **RTO & RPO** targets, automated restore drills, split-brain prevention.
- [ ] **Backend Unit Economics:** Compute rightsizing (Graviton ARM64), cross-AZ & NAT Gateway transfer costs, S3 tiering, telemetry ingest/cardinality spend, cost per request / per tenant.
- [ ] **Build vs. Buy:** Serverless vs. containers vs. EC2/bare metal, operational overhead vs. vendor lock-in.

### 3.7 Release Engineering, IaC & Kubernetes Operations
- [ ] **IaC in Practice:** Safely modifying Terraform/OpenTofu configs, remote state/locking, drift detection, catching destructive `plan` changes (e.g., `forces replacement` on stateful DBs).
- [ ] **Kubernetes Operations (Consumer Depth):** Reading Helm charts / Kustomize overlays, **Gateway API v1.5** (`ListenerSet`, `TLSRoute`, `HTTPRoute` traffic splitting/CORS, `ReferenceGrant`), diagnosing `OOMKilled`, `ImagePullBackOff`, probe loops, HPA scaling & PDBs. *(GAMMA mesh & Helm umbrella authoring preserved in [Section 7.4](#74-specialist-devops-mesh--security-accessories).)*
- [ ] **Progressive Delivery & Stateful Rollbacks:** Blue/green, **canary deployments** with metric-gated auto-rollback, **dark launches / shadow traffic**, feature flags & kill switches (OpenFeature — separating *deploy* from *release*), **stateful rollback reality** (handling bad rows written by a rolled-back release via forward-fix, replay, or compensating jobs).
- [ ] **Build & Release Velocity:** DORA metrics (deploy frequency, lead time, change failure rate, MTTR), CI caching/parallelization, flaky test quarantine.

### 3.8 Security, Compliance & Crypto-Agility
- [ ] **Enterprise Identity:** SSO/SAML/OIDC federation, scoped M2M tokens, short-lived credentials. *(DPoP token binding for delegated fintech/MCP flows preserved in [Section 7.4](#74-specialist-devops-mesh--security-accessories).)*
- [ ] **Threat Modeling & Supply Chain:** STRIDE reviews, mTLS zero-trust networking, **signed container images (Cosign)**, SLSA/SBOM verification, KMS envelope encryption, automated secret rotation.
- [ ] **Post-Quantum Cryptography (PQC) Readiness (30-Min Awareness):** **Crypto-agility** (keeping TLS/signing libraries current and algorithms swappable), understanding hybrid **ML-KEM (FIPS 203)** key exchange and larger **ML-DSA (FIPS 204)** signatures/cert chains (latency, MTU, CDN impacts), and **NIST IR 8547 (Oct 27, 2026)** timelines: quantum-vulnerable public-key algorithms **deprecated after 2030** and **disallowed after 2035**. *(`SLH-DSA / FIPS 205` detail preserved in [Section 7.4](#74-specialist-devops-mesh--security-accessories).)*
- [ ] **Compliance Engineering:** Architectural impact of SOC 2 (audit logs, least privilege, change controls), GDPR/CCPA (right-to-delete across DBs, backups, queues, and vector stores), HIPAA/PCI isolation boundaries.

### 3.9 Observability, Profiling & SRE Operations
- [ ] **Telemetry Architecture:** OTel Collector pipelines (batching, **tail-based sampling** to retain errors/slow traces while sampling healthy traffic), metric cardinality hygiene, continuous profiling.
- [ ] **SLOs & Real Backend Failure Alerts:** User-facing SLIs/SLOs, error-budget policies, multi-window **burn-rate alerts**, plus concrete backend alerts for **Kafka consumer lag**, **DB connection-pool saturation**, **DLQ depth > 0**, and **TLS cert expiry**.
- [ ] **Operational Discipline:** Incident mitigation vs. root cause, **blameless post-mortems** with systemic fixes, game days / fault-injection drills.

### 3.10 Production Applied AI & Agentic Backends
- [ ] **Vector Scale & Hybrid Search:** `pgvector 1.0.0` tuning (async I/O, `halfvec`, binary quantization with re-ranking, iterative scan limits) and knowing when to graduate to OpenSearch/Qdrant/dedicated engines.
- [ ] **Durable Agent Workflows:** Running long-lived agents/tools on **Temporal** (checkpointed state, retries, human-in-the-loop approval gates, idempotent side-effecting tool calls, strict per-user authorization inside every tool call).
- [ ] **Eval Rigor, Routing & Caching:** Human-calibrated LLM-as-judge rubrics, separating retrieval recall vs. faithfulness, shadow/canary online evals, **model routing** (cheap/small vs. frontier), prompt/prefix & semantic caching *(watch cross-user permission leaks!)*, per-tenant token budgets, immutable **model version pinning** against silent behavior drift.
- [ ] **AI Governance:** Red-teaming/prompt-injection CI tests, strict pre-retrieval ACL enforcement, PII/DLP gateways (e.g., Bedrock Guardrails), action audit trails.

### 3.11 Technical Standards & AI-Era Guardrails
- [ ] **Written Architecture:** 1-page **RFCs / ADRs** covering Context, Options, Decision, Tradeoffs, Failure Modes, Rollout, and Rollback.
- [ ] **Automated Architectural Guardrails:** Encoding team invariants in CI — **ArchUnit** (JVM) / linters / OpenAPI diff checks / schema compatibility checks / eval gates — so AI-generated and human-written PRs stay maintainable at speed.

---

## 4. Evolving Flagship Project Plan + 14-Week Execution Schedule

### 4.1 One Evolving Flagship System (Mid → Senior)
*Build **one** evolving backend repo (e.g., Order & Catalog Platform — matching `Project 1` → `Project 2` → `Milestone 3` in your workspace) plus tiny disposable sandboxes for Linux, K8s, and Terraform. Do **not** rebuild 6 separate toy CRUD apps.*

| Step | Mid-Level Build (Same Flagship Repo) | Senior-Level Expansion (Same Repo) |
| :--- | :--- | :--- |
| **1. Core API & DB** | Spring Boot 4.2.1 + Postgres + Flyway + REST (cursor pagination, RFC 9457, idempotency, `BigDecimal`/UTC) + slice/Testcontainers tests + Auth (OAuth2/JWT + RBAC/BOLA tests). | **Spring Modulith 2 + ArchUnit** rules, **gRPC** internal endpoint, **zero-downtime expand-and-contract** migration under live `k6` traffic, read-replica routing + `WAIT FOR LSN` experiment. |
| **2. Linux & Networking** | *Disposable container/VM sandbox:* `systemd`/`journalctl`, `df -i`, `lsof`, `ss`, `dig`, `curl`/`jq`, TLS termination behind Nginx, graceful `SIGTERM` drain against your app. | *Fault lab on your app:* trigger cgroup **OOM 137** & CPU throttling, `EMFILE` file-descriptor limit, inspect syscalls with `strace` & packets with `tcpdump`, profile JVM with **JFR / `async-profiler`** flamegraph. |
| **3. Caching & Async** | Add Valkey cache-aside + jitter + rate limiter + **SQS + DLQ** (LocalStack/AWS) for one async job; HMAC-signed webhook endpoint tested with **WireMock**. | Add **Transactional Outbox → Kafka 4.4 (KRaft)** + Schema Registry + cooperative rebalance test + **Temporal** multi-step workflow (kill worker mid-flight & resume) + Redis-down fault injection. |
| **4. DevOps & CI/CD** | Dockerfile (multi-stage, Distroless/non-root, `HEALTHCHECK`), `docker-compose`, GitHub Actions (unit + Testcontainers + OpenAPI diff + Trivy + SBOM) → **OIDC deploy to ECS Fargate** with auto-rollback. | Signed images (**Cosign**) + Renovate/lockfiles + canary/feature-flag/dark-launch rollout + schema-compat CI gate + read/edit a small **OpenTofu/Terraform** PR catching a destructive `plan`. |
| **5. Cloud & Observability** | Private **ECS Fargate + RDS (+ Proxy) + S3 presigned URLs + Secrets Manager + ALB**; wire Boot 4 native **OTel** → traces/metrics/JSON logs + Golden Signal alert + `k6` before/after fix. | **OTel Collector tail-based sampling**, multi-window **SLO burn-rate alerts**, consumer-lag/pool-exhaustion/DLQ/cert alerts, **RDS backup restore drill**, **AWS bill audit** (NAT egress, cross-AZ, telemetry ingest), **1-page ADRs**. |
| **6. K8s (Weekend Pass)** | *Disposable `kind` sandbox:* deploy same image (`Deployment`, `Service`, probes, **Gateway API v1.5 `HTTPRoute`**); break env var → debug `CrashLoopBackOff`. | Add **HPA**, **PDB**, `ListenerSet`/`TLSRoute` read pass, Helm/Kustomize read pass, fix a simulated CPU-throttling or probe loop. |
| **7. Optional AI Track** | Small **RAG + `pgvector 1.0.0`** feature (with basic pre-retrieval ACL) + **stateless MCP `2026-07-28` server** (`server/discover`, `subscriptions/listen`, scoped auth) + Langfuse tracing + golden eval in CI. | Temporal durable agent with human-approval gate, per-tenant token budgets, semantic caching permission tests, prompt-injection CI red-team checks. |

### 4.2 14-Week Mid-Level Hands-On Execution Plan
*Budget: ~10–12 hrs/week alongside work. Every phase ends with a runnable, verifiable check.*

- **Phase 1 (Weeks 1–3): Linux, Networking, Spring Boot 4.2 Core, Auth & Docker**
  - Linux (Mid) + Networking CLI checks against local containers/VMs; DNS, TCP/UDP, HTTP/2, TLS 1.3, reverse proxy.
  - Spring Boot 4.2.1 service (Java 25 / Kotlin 2.2+) with REST (cursor pagination, RFC 9457, idempotency, `BigDecimal`/UTC/PII masking, OpenAPI) + gRPC/Protobuf + Jackson 3 / JSpecify / `RestClient` + HMAC webhook with WireMock.
  - OAuth 2.0/OIDC or JWT auth, RBAC + BOLA checks, input validation, Dependabot/Renovate.
  - PostgreSQL schema, B-tree/GIN/composite indexes, `EXPLAIN (ANALYZE, BUFFERS, IO)`, isolation levels/deadlocks, HikariCP sizing, Flyway/Liquibase migrations, Hibernate 7 (`open-in-view: false`).
  - Multi-stage Docker build, non-root user, `SIGTERM` graceful drain, `HEALTHCHECK`, `docker-compose` (app + Postgres + Valkey), slice tests + **Testcontainers** (`@ServiceConnection`).
  - **Exit check:** `docker-compose up` brings up the authenticated REST + gRPC API, Postgres, and Valkey with Testcontainers passing and graceful `SIGTERM` shutdown verified.

- **Phase 2 (Weeks 4–7): AWS 80/20 Core, Caching, Queues & CI/CD**
  - IAM Roles, Task Role vs. Execution Role, Secrets Manager/SSM, zero static keys.
  - VPC mental model (public/private subnets, SGs, NAT egress), ALB → **ECS Fargate**, private **RDS PostgreSQL (+ RDS Proxy)** + backup restore check, **S3** presigned URLs, **SQS** (visibility timeouts, idempotent consumers, DLQ), **Lambda** (1 event-driven trigger).
  - Valkey cache-aside, TTLs, invalidation, stampede prevention, token-bucket rate limiter; SQS vs. Kafka 4.4 (KRaft) comparison.
  - GitHub Actions PR gate (lint, unit + slice + Testcontainers, OpenAPI diff, **Trivy**, SBOM) + merge-to-main deploy via **GitHub OIDC** → ECR → ECS Fargate with automatic health-check rollback.
  - **Exit check:** Merging a PR tests, scans, deploys to ECS Fargate behind an ALB, and rolls back automatically on a broken health check.

- **Phase 3 (Weeks 8–10): Observability, Resilience, Load Testing & Weekend K8s/IaC Pass**
  - Boot 4 native **OpenTelemetry** (`spring-boot-starter-opentelemetry`): W3C `traceparent` propagation across HTTP/gRPC/SQS, metrics, correlated structured JSON logs (`trace_id`) via OTel Collector → Grafana LGTM / Jaeger / CloudWatch.
  - Four Golden Signals, timeouts, exponential backoff + jitter + **retry budgets**, circuit breakers. Run **`k6`** to surface a p95 latency bottleneck, check `pg_stat_statements` + `EXPLAIN`, add an index/cache fix, and re-measure.
  - **Weekend Platform Literacy Pass (Cap at 8–10 hrs):** Read one small AWS Terraform/OpenTofu config; run `kind`/`minikube` once (`Deployment` + `Service` + **Gateway API v1.5 `HTTPRoute`**), break an env var for `CrashLoopBackOff`, inspect with `kubectl get/describe/logs`, and trigger one container OOM (exit 137).
  - **Exit check:** Inject a 2-second DB sleep or downstream 500, fire a Golden Signal alert, trace alert → span → correlated log → fix verified by `k6`.

- **Phase 4 (Weeks 11–14): Pick Track A or Track B**
  - **Track A — Applied AI / AI-Enabled Backend:** `pgvector 1.0.0` (HNSW, hybrid FTS + vector, iterative scan plan check, basic pre-retrieval ACL); stateless **MCP server (`2026-07-28`)** (`server/discover`, `subscriptions/listen`, scoped auth, structured outputs, SSE streaming, OWASP LLM01/02/03/06 defenses); Langfuse tracing + CI golden eval pipeline (deterministic checks + binary LLM-as-judge). **Exit check:** Deployed AI/RAG + MCP service with recall/latency numbers, token cost dashboard, and PR eval gate.
  - **Track B — Classic Enterprise / High-Scale Backend:** **Apache Kafka 4.4 (KRaft)** in Compose: producer/consumer, partitions, cooperative rebalance, Schema Registry (Protobuf/Avro), DLQ, **Transactional Outbox**; deep SQL (`EXPLAIN`, CTEs, window functions, `UPSERT`, `pg_stat_statements`) + read-replica lag / `WAIT FOR LSN` experiment. **Exit check:** Event-driven flow (Service → Outbox → Kafka → Consumer) with idempotent processing, schema checks, and documented failure handling.

---

## 5. Post-Mid-Level Bridge (Senior Tech Reps)

1. Execute an **expand-and-contract** column rename/backfill (batched & throttled) under live `k6` load with zero errors.
2. Fault-inject Redis/Valkey death, exhausted DB connections, and slow downstream calls; verify timeouts, retry budgets, load shedding, and no retry storms.
3. Wrap one brittle multi-step async workflow in **Temporal** (test worker kill + resume + approval timeout).
4. Audit a real AWS bill (NAT Gateway egress, cross-AZ transfer, RDS sizing, observability ingest) and cut waste.
5. Profile one service with a flamegraph (**JFR / `async-profiler`**) and trace one Linux bottleneck (`vmstat`, `iostat`, `strace`, `dmesg`).
6. Write a 1-page ADR for every non-trivial service/schema change and enforce one architectural guardrail (**ArchUnit** / Spring Modulith / OpenAPI diff gate) in CI.
7. Run a real **RDS backup restore drill** and measure actual RTO/RPO vs. target.

---

## 6. Quick Cut-Line Summary

| Domain | Mid-Level (Learn) | Senior (Learn) | Optional / Separate Track (Preserved in Sec. 7) |
| :--- | :--- | :--- | :--- |
| **Linux & Systems** | Files/perms, shell/pipes, `systemd`/`journalctl`, `df -i`, `lsof`, `ss`, `SIGTERM` | Load avg, page cache, cgroups v2/namespaces, OOM 137, `ulimit`, `strace`, `tcpdump`, eBPF/Cilium literacy | C/C++/Rust systems track, kernel modules, SELinux authoring, raw C eBPF |
| **Languages** | Java 25 LTS / Kotlin 2.2+ (Spring Boot 4.2.1); Python optional for AI | JVM G1/ZGC, `ScopedValue`, JFR/`async-profiler`, Leyden AOT, Spring Modulith 2 | Go track (`Go 1.27.5`), Node 26 LTS, .NET 10/11, Rust |
| **Containers & K8s** | Docker deep, Compose, Testcontainers, ECS Fargate, weekend `kind` + Gateway API v1.5 `HTTPRoute` | Helm/Kustomize reading, Gateway API v1.5 (`TLSRoute`/`ListenerSet`/`ReferenceGrant`), HPA/PDB, probe/OOM debugging | `GAMMA` mesh, EKS design, Karpenter, CNI tuning, Helm umbrella authoring |
| **Cloud, IaC & CI/CD** | AWS 7-service 80/20, GitHub Actions + OIDC + Trivy + SBOM, read 1 OpenTofu config | Edit IaC & `plan` drift, canary/dark-launch/feature flags, stateful rollbacks, DORA, Cosign | Separate Cloud track (peering, Transit GW, multi-account, full DR), Jenkins, multi-cluster Argo CD |
| **Observability** | Boot 4 native OTel + Golden Signals + `k6` | Tail sampling, burn-rate SLOs, lag/pool/DLQ/cert alerts, cardinality cost, flamegraphs | Self-hosted HA Prometheus/Thanos/Loki clusters |
| **Security** | OAuth2/OIDC, JWT, OWASP API 2023 + Top 10:2025 (A03 Supply Chain) | STRIDE, mTLS, KMS envelope encryption, signed images, PQC crypto-agility (FIPS 203–204, NIST IR 8547 2030/2035) | `DPoP`, `SLH-DSA (FIPS 205)`, Git commit signing, FIPS 140-3 impl, pentesting, SOC 2 auditing |
| **AI Layer** | `pgvector 1.0.0`, stateless MCP `2026-07-28` (`server/discover` + `subscriptions/listen`), ACL, tracing, evals, OWASP LLM 2026 | Temporal durable agents, judge calibration, model routing, version pinning, semantic cache safety, quantization | CUDA kernels, pre-training, custom GPU/vLLM cluster ops, MCP `2027-03-30` preview watch |

---

## 7. Optional & Accessories Shelf *(Zero Items Deleted)*

*Everything trimmed from the main 80/20 backend path is preserved here for reference, cross-track linking, or on-demand lookup.*

### 7.1 Polyglot Language Tracks (Go, Python, Node, C#, Rust)
- **Go Track *(your separate course)*:** **Go 1.27.5** (Dec 8, 2026 — security fixes in `encoding/json`, `encoding/json/v2`, `net/http`, PQC support), `go mod`, Gin / Echo, `GOMAXPROCS` / `GOMEMLIMIT` container tuning, **`pprof`** flamegraphs.
- **Python *(secondary for AI-enabled roles)*:** **Python 3.14–3.15** (3.15 released Oct 9, 2026: explicit `lazy` imports PEP 810, built-in `frozendict`, **Tachyon** out-of-process profiler PEP 799, production-ready free-threading), **`uv`**, `asyncio`/typing, FastAPI, **`py-spy`** profiling, PydanticAI / LangGraph.
- **TypeScript / Node.js:** **Node.js 26 LTS** ("Lithium", Oct 28, 2026 — supported to Apr 2029, native Temporal API), `pnpm`/npm, NestJS / Express.
- **C# / .NET:** **.NET 10 LTS / 11 STS** (.NET 11 Nov 10, 2026 — C# 15 union types, STS through Nov 2028), ASP.NET Core.
- **Rust:** Useful in your separate Systems track for high-throughput proxies, CLIs, or Wasm plugins.

### 7.2 Systems & Low-Level Track (C, C++, Rust, Kernel Internals)
- **Deferred to your separate Systems course:** C / C++ / Rust programming, memory allocators, custom data structures.
- **Dedicated Kernel / OS Admin (Skip for normal backend roles):** Writing Linux kernel modules, SELinux policy authoring, authoring raw C eBPF programs (XDP/TC/kprobes).

### 7.3 Deep Cloud Track (Beyond Backend 80/20)
- **Deferred to your separate Cloud course:** VPC peering, Transit Gateway, deep IAM policy engineering & SCPs, AWS multi-account Organization design, full multi-region active-active DR engineering, deep FinOps (Savings Plans, Spot fleets, commitment portfolios).
- **Platform / Cloud-Engineer Specialties:** EKS cluster design, Karpenter node autoscaling, CNI plugin tuning, CDK / Pulumi deep dives, multi-cloud mastery (Azure ~25%, GCP ~25%, Cloudflare ~25%).

### 7.4 Specialist DevOps, Mesh & Security Accessories
- **Git & Developer Security Extras:** SSH/GPG **Git commit signing**.
- **Contract Testing Extra:** **Pact** consumer-driven contract testing (when managing many independent producer/consumer teams beyond OpenAPI diff checks).
- **Kubernetes & Mesh Extras:** **GAMMA** service-mesh Gateway API concepts, Helm umbrella chart authoring, complex Jenkins plugins, multi-cluster Argo CD GitOps platforms.
- **Self-Hosted Infrastructure Extras:** Self-hosted **Kafka KRaft dynamic controller quorum operations** (`AddRaftVoter`/`RemoveRaftVoter`, `controller.quorum.bootstrap.servers`, `kraft.version=1`, `kafka-storage` KIP-1170 binding in 4.4) and self-hosted HA Prometheus/Thanos/Loki clusters.
- **Security Specialist Extras:** **DPoP** token binding (for delegated fintech / MCP OAuth identities), **SLH-DSA (FIPS 205)** stateless hash-based signature internals, FIPS 140-3 crypto implementation, penetration testing exploits, SOC 2 auditor work.

### 7.5 Extra Version Notes & AI/ML Accessories
- **OpenTofu 1.13.x Upgrade Gotchas:** WinRM provisioners removed; `convert` and `assume...` planning helpers added; Go DEFLATE encoder update changes `base64gzip` bytes (watch for unexpected recreation diffs during upgrades).
- **Valkey vs. Redis Compatibility Notes:** Valkey is drop-in compatible with Redis up to 7.2 (`8.0.14` Dec 9, 2026 remains maintained with async I/O threading, dual-channel replication, slot migration); **Redis 8.x** (RSALv2/SSPL) bundles native JSON, FTS, and vector sets.
- **MCP Release Cadence Watch:** Semi-annual spec releases (last Tuesday of March & September); next target revision after `2026-07-28` is **`2027-03-30`**.
- **ML / GPU Infra (Dedicated ML Engineer Scope):** CUDA kernels, model pre-training, custom GPU/vLLM serving cluster operations.
