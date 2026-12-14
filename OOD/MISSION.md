# Mission: Senior, Staff & Principal Object-Oriented & Low-Level Design (2027)

## Why
Master Senior, Staff, and Principal-level Object-Oriented Design (OOD) and Low-Level Design (LLD) to decisively pass 45-minute live architecture and AI-assisted refactoring interviews at Mid-Tech (Stripe, Datadog, Shopify, Airbnb, DoorDash, Figma) and Big-Tech (Meta, Google, Uber, Netflix, Apple, Amazon) in 2027, securing an L5/L6+ offer.

## Success looks like
- Drive any 45-minute OOD/LLD round from ambiguous prompt (or flawed AI-generated starter code) using a disciplined 5-phase pacing framework without interviewer hand-holding.
- Model Rich Domain Entities and immutable Value Objects (`Money`, typed IDs) with strict invariant guards, defensive copying, and zero primitive obsession.
- Compose extensible systems using Strategy Registries, Composite/Specification trees (Unix `find` search), Command undo/redo stacks, and guarded Finite State Machines (`sealed interface`).
- Write concurrency-safe in-memory domain logic defending against check-then-act races, self-transfer bugs, and circular-wait deadlocks via Read-Write locks, lock ordering, atomic CAS, and bounded TTL leases.
- Implement flagship interview engines cleanly from a blank whiteboard under a 45-minute clock: O(1) Parking Garage, LOOK/SCAN Elevator Dispatcher, Expiring Seat/Inventory Holds, O(1) LRU+TTL Cache, Multi-Tenant Token Bucket Rate Limiter, Interceptor Pipeline + Single-Probe Circuit Breaker, Geospatial Ride Matcher, and Priority Delayed Job Scheduler.
- Bridge in-memory OOD cleanly to distributed boundaries via Aggregate Roots, optimistic version stamping, idempotent request locking, Transactional Outbox staging, and orchestrated Saga compensations in the **NexusFlow** capstone engine.

## Constraints
- Tightly scoped, self-contained HTML lessons (`lessons/0001-*.html` – `0015-*.html`) built on shared `./assets/` components with 100% client-side execution and zero build-tool friction.
- Language strategy: Instant automated test feedback in modern JavaScript (`#private` fields), paired in every lesson with **Kotlin 2.3 (Primary)**, **Python 3.14 (Secondary)**, and **Java 25 LTS (Secondary)** architectural implementations.
- Storage-strength pedagogy (`/teach`): Guided scaffold + Blank Whiteboard 45-minute mock mode, interleaved mock interview labs (`0008`, `0014`), and diagnostic quizzes with randomized `A`–`D` answers and uniform word counts (zero formatting tells).

## Out of scope
- Cluster-level infrastructure administration (DNS, CDN routing, Kafka broker internals, Raft consensus, database replication topologies) covered in the separate Backend System Design workspace, except where distributed realities dictate in-memory object seams (Aggregate Roots, Outbox, Idempotency, Sagas).
- Pure LeetCode dynamic-programming or graph-theory puzzles unrelated to production object modeling.
- Front-end UI framework styling tutorials.
