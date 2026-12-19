# Integration TODO (from builder reports)

## B11 (L41 L43 L57) DONE
- Sheets: system-design.html — fencing tokens + leases; load shedding 503 + Retry-After; CDN purge + cache key; LWW vs version vectors vs CRDTs for offline sync.
- Glossary: fencing token, lease, load shedding, purge, cache key, CRDT, offline-first.
- Manifest re-run (l57/cq/StringToken.kt).
- L41 uncited: "version/content hash in file names" common practice — add a cite (e.g. web.dev / MDN caching) at review.
- Times: L57 ~185–200; L43 ~155–170; L41 unchanged.
- Roadmap L57 parts: add "Fencing tokens: leases that can't corrupt storage"; final now "run the simulator, write the safety argument, break isUpToDate".
- Leftover Gradle daemons (28255, 28536) — kill at end. 59709 is foreign (8765), leave.

## B3 (L16 L18 L19 L20 L21) DONE
- Sheets data-structures-and-algorithms.html: Θ/Ω vs cases; comparison-sort lower bound; counting sort O(n+k); rotation + AVL/RB invariants; three-colour DFS; SequencedCollection.
- Glossary: Big-Θ, Big-Ω, decision tree, counting sort, radix sort, rotation, AVL/red-black invariant, hash flooding, sequenced collection.
- Unfetched CLRS facts (≤2 rotations per RB insert; white/gray/black DFS) — verify at review.
- Times: L16 165–180, L18 165–180, L19 155–170, L20 160–175, L21 170–185.
- Roadmap parts: L16 +Θ/Ω; L18 +lower bound, counting sort; L20 +how balancing works; L21 +cycle detection, sequenced collections.
- Manifest re-run: cq Cases.java, Rotate4.kt, Diamond.kt + new pairs.

## B4 (L50 L51 L52) DONE
- Sheets: DSA — prefix sums + count map; runtime-and-os — CALL/RET/SP, BL/LR x30, interrupts, user/kernel mode, trap table, syscalls, preemption.
- Glossary: prefix sum, rolling hash, stack pointer, return address, link register, interrupt, trap, system call, preemption, calling convention.
- L52 diff NOT run (backup wiped) → review must read L52 carefully end to end. Arm site 403: used AAPCS64.
- Times: L50 175–190, L51 150–165, L52 180–195.
- Roadmap: L50 +prefix sums (+optional Rabin–Karp); L51 TM sim + subset construction optional; L52 new part "Calls, the stack and interrupts".
- Manifest: PrefixRange (java cq), StackOrder.kt.

## B2 (L10–L14) DONE
- Glossary: flaky test, JDWP, definitely non-nullable type.
- Sheets: errors-testing-debugging — Clock.fixed, -agentlib:jdwp…127.0.0.1:5005, --debug-jvm, log-or-rethrow; generics-and-functions — T & Any, UncheckedIOException.
- Unverified: Effective Java item numbers 69, 73 (pre-existing).
- Stray file lessons/_qa_0016-big-o-and-dynamic-arrays.html — delete at integration (chrome_qa leftover).
- Times: L10 145–160, L11 150–165, L12 160–175, L13 145–160, L14 170–185.
- Roadmap parts: L10 log-or-rethrow; L11 flaky tests; L12 attach debugger; L14 checked exceptions in lambdas.
- Manifest: LogCount.kt, Decimal.kt, Unwrap.java.

## B1 (L1 L2 L5–L9) DONE
- Sheets: classes-and-types — rename "Value classes" → "Data carriers", add value class row, Comparable consistent with equals, nested vs inner; kotlin-java-basics — mark Normalize/Graphemes rows deep dive, add divide(x,2,HALF_EVEN), NaN/-0.0; cli-git-cheatsheet — restore, restore --staged, commit --amend, gh repo create --private --push.
- Roadmap L2 parts: Unicode part two now optional; add dividing money. L1 + undo & private remote. L5 + NaN. L6 + nested vs inner. L7 + value classes, Comparable.
- Glossary: grapheme cluster, inline value class, consistent with equals, inner class.
- L7 and L1 diff NOT run (backup wiped) → review read carefully. L7 Part 1 = 61 min (long part; reviewer judge).
- Times: L1 135–150, L2 160–175, L5 125–140, L6 160–175, L7 155–170.

