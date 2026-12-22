# Spring Boot (Java 25 LTS & Kotlin 2.5) Official Resources

## Primary Documentation (2027 Stack Baseline)

- [Spring Boot 4 Official Reference Documentation](https://docs.spring.io/spring-boot/reference/)
  Authoritative source for Spring Boot 4.2 starters (`spring-boot-starter-webmvc`, `spring-boot-starter-opentelemetry`, `spring-boot-docker-compose`), structured logging, CDS/AOT packaging, and Actuator probes.
- [Spring Framework 7 Core & WebMvc Reference](https://docs.spring.io/spring-framework/reference/)
  Authoritative reference for IoC/DI, JSpecify `@NullMarked` nullability contracts, native API versioning (`ApiVersionConfigurer`), `@ImportHttpServices`, `@EnableResilientMethods`, and `RestTestClient`.
- [Spring Security 7 Reference](https://docs.spring.io/spring-security/reference/)
  Authoritative guide for `SecurityFilterChain`, OAuth2 Resource Servers, PKCE, native WebAuthn Passkeys (`http.webAuthn(...)`), mTLS, `@PreAuthorize` method security, and `Argon2PasswordEncoder`.
- [OpenJDK JDK 25 LTS Documentation](https://openjdk.org/projects/jdk/25/)
  Official specifications for Virtual Threads monitor unmounting (JEP 491), `ScopedValue` (JEP 506), Compact Object Headers (JEP 519), Project Leyden AOT Cache, and Generational ZGC.
- [High-Performance Java Persistence — Vlad Mihalcea](https://vladmihalcea.com/)
  Industry gold standard for Hibernate ORM, PostgreSQL MVCC/locking, N+1 prevention, and HikariCP sizing.
- [Official Kotlin 2.5 & Spring Documentation](https://kotlinlang.org/docs/jvm-spring-boot-restful.html)
  Authoritative guide on Kotlin 2.5 (Dec 2026; Spring Boot 4.2 baseline 2.2+) with compiler plugins (`plugin.spring`, `plugin.jpa`), Context Parameters, `kotlin.uuid.Uuid`, JSpecify null-safety, and Coroutines.
- [Temporal Java SDK & Spring Boot Integration Guide](https://docs.temporal.io/develop/java)
  Official documentation for deterministic durable execution (`@WorkflowInterface`, `@ActivityInterface`, `@SignalMethod`, Saga compensation, and `TestWorkflowEnvironment` time-skipping tests).
- [Testcontainers Official Guides](https://testcontainers.com/guides/)
  Modern standard for integration testing against real disposable PostgreSQL 19/17, Valkey 9.2/Redis, Kafka 4.4, and LocalStack containers via `@ServiceConnection`.
- [PostgreSQL 19 Release Notes](https://www.postgresql.org/docs/19/release-19.html)
  Official reference for `REPACK (CONCURRENTLY)`, `EXPLAIN (ANALYZE, IO)`, `WAIT FOR LSN`, parallel index autovacuum, auto-scaling I/O workers, and `pg_plan_advice`.
- [Valkey Documentation](https://valkey.io/)
  BSD-3 Redis-compatible cache & data store (`9.2.2` latest major; default on AWS ElastiCache & Google Memorystore).
- [pgvector Releases (`1.0.0`)](https://github.com/pgvector/pgvector/releases)
  Official `pgvector 1.0.0` notes covering default `strict_order` HNSW iterative scans, `hnsw.max_scan_tuples`, PG 15+ requirement, and distance-filter materialized CTE workaround.
- [Kubernetes Gateway API Documentation (`v1.5`)](https://gateway-api.sigs.k8s.io/)
  Standard replacement for archived `ingress-nginx` (Mar 24, 2026): `GatewayClass`, `Gateway`, `HTTPRoute`, `GRPCRoute`, `TLSRoute`, `ListenerSet`, and `ReferenceGrant`.
- [Model Context Protocol (MCP) Specification (`2026-07-28`)](https://modelcontextprotocol.io/specification/)
  Stateless Streamable HTTP protocol (`server/discover`, `subscriptions/listen`, `_meta`, `Mcp-Method`/`Mcp-Name`; next target Mar 30, 2027).
- [OWASP Top 10:2025 & LLM Top 10 (2026)](https://owasp.org/Top10/)
  Authoritative baseline for `A03:2025 – Software Supply Chain Failures` alongside API Security Top 10:2023 and the August 2026 LLM Top 10 (`LLM01`, `LLM02`, `LLM03`, `LLM06`).
- [NIST IR 8547 (Final, Oct 2026)](https://csrc.nist.gov/pubs/ir/8547/final)
  Post-quantum cryptography transition timeline (quantum-vulnerable public-key algorithms deprecated after 2030, disallowed after 2035; FIPS 203/204/205).
- [Use The Index, Luke! — Markus Winand](https://use-the-index-luke.com/)
  Benchmark reference for PostgreSQL B-Tree indexes, `EXPLAIN (ANALYZE, BUFFERS)`, and keyset pagination (`SEEK` method).
- [RFC 9457: Problem Details for HTTP APIs](https://www.rfc-editor.org/rfc/rfc9457.html)
  IETF standard HTTP error envelope natively supported via Spring's `ProblemDetail`.
- [Spring AI 2.1.1 Reference Documentation](https://docs.spring.io/spring-ai/reference/)
  Official reference for `ChatClient`, Structured Output, `pgvector 1.0.0` RAG Advisors, `@Tool`, Bedrock Guardrails, and stateless Streamable-HTTP MCP servers (`2026-07-28`).

## Practitioner Communities

- [Spring Boot Discussions & Release Notes](https://github.com/spring-projects/spring-boot/wiki)
  Official Spring Boot 4.x migration guides, release notes, and engineering discussions.
- [r/java](https://www.reddit.com/r/java/)
  High-signal discussions on JDK 25 LTS, Project Loom, Project Leyden, JSpecify, and JVM profiling.
- [r/springboot](https://www.reddit.com/r/springboot/)
  Practitioner community for Spring Boot architecture, testing, and production troubleshooting.
- [Kotlinlang Public Slack (#spring channel)](https://slack.kotlinlang.org/)
  Active community for idiomatic Kotlin + Spring Boot 4 patterns.
