# Go Cloud Engineering Resources (2027)

## Knowledge

### Go Language, Idioms & Toolchain (`roadmap.sh/golang` + Modern Go 1.23–1.27)
- [A Tour of Go](https://go.dev/tour/) & [Effective Go](https://go.dev/doc/effective_go)
  Official interactive language tour and idiomatic style guide. Use for: bridging Kotlin/Java syntax into Go zero values, slices, interfaces, and error values.
- [The Go Programming Language Specification](https://go.dev/ref/spec)
  Definitive grammar and semantics specification (slice capacity rules, channel axioms, evaluation order). Use for: resolving edge-case language questions.
- [Official Go Release Notes (1.23–1.27)](https://go.dev/doc/devel/release)
  Authoritative changelog for `iter.Seq` (1.23), Swiss Tables & `weak.Pointer` (1.24), container-aware `GOMAXPROCS` & `testing/synctest` (1.25), `new(expr)` & `errors.AsType` (1.26), and generic methods (1.27).
- [Go Diagnostics, Testing & Race Detector Guide](https://go.dev/doc/diagnostics)
  Official guide to `testing`, `-race`, `pprof`, execution traces (`go tool trace`), and memory profiling. Use for: correctness verification and hot-path profiling.
- [Testing Concurrent Code with testing/synctest — Go Blog](https://go.dev/blog/testing-time)
  Guide to virtualized-time concurrency testing bubbles in Go 1.25+. Use for: writing deterministic tests for timeouts, backoff, and goroutine lifecycles.
- [Routing Enhancements for Go 1.22 net/http — Go Blog](https://go.dev/blog/routing-enhancements)
  Official guide to method/path routing and `r.PathValue` in standard library `net/http`. Use for: building HTTP microservices without heavy frameworks.
- [100 Go Mistakes and How to Avoid Them — Teiva Harsanyi (Manning)](https://www.manning.com/books/100-go-mistakes-and-how-to-avoid-them)
  Catalog of subtle Go bugs (slice aliasing, loop closures, context leaks, false sharing). Use for: defensive code reviews.

- [Learn Go with Tests — Chris James](https://quii.gitbook.io/learn-go-with-tests)
  Free book that teaches Go test-first. Use for: extra practice during Module 00.
- [Go Style Guide — Google](https://google.github.io/styleguide/go/) & [Code Review Comments](https://go.dev/wiki/CodeReviewComments)
  What reviewers will ask you to change. Use for: reviewing your own capstone code.

### Go Internals & Performance
- [The Go Memory Model](https://go.dev/ref/mem)
  Formal specification of happens-before edges, channels, mutexes, and `sync/atomic`. Use for: verifying lock-free and concurrent algorithms.
- [Faster Go Maps with Swiss Tables — Michael Pratt (Go Blog)](https://go.dev/blog/swisstable)
  Official deep dive into Go 1.24's 8-slot control-byte hash map implementation. Use for: understanding map memory and probe efficiency.
- [Profile-Guided Optimization (PGO) User Guide — Go.dev](https://go.dev/doc/pgo)
  Official guide to feeding production CPU profiles (`default.pgo`) into `go build`. Use for: devirtualization and cross-package inlining in CI/CD.
- [A Guide to the Go Garbage Collector](https://go.dev/doc/gc-guide)
  Official explanation of `GOGC`, `GOMEMLIMIT` and their limits. Use for: Lesson 0016 and memory incidents.
- [Ardan Labs: Ultimate Go Series — William Kennedy](https://www.ardanlabs.com/blog/)
  Deep breakdowns of escape analysis, value vs. pointer semantics, and GC pacing. Use for: mechanical sympathy.

### Cloud-Native Systems, SQL & Distributed Architecture
- [Cloud Native Go — Matthew Titmus (O'Reilly)](https://www.oreilly.com/library/view/cloud-native-go/9781492076322/)
  Blueprints for circuit breakers, rate limiters, retries, and graceful degradation in Go. Use for: Module 05. Get the newest edition.
- [Designing Data-Intensive Applications — Martin Kleppmann (O'Reilly)](https://dataintensive.net/)
  Gold standard for consistency, replication, transactional outbox, and distributed consensus. Use for: Modules 02 and 05. Get the newest edition.
- [sqlc Documentation](https://docs.sqlc.dev/) & [pgx PostgreSQL Driver](https://pkg.go.dev/github.com/jackc/pgx/v5)
  Type-safe SQL code generation and high-performance PostgreSQL pooling in Go. Use for: replacing mobile Room/ORM mental models with production Go SQL.
- [ConnectRPC Go Documentation](https://connectrpc.com/docs/go/getting-started/)
  Modern Protobuf RPC over `net/http` supporting gRPC, gRPC-Web, and HTTP/JSON simultaneously. Use for: Lesson 0003.
- [Structured Logging with slog — Jonathan Amsterdam (Go Blog)](https://go.dev/blog/slog)
  Official guide to `log/slog`, `slog.LevelVar`, `ReplaceAttr`, and allocation-free `LogAttrs`. Use for: production observability.
- [OpenTelemetry Go SDK](https://opentelemetry.io/docs/languages/go/) & [Kubernetes: Pod Lifecycle](https://kubernetes.io/docs/concepts/workloads/pods/pod-lifecycle/)
  Tracing, probes and shutdown order. Use for: Module 03.
- [Testcontainers for Go](https://golang.testcontainers.org/), [golangci-lint](https://golangci-lint.run/) & [govulncheck](https://go.dev/doc/tutorial/govulncheck)
  Integration tests, linting and vulnerability checks. Use for: Lessons 0007 and 0012.
- [Terraform: Get Started with AWS](https://developer.hashicorp.com/terraform/tutorials/aws-get-started)
  Official hands-on tutorial. Use for: Lesson 0015.
- [AWS SDK for Go v2 Developer Guide](https://docs.aws.amazon.com/sdk-for-go/v2/developer-guide/) & [Amazon SQS Developer Guide](https://docs.aws.amazon.com/AWSSimpleQueueService/latest/SQSDeveloperGuide/)
  Credentials, S3 and queues. Use for: Lesson 0015-1.
- [Google SRE Books](https://sre.google/books/)
  Free. SLOs, overload, incident reviews. Use for: Lessons 0014, 0022 and 0031.
- [The Kubebuilder Book](https://book.kubebuilder.io/)
  Building Kubernetes controllers in Go. Use for: Lesson 0026.
- [Model Context Protocol](https://modelcontextprotocol.io/)
  Specification and SDKs, including Go. Use for: Lesson 0030.
- [Go Developer Survey 2025](https://go.dev/blog/survey2025)
  What Go developers build and where they deploy. Used to choose AWS as the cloud for this course.
- [roadmap.sh Go Developer Roadmap](https://roadmap.sh/golang)
  Ecosystem topic reference used to audit and align this workspace's Go fundamentals, tooling, and backend coverage.

## Wisdom (Communities)
- [Gophers Slack](https://gophers.slack.com/) (`#newbies`, `#performance`, `#cloud`, `#testing`)
- [Exercism Go Track](https://exercism.org/tracks/go)
  Small exercises with free human mentoring. A good first community.
- [r/golang](https://www.reddit.com/r/golang) & [Go Forum](https://forum.golangbridge.org/)
- [CNCF Slack](https://cloud-native.slack.com/) (`#kubernetes-dev`, `#opentelemetry`)
