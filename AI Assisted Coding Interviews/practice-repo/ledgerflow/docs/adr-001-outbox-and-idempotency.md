# ADR 0001: Transactional Outbox & Atomic Idempotency Keys

## Status
Accepted (Baseline for `LedgerFlow`)

## Context
Financial transfers must guarantee **zero double-charges** under client/mobile retries and **at-least-once webhook delivery** even when downstream endpoints time out or message brokers crash right after commit.

## Decision
1. Represent all money in **integer minor units (`long amountCents`)** with immutable double-entry ledger entries (`∑deltaCents === 0`).
2. Enforce **tenant-scoped idempotency** via a unique DB constraint on `(tenant_id, idempotency_key)` storing a payload hash so conflicting key reuse fails loudly with `409 Conflict`.
3. Write webhook events to an **`outbox_events`** table inside the **same `@Transactional` boundary** as the debit/credit rows, then publish asynchronously with bounded HTTP timeouts, exponential backoff + jitter, and a dead-letter queue (DLQ).

## Alternatives Rejected
- **Calling HTTP webhook inside `@Transactional`:** Ties up DB connections during slow merchant responses and risks phantom webhooks on rollback.
- **In-memory `Map` idempotency:** Fails across multiple Spring Boot replicas and disappears on pod restart.
