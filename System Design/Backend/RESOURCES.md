# System Design & Distributed Systems Resources (2027 Edition)

## Knowledge

### Primary Texts & Books
- [Book: _Designing Data-Intensive Applications_ — Martin Kleppmann](https://dataintensive.net/)
  The gold standard for distributed data systems. Use for: replication, read-your-writes, sharding, transactions & lost updates, storage engines (LSM vs B-Tree), and consensus.
- [Book: _Database Internals_ — Alex Petrov](https://www.databass.dev/)
  Deep mechanical sympathy of storage engines and distributed consensus. Use for: B+ Trees, LSM compaction, Raft, Paxos, and distributed transactions.
- [Book: _Patterns of Distributed Systems_ — Unmesh Joshi](https://martinfowler.com/articles/patterns-of-distributed-systems/)
  Catalog of recurring distributed primitives. Use for: Write-Ahead Log, Lease, Generation Clock / Fencing Token, Hybrid Clock, and Replicated Log.
- [Book: _System Design Interview Vol. 1 & 2_ — Alex Xu](https://bytebytego.com/)
  Structured 45-minute walkthroughs. Use for: interview pacing, URL shortener, notification system, chat, news feed, and payment/reservation case studies.
- [Book: _Google Site Reliability Engineering (SRE) Book & Workbook_](https://sre.google/sre-book/service-level-objectives/)
  Primary source for SLIs, SLOs, error budgets, and multi-window burn-rate alerting. Use for: module 0027 and PulseOrder M8.

### Part 1 Foundations (Kotlin + Spring Boot, Java 21/25 LTS, Postgres 18, Valkey)
- [Tutorial: Building web applications with Spring Boot and Kotlin — spring.io](https://spring.io/guides/tutorials/spring-boot-kotlin) & [Spring Initializr](https://start.spring.io/)
  Official Kotlin-first Spring Boot walkthrough and project generator. Use for: Phase 0 endpoints, repositories, configuration, and testing.
- [Spec: RFC 9110 — HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110), [RFC 9114 — HTTP/3](https://www.rfc-editor.org/rfc/rfc9114), & [High Performance Browser Networking — Ilya Grigorik](https://hpbn.co/)
  Authoritative specs on HTTP status codes, idempotency, TCP/TLS 1.3 round trips, and QUIC/HTTP/3 connection migration. Use for: modules 0019 and 0020.
- [Docs: Flyway Migrations](https://documentation.red-gate.com/fd/migrations-271585107.html), [PostgreSQL 18 Documentation (Transactions, Full-Text Search, Streaming Replication)](https://www.postgresql.org/docs/current/) & [Use The Index, Luke! — Markus Winand](https://use-the-index-luke.com/)
  Primary sources for immutable schema evolution, Read Committed vs Serializable concurrency, `uuidv7()`, B+ Tree composite indexes, GIN inverted indexes, and WAL replication. Use for: modules 0021, 0022, 0010, 0028, 0031.
- [Cheat Sheet: OWASP Password Storage](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html), [RFC 9700 — OAuth 2.0 Security BCP](https://www.rfc-editor.org/rfc/rfc9700), & [W3C WebAuthn / Passkeys](https://www.w3.org/TR/webauthn-3/)
  Standards for Argon2id/bcrypt hashing, PKCE on Android (RFC 8252), refresh token rotation, and Passkey authentication. Use for: module 0023.
- [Docs: Spring Boot Externalized Configuration & Actuator Probes](https://docs.spring.io/spring-boot/reference/) & [The Twelve-Factor App](https://12factor.net/)
  Canonical references for relaxed env-var binding, container liveness/readiness probes, Virtual Threads (`spring.threads.virtual.enabled`), and OpenTelemetry tracing. Use for: modules 0024, 0012, 0027.
- [Spec: WHATWG Server-Sent Events](https://html.spec.whatwg.org/multipage/server-sent-events.html), [FCM Architectural Overview](https://firebase.google.com/docs/cloud-messaging/concept-options), & [Valkey Documentation](https://valkey.io/docs/)
  Primary references for `text/event-stream`, `Last-Event-ID` replay, mobile push delivery, and Valkey/Redis caching, Lua scripts, and Pub/Sub. Use for: modules 0001, 0009, 0025.
- [Roadmap: roadmap.sh System Design](https://roadmap.sh/system-design) & [The System Design Primer — Donne Martin](https://github.com/donnemartin/system-design-primer)
  Coverage checklist only (not a learning order). Audited in LR-0005.

### Part 2 Senior Internals, Ledgers, Search & 2027 AI Systems
- [Blog: _Stripe Engineering_ (Idempotency, Rate Limiters, Online Migrations, Ledger)](https://stripe.com/blog/engineering) & [Books: Immutable Double-Entry Accounting — Square Engineering](https://developer.squareup.com/blog/books-an-immutable-double-entry-accounting-database-service/)
  Best-in-class production fintech designs for idempotency keys, Expand-Contract migrations, and double-entry financial ledgers. Use for: modules 0001, 0008, 0016, 0030, and NexusPulse S1/S3.
- [Pattern: Saga & Transactional Outbox — Chris Richardson](https://microservices.io/patterns/data/saga.html), [Debezium Architecture](https://debezium.io/documentation/reference/stable/architecture.html), & [Temporal Execution Model](https://docs.temporal.io/concepts/what-is-temporal)
  Canonical references for choreography vs orchestration Sagas, WAL CDC log tailing, and durable workflow timers. Use for: modules 0011, 0017, 0030.
- [Docs: Apache Kafka 4.0+ KRaft Architecture](https://kafka.apache.org/documentation/#kraft) & [Confluent: Exactly-Once Semantics](https://www.confluent.io/blog/exactly-once-semantics-are-possible-heres-how-apache-kafka-does-it/)
  Zero-copy `sendfile` DMA, partition ordering, idempotent producers, and ZooKeeper-free KRaft metadata consensus. Use for: module 0005 and NexusPulse S2.
- [Papers: _Amazon Dynamo_ (2007)](https://www.allthingsdistributed.com/files/amazon-dynamo-sosp2007.pdf), [_Raft_ — Ongaro & Ousterhout](https://raft.github.io/raft.pdf), [_Google Spanner_ (OSDI 2012)](https://research.google/pubs/pub39966/), & [_CRDTs_ — Shapiro et al.](https://hal.inria.fr/inria-00555588/document)
  Landmark papers for consistent hashing, quorum consensus, TrueTime bounded clock uncertainty, and active-active conflict-free convergence. Use for: modules 0003, 0004, 0006, 0007.
- [Papers: _Facebook Haystack_ (OSDI 2010)](https://www.usenix.org/conference/osdi10/finding-needle-haystack-facebooks-photo-storage), [_Facebook f4_ (OSDI 2014)](https://www.usenix.org/conference/osdi14/technical-sessions/presentation/muralidhar), & [_Introduction to Information Retrieval_ — Manning, Raghavan & Schütze](https://nlp.stanford.edu/IR-book/)
  Foundational references for object storage, Reed-Solomon erasure coding, inverted indexes, and BM25 ranking. Use for: modules 0018 and 0031.
- [Docs: Anthropic Context & Tool Use Guides](https://docs.anthropic.com/), [pgvector / HNSW Indexing](https://github.com/pgvector/pgvector), & [vLLM PagedAttention Paper (SOSP 2023)](https://arxiv.org/abs/2309.06180)
  Production references for 2027 RAG ingestion/retrieval pipelines, hybrid BM25 + HNSW search with ACL pre-filtering, KV-cache continuous batching, token-budget rate limiting, and idempotent agent tool execution. Use for: module 0032.

## Wisdom (Communities)

- [Reddit: r/ExperiencedDevs](https://reddit.com/r/ExperiencedDevs)
  High-signal discussions among mid, senior, and staff engineers. Use for: interview post-mortems, leveling calibration, and trade-off debates.
- [Lobste.rs](https://lobste.rs) & [Hacker News](https://news.ycombinator.com)
  Systems engineering post-mortems and modern infrastructure discussions. Use for: real-world outage analyses and 2027 stack shifts.
- [System Design Community Discord](https://discord.gg/systemdesign)
  Peer mock interview community. Use for: live 45-minute L3/L4 and L5+ mock rounds outside this workspace.
