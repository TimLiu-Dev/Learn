# CloudScale Ledger

A double-entry ledger service in Go: it moves money between accounts, rejects duplicate requests and publishes an event for each transfer. This is the **starter**: it keeps everything in memory, and the course milestones replace each stand-in with the real thing.

Open `index.html` for the exercise, résumé lines and interview questions.

## What is real today

| Part | Status |
| --- | --- |
| Double-entry validation, including integer overflow | Real, tested |
| Idempotency keys (a repeated request returns 409) | Real, but forgotten on restart |
| Account balances | In-memory map behind one lock. **No database yet** |
| Outbox publisher with retries and jitter | Real retry logic over an in-memory slice |
| Saving the ledger change and its event together | **Not atomic yet.** A crash between the two loses the event |
| Kafka / Redpanda | Simulated by a function that logs the event |
| Graceful shutdown, health and readiness probes | Real, tested by hand |
| Metrics | Three counters written as text. No tracing |
| Dockerfile and Kubernetes manifest | Written, never deployed |
| Authentication and TLS | Missing |

## Run it

```bash
cd capstone
go vet ./...
go test -race ./...
go run ./cmd/server
```

In another terminal:

```bash
curl -i localhost:8080/v1/ledger/transfer -d '{"idempotency_key":"t1","from_account_id":1001,"to_account_id":1002,"amount_cents":500}'
curl localhost:9090/metrics
```

## Milestones

| # | Build | Lessons | Proof |
| --- | --- | --- | --- |
| 1 | **Real PostgreSQL.** Accounts, entries and idempotency keys live in tables created by migrations. Rows are locked in ID order. | 0006 | Restart the service: balances survive. 50 concurrent A→B and B→A transfers finish with no deadlock. |
| 2 | **Real transactional outbox.** The event row is inserted in the same transaction as the ledger entries. Workers claim rows with `FOR UPDATE SKIP LOCKED`. | 0006, 0023 | Kill the process right after commit. The event is still published after restart. |
| 3 | **Integration tests and login.** Tests run against a throwaway PostgreSQL container. Every request needs a valid token and can only touch its own accounts. | 0007, 0010 | A test proves that user A gets a 404 for the account of user B. |
| 4 | **Pipeline and image.** Lint, `-race` tests, `govulncheck` and image publishing on every push. | 0011, 0012 | A pull request with a failing test cannot be merged. |
| 5 | **Deploy and observe.** Kubernetes first on your laptop, then AWS through Terraform. Traces and one alert based on an SLO. | 0013 to 0015-1 | Roll out a new version during a load test with zero failed requests. Then destroy it all with one command. |
| 6 | **Real event broker.** Publish to Redpanda and write a consumer that ignores duplicates. | 0023, 0024 | Kill the publisher and the consumer at random. Totals still match. |
| 7 | **Load and profile.** Find the first bottleneck with `pprof` and fix it. Compare builds with and without PGO. | 0020, 0027 | A before-and-after table with your own numbers and the machine they came from. |
| 8 | **Lead it.** A small controller that manages the service, a design document and a blameless incident review. | 0026, 0031 | Someone else reads the document and challenges one decision. |

## Benchmarks

```bash
go test -bench=. -benchmem ./benchmark/
```

One run on an Apple M5 Max with Go 1.27.2. These measure in-memory function calls, not requests per second:

```text
BenchmarkValidateDoubleEntry-18        2.4 ns/op    0 B/op   0 allocs/op
BenchmarkLedgerExecution-18          107.9 ns/op   80 B/op   0 allocs/op
BenchmarkParallelLedgerExecution-18  154.1 ns/op    0 B/op   0 allocs/op
```

The parallel run is slower per operation because every transfer waits for the same lock.