## B10 (L37–L40) DONE
- Sheet design-and-clean-code.html: remove IntelliJ shortcuts line (~line 36); add seams/sprout/wrap, tech-debt quadrant, strangler fig, ports & adapters, State/Command/Template Method/Null Object, AI never-delegate list; cli-git: SemVer recap points to L25.
- Glossary: seam, sprout/wrap method, technical debt, strangler fig, ports and adapters, State/Command/Template Method/Null Object, slopsquatting.
- L39 MVI sentence uncited — reviewer check.
- L39 now 180–195 (Part 4 added); L40 180–195; L37 165–180; L38 160–175.
- Roadmap: L37 +seams, tech debt; L38 +ports & adapters; L39 +state machines, Command, Template Method; L40 +working with AI as a senior, SemVer recap.
- Orphan headless Chromes 50072 50198 — kill at end.

## B6 (L23 L54 L24 L25) DONE
- Sheets: runtime-and-os — Native Image vs AOT cache; container RSS budget, exit 137, MaxRAMPercentage; compact headers (JEP 519 opt-in 25, JEP 534 default 27); K2 FIR phases. L25 sheet (generics-and-functions? check which) — reflection vs KSP vs compiler plugin; configuration cache.
- Glossary: closed-world assumption, Native Image, compiler plugin, convention plugin, configuration cache, compact object headers, name resolution, type checking, FIR.
- L25 still 190–205 (> target): at review make Part 3 fat-jar or Part 2 kotlin-reflect optional.
- L26 tpl line 46 "three kinds of reader (L25)" → four — told B7.
- Oracle blog 403: GraalVM detach from inside.java.
- Times: L23 160–175, L24 160–175, L25 190–205.
- Roadmap: L23 +Native Image vs Leyden; L24 +JVM in containers; L25 +compiler plugins, config cache, licences shorter; L54 optional type checking + K2.
- Manifest: Fields.kt

## B8 (L31 L32 L33) DONE
- Sheets networks-and-web: SSE format; WebSocket handshake + Accept; polling vs SSE vs WS; REST vs gRPC vs GraphQL; webhook dedupe + signature; SSRF; deserialization; cert lifetimes 200/100/47.
- Glossary: SSE, long polling, WebSocket, over-fetching, under-fetching, SSRF, webhook.
- Times: L31 180–195, L32 180–195, L33 185–200 (unchanged; over target, check at review).
- Roadmap: L31 +Part 4 Beyond request/response; L32 +REST vs gRPC vs GraphQL, webhooks; L33 +SSRF, deserialization, webhook signatures.
- Manifest: SseSplit.kt, Varint.

## B5 (L22 L53) DONE
- Sheets: runtime-and-os — scheduling (time slice, run queue, ctx switch ~3–4 µs, load avg, EEVDF), containers (namespaces, cgroups memory.max/cpu.max, exit 137), page cache + force; shell — fork/exec, PID 1 + exec java, zombies/orphans, inodes + hard/sym links + mv -h, lsof -i/top/df/du/tail -f/less.
- Glossary: context switch, time slice, run queue, load average, preemption, namespace, cgroup, OOM killer, page cache, fsync, inode, hard link, symbolic link, zombie, orphan.
- L22 no diff (backup wiped) → reviewer read carefully.
- Times: L22 185–200, L53 185–200 (slightly over; reviewer may trim).
- Roadmap: L22 +new part "Containers are just processes", scheduling, page cache; L53 +fork/exec & PID 1, links, ops commands; .pub/SSH signing optional.
- Manifest: Percent.kt, LinkCount.java.

## B7 (L26–L29) DONE
- Sheet concurrency.html: RW lock + no-upgrade; wait/notifyAll in while loop; Fork/Join threshold + work stealing; parallel-stream rules; ScopedValue; suspendCancellableCoroutine/invokeOnCancellation; callbackFlow/awaitClose; Channel capacity/close.
- Glossary: work stealing, rendezvous channel, read-write lock, spurious wakeup.
- Manifest re-run needed: Bridge.kt, Channels.kt, CallbackFlow.kt, Ex5.kt not Playground-tested; Scoped.kt needs JDK 25 → must NOT be runnable (manifest should exclude since it fails on Java 17 — verify).
- Times: L26 155–170, L27 150–165, L28 180–195, L29 185–200.
- Roadmap: L26 +RW lock; L27 +wait/notify; L28 +Part 4 Fork/Join & parallel streams, ScopedValue; L29 +Part 5 callbacks & channels.

