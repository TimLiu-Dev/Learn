from lib import *
core=[
sec('Leases, shedding &amp; CDNs (L41, L43, L57)',[
 ('Lease','a lock that expires; the holder can pause (GC) past expiry and not know ★'),
 ('Fencing token','lock service hands out increasing numbers; storage rejects a smaller one'),
 ('Load shedding','over the limit → <code>503</code> + <code>Retry-After</code> at once; cheaper than timing out'),
 ('CDN cache key','URL (+ chosen headers/query); purge by URL or tag on change'),
 ('Static assets','content hash in the file name → cache forever, no purge'),
 ('Offline sync','LWW loses concurrent edits · version vectors detect them · CRDTs merge them'),
],L(41)+' · '+L(43)+' · '+L(57)+' · <a href="https://martin.kleppmann.com/2016/02/08/how-to-do-distributed-locking.html">Kleppmann 2016</a> · <a href="https://sre.google/sre-book/handling-overload/">SRE: Handling overload</a>'),
part('l59.html'),
]
elect=[
sec('Containers &amp; orchestration (%s)'%E(17),[
 ('OCI image','manifest → config + layers, each named by sha256 digest'),
 ('Whiteout','<code>.wh.name</code> in an upper layer deletes <code>name</code>'),
 ('Layer order ★','ChainID chains DiffIDs: change an early layer, rebuild all after it'),
 ('Controller','observe → diff desired vs actual → act → repeat (reconcile)'),
 ('Rolling update','<code>maxSurge</code> extra · <code>maxUnavailable</code> missing (default 25%)'),
 ('CrashLoopBackOff','restart delay 10 s, doubling, capped at 5 min'),
 ('Probes','readiness fails → out of endpoints · liveness fails → restart; × <code>failureThreshold</code>'),
],'<a href="https://github.com/opencontainers/image-spec">OCI image spec</a> · <a href="https://kubernetes.io/docs/concepts/workloads/controllers/deployment/">Deployments</a> · <a href="https://kubernetes.io/docs/concepts/workloads/pods/pod-lifecycle/">Pod lifecycle</a>'),
sec('Raft log replication (%s)'%E(24),[
 ('Consistency check','AppendEntries carries <code>prevLogIndex</code>, <code>prevLogTerm</code>; mismatch → reject'),
 ('Back up','leader lowers <code>nextIndex</code> (or jumps by conflict term) and retries'),
 ('Truncate ★','follower deletes only from the first conflicting entry, never on a stale message'),
 ('Commit ★','majority <code>matchIndex</code> ≥ N and entry N from the current term; no-op at term start'),
 ('Persist','<code>currentTerm</code>, <code>votedFor</code>, log to disk before replying'),
 ('Client sessions','(clientId, seq) dedupe → each command applied once'),
],'<a href="https://raft.github.io/raft.pdf">Raft paper</a> §5.3–5.4, 8 · <a href="https://github.com/ongardie/dissertation">Ongaro thesis</a>'),
sec('CRDTs &amp; offline-first (%s)'%E(25),[
 ('Merge','commutative, associative, idempotent (a join semilattice)'),
 ('Counters','G-Counter: per-replica counts, merge max, value sum · PN = two G-Counters'),
 ('LWW-Register','stamp (Lamport time, replica id): ties broken, edits lost'),
 ('OR-Set','unique tag per add; remove tombstones the tags it saw → concurrent add wins'),
 ('Sync','state (whole) · op (needs reliable causal delivery) · delta (recent state)'),
],'<a href="https://inria.hal.science/inria-00555588">Shapiro et al. 2011</a> · <a href="https://www.inkandswitch.com/essay/local-first/">Local-first software</a>'),
sec('Stream processing (%s)'%E(26),[
 ('Partition','key → hash → partition; order only within a partition'),
 ('Offset','next record to read; commit after processing = at-least-once, before = at-most-once'),
 ('Consumer group','each partition to one member; rebalance on join/leave'),
 ('Exactly-once','an <em>effect</em>: at-least-once + idempotent writes (or transactions)'),
 ('Watermark','max event time − allowed delay; window fires when it passes; allowed lateness'),
 ('Checkpoint','offsets + operator state, saved together'),
],'<a href="https://kafka.apache.org/documentation/">Kafka docs</a> · <a href="https://nightlies.apache.org/flink/flink-docs-stable/docs/concepts/time/">Flink: timely processing</a>'),
sec('Observability in practice (%s)'%E(28),[
 ('<code>traceparent</code>','<code>00-</code>32-hex trace id<code>-</code>16-hex parent span<code>-</code>flags'),
 ('Self time','span − children; the critical path decides latency'),
 ('Percentiles ★','never average them: merge histograms, then read p99'),
 ('Buckets','log-linear; put the SLO threshold on a bucket edge'),
 ('Labels ★','no unbounded values (user id, raw URL): series = product of label values'),
 ('Sampling','head: decide at start, cheap, blind · tail: after the trace, keeps errors/slow'),
],'<a href="https://www.w3.org/TR/trace-context/">W3C Trace Context</a> · <a href="https://opentelemetry.io/docs/">OpenTelemetry</a> · <a href="https://prometheus.io/docs/practices/naming/">Prometheus naming</a>'),
]
apply('system-design.html',core,elect,kicker_add=', '+L(59)+', plus electives '+', '.join(E(i) for i in (17,24,25,26,28)))
