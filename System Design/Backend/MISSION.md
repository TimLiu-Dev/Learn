# Mission: Backend System Design — Junior Android Dev → Senior (2027)

## Why
I'm a junior Android developer starting backend from scratch. In 2027 I want to (1) pass junior-to-mid (L3/L4) backend system design interviews, then (2) pass senior (L5+) backend system design interviews — turning my client-side experience into end-to-end backend credibility.

## Success looks like
**Part 1 — Junior-to-Mid (L3/L4 · Modules 01–23)**
- Build, containerize, and deploy a Kotlin + Spring Boot + Postgres + Valkey/Redis service I can explain line by line.
- Ship the Part 1 mid-level capstone (**PulseOrder**: mobile order-ahead backend + Android client, `reference/0004-capstone-part1-pulseorder-spec.html`, Milestones M1–M8).
- Run a 45-minute design round for classic L3/L4 problems (URL shortener, notification system, real-time chat, news feed, flash sale): requirements → estimation → API → data model → high-level design → bottlenecks & trade-offs.
- Defend the fundamentals: HTTP/2 & HTTP/3, SQL & B+ Tree indexes, transactions & isolation, Valkey/Redis caching & stampedes, queues & Kafka/KRaft, load balancing, single-leader replication & read-your-writes, sharding & consistent hashing, rate limiting, idempotency, OAuth 2.1/JWT/Passkeys, real-time SSE/WebSockets/FCM, object storage/CDN, and OpenTelemetry observability & SLOs.

**Part 2 — Senior (L5+ · Modules 24–32)**
- Lead with trade-offs and failure modes: Sagas & double-entry ledgers, zero-downtime Expand-Contract migrations, full-text search & inverted indexes, C10M stateful gateways, LSM vs B-Tree storage internals, Raft/Paxos consensus, 2PC vs Spanner TrueTime, multi-region active-active CRDTs, and 2027 GenAI/RAG & agentic backend architectures.
- Upgrade PulseOrder into the Part 2 senior capstone (**NexusPulse**: distributed double-entry payment & event ledger mesh, `reference/0002-capstone-nexus-pulse-spec.html`, Milestones S1–S5) as a resume showcase.

## Constraints
- Primary stack: **Kotlin + Spring Boot** (Java 21/25 LTS + Virtual Threads). **Java + Spring Boot on the side** (collapsed equivalents) since most Spring docs and job posts use Java.
- Every lesson: runnable in-browser JS sandbox with automated tests, equal-word-count quizzes with varied answer positions and rationales, primary-source citations, Kotlin/Java code or capstone wiring, and a teacher prompt.
- Part 1 before Part 2. Senior internals wait until Part 1 and PulseOrder are solid.

## Out of scope
- Frontend web UI / CSS frameworks.
- Pure ML model pre-training / GPU kernel writing (focus on backend RAG/inference/agent system design, not training math).
- Niche Azure-specific cloud pattern names (Geodes, Deployment Stamps, Sequential Convoy, etc.) — recognize names only.