## B9 (L55 L34 L35 L36 L56) DONE
- Sheets: networks-and-web — JWKS/kid rotation, alg confusion, TOTP, WebAuthn/passkeys, OAuth 2.1 still draft; databases — views, keyset pagination (.scanstats numbers), upsert ON CONFLICT vs INSERT OR REPLACE, SKIP LOCKED (PostgreSQL), FTS5 + inverted index, crow's foot.
- Glossary: JWK Set, passkey, RP ID, postings list, inverted index, keyset pagination, upsert, view.
- L34 no diff (backup wiped) → reviewer.
- Times: L55 180–195, L34 155–170, L35 180–195, L36 160–175, L56 185–200.
- Roadmap: L55 +JWKS, optional passkeys & TOTP; L34 +views; L35 +keyset pagination, crow's foot; L36 +upsert, SKIP LOCKED; L56 +Part 5 full-text search.
- Manifest: KidCache.kt, Origins.java, Tokens.kt + sql cqs.

## P1 (M1 Budget CLI) DONE
- 49 checks, 5 stages; 6 seeded bugs all caught; starters fail cleanly.
- Nav: L15 next → M1; L48 prev → M1.
- Toolchain 25 triggers foojay JDK 25 download on first build — mention in L1/roadmap "How to open"/project setup (learner has JDK 26; consider toolchain 26 or note). Decide at integration: note it on each project page setup (P-builders may already). 
- PR step worded as rehearsal (L40 later).

## P4 (M4 Parallel Job Runner) DONE
- 29 checks × 3 runs green on both solutions; 7 seeded bugs caught; starters fail cleanly.
- Nav: L29 next → M4; L30 prev → M4.
- Finding: Process.destroy() on Unix closes child's pipes right after SIGTERM → use process.toHandle().destroy() to still read drain output. Add one sentence to L53 (signals part) at review.
- Glossary: backpressure, poison pill, graceful drain.

## P2 (M2 Mini Search Engine) DONE
- 68 checks, 5 stages, 9 seeded bugs caught; corpus 313 Aesop fables (PG mirror). Nav: L51 next → M2; L52 prev → M2.

## N1 (L58 Software Architecture) DONE
- Rebuild: plain build.py. 26 quizzes, 4 practices, 6 code quizzes. ~170–185 min.
- Nav: L40 next → L58; L58 next → M7.
- Glossary: dependency rule, layered architecture, ports and adapters/hexagonal, package by feature, architecture test, bounded context, ubiquitous language, anti-corruption layer, value object, entity, aggregate (root), domain event, modular monolith, microservices, microservice premium, Conway's law, inverse Conway maneuver, event bus, transactional outbox, event sourcing, CQRS, C4 model, ADR.
- Sheet design-and-clean-code.html: 8 lines proposed (dependency rule; fences internal/Gradle/arch test; bounded context + ACL; value object vs entity; aggregate rules; modular monolith first; event bus + outbox; ADR format) — in N1 report, copy from here:
  1 Dependency rule: source dependencies point at the rules (domain ← app).
  2 Fences: Kotlin internal = Gradle module · Gradle implementation · architecture test over class files.
  3 Bounded context: one word, two models (Book vs ShelfCopy), translated by an anti-corruption layer.
  4 Value object = equal by value, immutable, valid on creation · entity = equal by id.
  5 Aggregate: load/save whole, version-checked; one aggregate per transaction; reference others by id.
  6 Modular monolith first; microservices pay for team, scaling and size problems.
  7 Queued event bus delivers in publish order; save to DB + publish needs an outbox.
  8 ADR = Title · Status · Context · Decision · Consequences; reversed → superseded, never deleted.
- Unverified: "Gradle refuses a cycle between projects".

