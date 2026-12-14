# Learner Baseline & Two-Part 2027 Curriculum Architecture

**Status:** active

The learner is a junior Android developer starting backend system design from scratch, aiming in 2027 to pass junior-to-mid (L3/L4) backend system design interviews first, then senior (L5+) interviews (see [[MISSION.md]]). Primary stack: **Kotlin + Spring Boot** (Java 21/25 LTS + Virtual Threads), with **Java + Spring Boot** equivalents alongside.

**Implications for teaching**
- **Zone of Proximal Development:** Start at Step 01 (`0019: Your First Endpoint`). Leverage claimed Android prior knowledge (Retrofit/OkHttp, JSON, Room, Paging 3, FCM, Doze, `CredentialManager`) as the client-side mirror of each backend concept, verifying depth through interactive practice rather than assuming mastery.
- **Part 1 (Steps 01–23 + PulseOrder M1–M8):** Phase 0 builds and deploys a stateless Kotlin/Spring/Postgres service (`0019–0024`); Phase 1 covers estimation, indexes, cursor pagination, caching, idempotency, real-time SSE/FCM, and L3 case studies (`0014, 0010, 0015, 0009, 0008, 0025, 0026`); Phase 2 covers replication/sharding, consistent hashing, rate limiting, resilience/virtual threads, Kafka/KRaft, job schedulers, outbox/CDC, object storage/CDN, L4 case studies, and observability/SLOs (`0028, 0006, 0001, 0012, 0005, 0017, 0011, 0018, 0029, 0027`).
- **Part 2 (Steps 24–32 + NexusPulse S1–S5):** Unlocked after Part 1 and PulseOrder are solid—covering Sagas & double-entry ledgers (`0030`), Expand-Contract DDL (`0016`), full-text search & inverted indexes (`0031`), C10M gateways (`0013`), LSM vs B-Trees (`0002`), Raft (`0003`), Spanner TrueTime (`0007`), CRDTs (`0004`), and 2027 GenAI/RAG & agentic backends (`0032`).
