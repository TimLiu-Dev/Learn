# Dec 2026 / 2027 Roadmap Sync & Cross-Track Scope

**Date:** 2026-12-20  
**Status:** active

The learner maintains separate study tracks for **Go**, **Cloud**, and **Systems (C / C++ / Rust)**, so this Spring Boot workspace stays focused on the 80/20 backend-facing surface (Java 25 LTS / Kotlin 2.2+ + Spring Boot 4.2.1) with an evolving flagship system (`Project 1` → `Project 2` → `Milestone 3`) rather than disconnected toy projects. All trimmed, polyglot, deferred, and specialist items are preserved without deletion in `BACKEND-ROADMAP-2027.md` Section 7 (*Optional & Accessories Shelf*).

## Implications
- Updated workspace baseline docs (`MISSION.md`, `NOTES.md`, `RESOURCES.md`), `index.html`, all 6 affected `reference/*.html` pages, and 22 targeted HTML lessons (`0005`, `0019`, `0027`, `0030`, `0036`, `0037`, `0042`, `0047`, `0056`, `0058`, `0059`, `0065`, `0071`, `0072`, `0073`, `0075`, `0077`, `0078`, `0080`, `0082`, `0087`, `0088`) to Dec 2026 / 2027 targets: **PostgreSQL 19** (PG 18/17 callouts), **`pgvector 1.0.0`**, **Valkey 9.2.2** (`8.0.14` / Redis 8 compatible), **Kafka 4.4.0** (KRaft, share-group DLQs), **Gateway API v1.5** (`ingress-nginx` archived Mar 24, 2026), **OpenTelemetry** (CNCF Graduated May 2026), **OpenTofu 1.13.11**, **Spring AI 2.1.1**, **MCP `2026-07-28`** (`server/discover` + `subscriptions/listen`), **OWASP Top 10:2025 (`A03`)**, **OWASP LLM Top 10 (Aug 2026)**, **NIST IR 8547 (Oct 2026: 2030/2035 PQC timeline)**, retry budgets, Linux `df -i`/`lsof`/`systemd`/`strace`/`tcpdump`/eBPF literacy, and dark launches/batched backfills/stateful rollbacks.
- Broadened Lesson `0005`'s Compose lab validator to accept both `postgres:16–19` and `valkey/valkey:8–9` / `redis:7–8`.