## B12 (L44–L47) DONE
- capstone.html edits: JSON section + rows "Evolve" (additive only; tolerant reader) and "Retire ★" (Deprecation @epoch, Sunset IMF-fixdate, Link rel="deprecation"); contract test row = provider-side vs consumer fixtures (Pact); Production: migrations (schema_version, never edit a migration), probes ★ (/live never checks DB; /ready 503), load test ★ (coordinated omission); "Spring Boot 4.1" → "4.x"; senior row (PR description what→why, "Nit:", blameless postmortem, forecasts as ranges). Capstone now: Kotlin full + Java lending slice; L46 cap v2.1 48 tests.
- Glossary: ADR, tolerant reader, consumer-driven contract, coordinated omission, liveness/readiness probe, Deprecation/Sunset.
- Times: L44 155–170 (final 3–4 h), L45 180–195 (final 8–12 h), L46 140–155 (final 6–10 h), L47 180–195 (final 2–4 h). Finals now separate from lesson-meta in L44–L47 — note on roadmap.
- Roadmap: L44 +ADRs, Mermaid, SLO, Little's law; L45 +Part "Evolving the API"; L46 +migrations (L59 runner), /live /ready, coordinated omission; L47 +Part "From here to senior", Leitner cut; old Part 4 → Part 5.
- Mermaid rendering not verified (L44) → review in browser (check #3). L45 no diff.
- If L59 Migrator changes → re-copy into .build/l46/cap_kotlin and re-run tests.
- Delete .build/v7/notes/B12_bak at end.
- L45 Part 1 / L46 Part 1 lack exercise/practice in core now — reviewer judge.

## N2 (L59 Shipping Safely) DONE
- Rebuild: l59/fill.py then build.py. 28 quizzes, 4 practices. ~175–190.
- Sheet: system-design.html sections ready in .build/refparts/l59.html.
- Glossary: migration, migration runner, expand/contract (parallel change), backfill, rolling deploy, blue/green, canary, kill switch, rollback vs roll forward, liveness/readiness probe, graceful shutdown/drain, burn rate, incident commander, blameless postmortem, tolerant reader.
- Nav: L43 next → L59; L57 prev → L59.

## INTEGRATION DONE SO FAR
- 2026-12-08: nav wired with .build/bin/v7_nav.py (built lessons + tpl + src) for L15/48 (M1), L51/52 (M2), L25/26 (M3), L29/30 (M4), L55/34 (M5), L56/37 (M6), L40→L58, L41←M7, L43→L59, L57←L59. Links to M3/M5/M6/M7 resolve once those pages exist.

## P5 (M5 Chat Server) DONE
- 105 checks / 7 stages ×3 runs both solutions; 6 seeded bugs caught; starters fail cleanly. Nav already wired (L55→M5→L34).
- Note: stage 4 slow-client check weaker on machines with huge socket buffers (still passes).

## P6 (M6 Ledger) DONE
- 97 checks / 7 stages ×3 both solutions; 6 bugs caught. Nav already wired.
- Checker flake found: free-port race (BindException) → M6 checker now retries on new port. REVIEW: check M5 (and M4 if it binds) checkers for the same free-port race.
- DEFERRED vs IMMEDIATE probe numbers (0 vs 2,755/3,200) — own capture, probe file lost; reviewer may re-run.

## P3 (M3 Performance Clinic) DONE
- Fix 88–103× faster; 13 checks/4 stages; 4 bugs caught (regex-regression bug replaced by LinkedList one — page explains). Rebuild page: python3 .build/m3/fill_page.py. Nav already wired.
- Glossary: golden master, differential test, flight recording.
- JDK on machine now 26.0.2.1.

## P7 (M7 Legacy Rescue) DONE
- 5 stages, both solutions pass; 5 bugs caught (money_bug_reintroduced fails at stage 2, explained); starters fail stage 1 (finish the --today seam). Nav already wired (L58→M7→L41).

## X1 (E01 E08) DONE
- Sheets DSA: AVL balance factor/LL RR LR RL; LLRB rotateLeft/rotateRight/flipColors ≡ 2-3 tree, h ≤ 2 lg n; TreeMap CLR RB w/ parent pointers (h 37 on 1M sorted vs AVL/LLRB 20); treap; persistent update = copy path share rest; HAMT bitCount(bitmap & (bit-1)). generics-and-functions: flatMap fail-fast vs accumulate; Kotlin Result Throwable-only, no flatMap.
- Glossary: balance factor, 2-3 tree, LLRB, colour flip, treap, invariant checker, differential test, persistent data structure, structural sharing, path copying, HAMT, accumulating validation.

## X7 (E13 E14) DONE
- Sheets networks-and-web: in flight=min(cwnd,rwnd); Reno/CUBIC β0.7; Nagle write-write-read; HTTP/2 vs QUIC HoL; protobuf tag/wire types/zigzag; never reuse field numbers; gRPC deadlines + grpc-timeout, retry only UNAVAILABLE; GraphQL N+1 → DataLoader, cost limits.
- Glossary: receive window, congestion window, slow start, AIMD, Nagle's algorithm, delayed ACK, head-of-line blocking, QUIC, HPACK, varint, ZigZag, wire type, deadline propagation, N+1, DataLoader, query complexity analysis.
- Optional: add "Going deeper: E13" line to L30/L31 at integration.

## X3 (E03 E05) DONE
- Sheet DSA lines (E03): Kosaraju O(V+E); condensation DAG; 2-SAT; A* f=g+h admissible; Floyd–Warshall Θ(V³) k outermost, d[v][v]<0; Edmonds–Karp O(VE²); max-flow=min-cut; matching s→L→R→t cap 1. (E05): quickselect expected O(n); Algorithm R nextInt(i+1)<k; skip list; count-min w=⌈e/ε⌉ d=⌈ln 1/δ⌉; HLL m=2^b err≈1.04/√m, merge=max.
- Glossary: strong component, condensation, Kosaraju–Sharir, 2-SAT, A*, admissible/consistent heuristic, Floyd–Warshall, flow network, residual graph, augmenting path, Edmonds–Karp, min cut, max-flow min-cut theorem, bipartite matching, quickselect, reservoir sampling, chi-square statistic, skip list, sketch, count-min sketch, heavy hitters, HyperLogLog.
- Add "Going deeper" lines: L49 → E03, E06; L50 → E05 (E02/E04 already).

## X10 (E18 E19) DONE
- Sheets runtime-and-os: Arena.ofConfined/close; downcallHandle strlen; --enable-native-access; --add-modules jdk.incubator.vector; AOTCacheOutput/AOTCache; AOTMode=on fails fast; retrain cache each build. kotlin-java-basics: expect/actual; source sets; @file:JvmName; internal public to Java; build/allTests not just jvmTest; LEB128.
- Glossary: FFM, Arena, MemorySegment, downcall, restricted method, SIMD/lane, auto-vectorization, CDS, AOT cache, source set, expect/actual, target, WebAssembly, WasmGC, linear memory, LEB128.
- Findings: JDK-8377932 stale AOT cache on 26.0.1 (machine now 26.0.2.1 — L23 mentions? check); Kotlin 2.5.0 (2026-12-02) made Kotlin/Wasm Stable — E19 says so? reviewer verify wording; course toolchain still 2.4.20.

## X11 (E20 E21) DONE
- Rebuild: .build/e20/fill.py → build.py; .build/e21/fill.py → build.py.
- Sheet databases.html: "Query engines" (iterator model, pipeline breaker, hash join, INLJ, selectivity, join estimate N_R·N_S/max(V), SQLite automatic index); "Concurrency control" (S/X compat, strict 2PL, waits-for cycle, SI visibility, first-committer-wins, write skew, SSI pivot, retry 40001).
- Glossary: logical/physical plan, Volcano model, pipeline breaker, selectivity, cardinality estimate, hash/sort-merge/INL join, predicate pushdown, 2PL, strict 2PL, waits-for graph, MVCC, snapshot isolation, first-committer-wins, vacuum, write skew, rw-antidependency, SSI, pivot.
- NOTE: there is no glossary file — decide at integration: create reference/glossary.html from collected terms (recommended) or skip.

## X6 (E11 E12) DONE
- New sheet reference/ai-and-ml.html: sections ready in .build/refparts/e11.html, e12.html (+ X5 E09/E10 lines pending).
- Glossary: token, stop reason, TTFT, tool calling, agent, RAG, chunking, embedding, eval, golden set, LLM-as-judge, prompt injection (indirect), excessive agency, cosine similarity, k-NN, curse of dimensionality, LSH, recall@k, NSW, HNSW, beam search (ef), quantisation.
- Finding: JDK 26 HttpRequest.timeout covers body consumption → can cut long streams (E11). Check L31 SSE section doesn't contradict.
- OWASP LLM Top 10 2026 edition cited.

## X4 (E06 E07) DONE
- Sheets DSA (E06): entropy floor; Huffman greedy min-heap; canonical codes (RFC 1951 §3.2.2); LZ77 overlap copy; DEFLATE=LZ77+Huffman, gzip header/trailer; CRIME/BREACH. concurrency (E07): CAS loop side-effect-free; lock-free vs wait-free; ABA fix; CLQ = Michael–Scott, size() O(n); memory modes plain<opaque<RA<volatile; false sharing 128 B; LongAdder sum() not atomic snapshot.
- Glossary: entropy, prefix code, Huffman, canonical Huffman, LZ77, back-reference, sliding window, DEFLATE, compression oracle; lock-free, wait-free, obstruction-free, ABA, linearizability, Treiber stack, helping, VarHandle, release/acquire, false sharing, @Contended.

## X5 (E09 E10) DONE
- Rebuild: cd .build/e09 && ./capture.sh <Names> && python3 fill.py && build.py (same for e10).
- ai-and-ml.html sheet outline from X5 (loss/MSE, GD step, α, standardise, sigmoid/log loss, logistic gradient, precision/recall/F1, rare class, train/val/test, L2, leakage, MLP/backprop, gradient check, BPE, cosine, attention, temperature/top-p, tokens) + refparts e11/e12.
- Glossary: loss, gradient descent, learning rate, hyperparameter, feature scaling, logistic regression, sigmoid, log loss, confusion matrix, precision, recall, F1, overfitting, generalisation, validation set, regularisation, data leakage, MLP, activation function, backpropagation, gradient check, token, BPE, embedding, cosine similarity, attention, context window, logits, temperature, top-p, hallucination.

## X2 (E02 E04) DONE
- Rebuild: eKK/capture.sh (+ final/capture.sh), build.py, then eKK/fill.py (note odd order — verify at review).
- Sheet DSA rows in .build/refparts/e02.html, e04.html.
- Glossary: border, prefix function, KMP, bad-character rule, Horspool, rolling hash, suffix array, LCP array, 2-D prefix sum, difference array, Fenwick tree, lowbit, segment tree, lazy propagation, k-d tree, curse of dimensionality.

## X8 (E15 E28) DONE
- Sheets networks-and-web security: TLS 1.3 flow (RFC 9846), validation order, never trust-all, AES/GCM 12-byte nonce, getInstance("AES")=ECB, envelope DEK/KEK rotate=re-wrap, hybrid PQ default JDK 27. system-design (E28): traceparent format; self time; never average percentiles; log-linear buckets; SLO threshold on bucket edge; no unbounded labels; head vs tail sampling.
- Glossary: forward secrecy, CertificateVerify, trust anchor, AEAD, nonce reuse, ECB, envelope encryption, DEK/KEK, key wrap, KEM/ML-KEM, hybrid key exchange, harvest-now-decrypt-later; OpenTelemetry, resource, span event, span status, Collector, OTLP, traceparent, critical path, self time, log-linear histogram, cardinality, head/tail sampling.
- CLAIM TO VERIFY at review: RFC 9846 (Jul 2026) obsoletes RFC 8446; RFC 10024 standardises X25519MLKEM768. If true, update L31/L33 citations 8446 → 9846 (keep "formerly RFC 8446").
- JDK 27 GA 2026-09-15 with JEP 527.

## X9 (E16 E17) DONE
- Sheets runtime-and-os (E16): turnaround/response; SJF/STCF vs RR, convoy; MLFQ rules 4/5, EEVDF; OPT≥LRU≥clock≥FIFO, Bélády; inode 12 direct+single+double ≈4 GB; ordered journaling order; safe save (tmp, force, ATOMIC_MOVE, dir force). system-design (E17): OCI manifest/config/layers sha256; whiteout .wh.; ChainID; layer order; controller loop; maxSurge/maxUnavailable, backoff 10s×2 cap 5 min; readiness vs liveness; probe thresholds.
- Glossary: turnaround time, response time, convoy effect, MLFQ, starvation, EEVDF, TLB hit/miss, page fault, Bélády's anomaly, clock algorithm, working set, thrashing, multi-level index, journaling, checkpoint; image layer, whiteout, content addressing, digest, DiffID/ChainID, reconciliation, rolling update, maxSurge/maxUnavailable, CrashLoopBackOff, service registry, heartbeat, TTL, readiness/liveness probe, drain.

## X14 (E26 E27) DONE
- Rebuild: cd .build/eNN && python3 fill.py && build.py.
- Sheets system-design (E26): key→hash→partition, order within partition, offset=next to read; consumer group/rebalance; at-most vs at-least-once; exactly-once effect; watermark = max event time − delay, allowed lateness; checkpoint = offsets + state. errors-testing-debugging (E27): harness catches Throwable; coverage-guided fuzzing; Jazzer @FuzzTest; ddmin/shrinking; differential testing; BFS model checking shortest counterexample; TLA+ basics.
- Glossary: partition, offset, consumer group, rebalance, delivery semantics, idempotent producer, event time, processing time, tumbling/sliding window, watermark, allowed lateness, checkpoint, fuzz target, corpus, coverage-guided fuzzing, delta debugging, shrinking, oracle, differential testing, model checking, counterexample trace, TLA+/TLC.

## X12 (E22 E23) DONE
- Rebuild: cd .build/eNN && ./capture.sh; build.py; then eNN/fill.py.
- Sheet databases.html: analyzer chain; BM25 formula k1=1.2 b=0.75; P@k/nDCG; postings gaps+VInt, skips/128; search index = LSM; column encodings; zone map; Parquet structure.
- Glossary: analyzer, stemming, stop word, BM25, nDCG, pooling, phrase query, VInt, skip pointer, segment, OLTP, OLAP, late materialisation, selection vector, dictionary encoding, RLE, bit-packing, frame of reference, zone map, row group, column chunk, vectorised execution, data warehouse, data lake, lakehouse.

## X13 (E24 E25) DONE
- E24 ~170–185 min (longer than other electives; keep — it's the full Raft build moved from L57; roadmap should say "longer: ~3 h incl. 90-min final").
- Sheet system-design (E24): consistency check (prevLogIndex, prevLogTerm), nextIndex backup/conflict term; follower deletes only from first conflict; commit rule majority matchIndex & current term, no-op; persist before reply; client sessions (clientId, seq). (E25): merge commutative/associative/idempotent; G-Counter max, PN = two G; LWW stamp (Lamport, replica); OR-Set tags/tombstones add-wins; state vs op vs delta sync.
- Glossary: consistency check, nextIndex/matchIndex, no-op entry, client session, Log Matching, Leader Completeness, State Machine Safety, linearizability, CRDT, join semilattice, G-Counter, PN-Counter, LWW-Register, MV-Register, OR-Set, tombstone, delta-state CRDT.
- E24 Gradle uses JUnit 6.0.1 + toolchain 21 (L57 setup) — acceptable; note.

## X15 (E29) DONE
- Rebuild: cd .build/e29; ./capture.sh …; python3 fill.py; build.py (LoopOrder captured by hand).
- Sheet maths-and-theory (Elective E29): a·b=Σaᵢbᵢ=|a||b|cosθ; cosine, normalise once; clamp before acos; (n×m)(m×p) n·m·p ops, SR=R first; i-k-j beats i-j-k; solve with partial pivot ~n³/3, don't form A⁻¹; power iteration error ×|λ₂/λ₁|; layer ∂L/∂W=δxᵀ, ∂L/∂x=Wᵀδ.
- Glossary: dot product, norm, cosine similarity, projection, matrix product, transpose, identity, inverse, singular, partial pivoting, eigenvector/eigenvalue, power iteration, Markov matrix, gradient, partial derivative.
- TODO lead: add "needs E29" note to E09–E12 top notes (one line each) — optional.

## Y1 (E31 E32) DONE — track "Maths & theory"
- Rebuild: cd .build/eNN; ./capture.sh …; python3 fill.py; build.py.
- Sheet maths-and-theory (E31): forward vs central difference error, cancellation, chain rule, trapezoid h² vs Simpson h⁴, order=log₂ ratio, Taylor range reduction, Newton digits double. (E32): Poisson mean=var=λ; exponential sampling; SE=σ/√n, 95% CI; bootstrap; p-value meaning; n ∝ 1/effect²; peeking ~25% FP; never average p99s.
- Glossary: derivative, chain rule, central difference, order of convergence, catastrophic cancellation, Simpson's rule, Taylor series, range reduction, Newton's method, random variable, standard error, LLN, CLT, confidence interval, bootstrap, p-value, Type I/II error, power, peeking, nearest-rank percentile.

## Y2 (E33 E34) DONE — track "Maths & theory"
- Rebuild E33: cd .build/e33; ./capture.sh Recurrences ClosedForms Amortized UnionFind Randomized UniversalHash ApproxLab; python3 fill.py; build.py. E34 same with Reductions VcToSetCover ThreeSatToIs SatTo3Sat Qbf TspGap ReductionChain.
- Sheet maths-and-theory: master theorem; potential method; quicksort E[C]; Freivalds; A ≤p B; IS/VC/clique; P⊆NP⊆PSPACE⊆EXP; TSP inapproximable. DSA: counter 2 flips; shrink at ¼; union by size; path compression α(n); universal hash ≤1/m; VC/metric TSP 2-approx, set cover ln n+1.
- Glossary: recurrence, master theorem, amortised analysis, potential function, Las Vegas, Monte Carlo, universal hashing, approximation ratio, many-one reduction, co-NP, PSPACE, QBF, polynomial hierarchy, DPLL.
- Review note: E34 "dnf builds on libsolv" claim lightly verified; polynomial hierarchy cited from Wikipedia (consider a textbook cite).

## Y3 (E35 E36) DONE — track "Maths & theory"
- Rebuild E35: cd .build/e35 && ./capture.sh Lambda Stlc Infer MiniMl && python3 fill.py && build.py. E36: cd .build/e36 && ./capture.sh && python3 fill.py && build.py.
- Sheet maths-and-theory (E35): beta reduction; capture-avoiding substitution; normal order vs CBV; Church numerals; progress + preservation; T-App; unification w/ occurs check; let-polymorphism. runtime-and-os (E36): scope stack; basic blocks/CFG; liveness equations; DCE keeps side effects; ClassFile.of().build/verify; stack maps; compare-and-branch.
- Glossary: beta reduction, alpha conversion, normal form, Church numeral, stuck term, progress, preservation, unification, occurs check, type scheme, principal type, three-address code, basic block, CFG, liveness, fixed point, DCE, SSA, stack map frame.

## Y4 (E37 E38) DONE — track "OS & runtime"
- Rebuild: bash .build/eNN/capture.sh; build.py; python3 eNN/fill.py.
- Sheet runtime-and-os (E37): boundary tags + footers coalesce O(1); first vs best fit 7–46% overhead; ASAN_POISON_MEMORY_REGION; ucontext deprecated → pthreads; condvar wait in while; shell fork→dup2→exec→waitpid; close pipe ends; SIG_IGN survives exec; cd builtin; waitFor 128+sig. (E38): tag|index|offset; 3 Cs; power-of-two stride conflicts; LRU vs FIFO; load-use 1 stall; taken branch in EX flushes 2; 2-bit vs gshare; critical path; warp divergence; arithmetic intensity matmul ~85 vs vector add 0.042.
- Glossary: boundary tag, coalescing, internal/external fragmentation, first/best fit, manual poisoning, user-level thread, condition variable, spurious wake-up, process group, builtin; set-associative, LRU, conflict miss, hazard, forwarding, stall, branch predictor, gshare, ILP, critical path, SIMT, warp, arithmetic intensity.
- Unverified: swapcontext cost attribution (inference).

## Y5 (E39 E41) DONE — E39 "Databases & data", E41 "Networking & security"
- Rebuild: cd .build/eNN && python3 fill.py && build.py.
- Sheet databases (E39): STEAL→undo, NO-FORCE→redo; WAL before page; commit = COMMIT flushed; pageLSN ≤ flushedLSN; CLR redo-only undoNext; ARIES analysis→redo→undo; redo skip rules. networks-and-web security (E41): modular inverse via egcd; square-and-multiply O(log e); Miller–Rabin ≤¼ liars; d=e⁻¹ mod (p−1)(q−1); textbook RSA deterministic/malleable; OAEP; BSGS ~2√q; N-bit hash N/2 collision.
- Glossary: WAL, steal/force, LSN, pageLSN, recLSN, CLR, fuzzy checkpoint, ARIES, strong liar, textbook RSA, IND-CPA, OAEP, discrete log, baby-step giant-step, birthday bound.

## Y6 (E40 E42) DONE — track "Whole fields"
- Rebuild E40: cd .build/e40 && ./capture.sh Transforms Raster RayTrace Scene && python3 fill.py && build.py (fill copies PNGs to lessons/img/e40). E42: same with Qubits Algorithms Shor Grover.
- Sheet maths-and-theory (electives): homogeneous point/direction; clip→NDC divide by w; edge function; top-left rule; z-buffer; ray–sphere quadratic; shadow acne tMin; P=|amp|²; Grover ⌊(π/4)√N⌋; Shor gcd(a^(r/2)±1,n); repetition code 3p²−2p³.
- Glossary: homogeneous coordinates, NDC, edge function, barycentric weights, z-buffer, shadow acne, BVH, qubit, amplitude, unitary, entanglement, phase oracle, QFT, logical qubit, syndrome.
- Sweep: E42 hardware figures are vendor claims; check for 2026 news at the currency sweep.

## Y7 (E43 E44) DONE
- Rebuild E43: ./capture.sh Autograd Optim Init Conv AttnGrad TinyGpt; python3 fill.py; build.py. E44: recipe in e44/fill.py docstring.
- Sheet ai-and-ml (E43): reverse mode sort+backwards+=; zero grads; Adam first step ≈ lr; He √(2/n); LayerNorm per example; conv out (W−F+2P)/S+1; softmax+CE grad p−onehot; Pre-LN. errors-testing-debugging (E44): 3-pass reading; plan failure first; seed + record; test growth; mean ± 1.96·s/√n; steady state CoV<0.02; CI across JVM invocations; report structure.
- Glossary: autograd, reverse mode, Adam, He initialisation, layer normalisation, convolution, residual connection, Pre-LN, early stopping; three-pass method, reproduction, power of two choices, coefficient of variation, steady state.
