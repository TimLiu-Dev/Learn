G = r"""
2-3 tree | balanced search tree whose nodes hold 1 or 2 keys; all leaves at the same depth | E01
2-D prefix sum | table of rectangle sums from the origin; any rectangle sum in O(1) by inclusion–exclusion | E04
2-SAT | satisfiability of clauses with two literals each; solved in linear time via strong components | E03
2PL (two-phase locking) | a transaction acquires all its locks before releasing any; guarantees serialisability | E21
A* | Dijkstra guided by a heuristic estimate of remaining distance: explores by f = g + h | L49 E03
ABA problem | a value changes A → B → A between reads, so a CAS wrongly succeeds | E07
accumulating validation | checking every field independently and returning all errors, not just the first | E08
activation function | non-linear function (e.g. ReLU) applied after each layer so stacked layers can model curves | E10
ADR (architecture decision record) | short dated note: context, decision, consequences; superseded, never deleted | L44 L58
admissible heuristic | estimate that never overestimates the true remaining cost, so A* stays optimal | E03
AEAD | authenticated encryption with associated data: encrypts and detects tampering in one step (e.g. AES-GCM) | E15
agent | an LLM in a loop that chooses tools, runs them and reads results until done | E11
aggregate (root) | cluster of domain objects changed as one unit, through its root, in one transaction | L58
AIMD | additive increase, multiplicative decrease: TCP grows its window slowly and halves it on loss | E13
allowed lateness | how long after a window closes late events may still update its result | E26
analyzer | pipeline that turns text into index terms: tokenise, lowercase, drop stop words, stem | E22
anti-corruption layer | translation layer that keeps another context's model from leaking into yours | L58
architecture test | automated test that fails when code breaks a dependency rule between packages or modules | L58
Arena | FFM object that owns native memory segments and frees them all when closed | E18
attention | each token builds its output as a weighted mix of other tokens' values, weighted by relevance | E10
augmenting path | path from source to sink with spare capacity in the residual graph | E03
auto-vectorization | the JIT turning a simple loop into SIMD instructions without code changes | E18
AVL invariant | in every node the two subtree heights differ by at most one | L20 E01
AOT cache | file from a training run that lets the JVM start with classes already loaded and linked | L23 E18
back-reference | LZ77 pointer “copy length bytes from distance back” replacing repeated text | E06
backfill | filling a new column or table for existing rows, in small batches | L59
backpressure | a slow consumer making a fast producer wait instead of letting queues grow without bound | L29 M4
backpropagation | computing every weight's gradient by applying the chain rule backwards from the loss | E10
bad-character rule | on a mismatch, shift the pattern so the text character lines up with its last occurrence | E02
balance factor | height of a node's left subtree minus its right; AVL keeps it in −1..1 | E01
beam search (ef) | HNSW search keeping the ef best candidates at a time; larger ef = better recall, slower | E12
Bélády's anomaly | with FIFO replacement, adding memory frames can increase page faults | E16
Big-Θ | tight bound: grows exactly as fast as g(n), up to constant factors | L16
Big-Ω | lower bound: grows at least as fast as g(n), up to constant factors | L16
bipartite matching | pairing left and right nodes along edges, each used once; solvable as max flow | E03
bit-packing | storing small integers in only as many bits as the largest needs | E23
blameless postmortem | incident write-up that looks for system causes and fixes, not people to blame | L47 L59
blue/green deploy | run the new version beside the old, then switch all traffic at once; switch back to roll back | L59
BM25 | standard relevance score: term frequency with saturation (k1) and length normalisation (b), times IDF | L56 E22
border | string that is both a proper prefix and a suffix of another string | E02
bounded context | part of a system where one model and its words have one meaning | L58
BPE (byte-pair encoding) | tokeniser built by repeatedly merging the most frequent adjacent pair of symbols | E10
burn rate | how fast errors use up the error budget: error rate ÷ (1 − SLO) | L59
C4 model | architecture diagrams at four zoom levels: context, containers, components, code | L58
cache key | what a cache stores a response under: URL plus any headers or parameters that change it | L41
calling convention | rules for where arguments, results and the return address go, and who saves which registers | L52
canary release | send a small share of traffic to the new version, watch, then widen or roll back | L59
canonical Huffman code | Huffman code rebuilt from code lengths alone, so only the lengths are stored | E06
cardinality (metrics) | number of distinct label combinations, each a separate time series | E28
cardinality estimate | planner's guess of how many rows an operator will produce | E20
CDS (class data sharing) | JVM archive of pre-parsed classes mapped at startup to save time and memory | E18
CertificateVerify | TLS 1.3 message where the server signs the handshake transcript, proving it holds the key | E15
cgroup | Linux control group: limits and accounts a process group's CPU, memory and I/O | L22 E17
checkpoint (journaling) | writing journaled changes to their final place on disk, then freeing the journal | E16
checkpoint (streams) | consistent snapshot of input offsets and operator state to restart from | E26
chi-square statistic | Σ (observed − expected)² / expected; large values mean counts aren't uniform | E05
chunking | splitting documents into passages small enough to embed and fit in a prompt | E11
client session (Raft) | client id + sequence number so a retried command is applied only once | E24
clock algorithm | cheap LRU approximation: a hand sweeps frames, clearing reference bits, evicting unreferenced | E16
closed-world assumption | Native Image's premise that all code reachable at run time is known at build time | L23 E18
Collector | OpenTelemetry service that receives, processes and exports telemetry | E28
colour flip | LLRB operation that turns a node's two red children black and the node red | E01
column chunk | one column's data within a Parquet row group | E23
Command pattern | an action wrapped in an object so it can be queued, logged or undone | L39
compact object headers | JVM layout shrinking each object's header from 12 to 8 bytes | L23
compiler plugin | code that runs inside the Kotlin compiler and can rewrite the program, e.g. serialization | L25
compression oracle | attack learning secrets from compressed size when secret and attacker text share a stream | E06
condensation | graph with one node per strong component; always a DAG | E03
configuration cache | Gradle saves the configured task graph and reuses it on later builds | L25
confusion matrix | table of true/false positives and negatives for a classifier | E09
consistency check (Raft) | follower accepts entries only if its log matches prevLogIndex and prevLogTerm | E24
consistent heuristic | h(u) ≤ cost(u,v) + h(v) for every edge; A* then never reopens a node | E03
consistent with equals | compareTo returns 0 exactly when equals is true | L7
consumer group | consumers sharing a topic; each partition goes to one member | E26
consumer-driven contract | test where clients record what they need and the provider replays it | L45
content addressing | naming data by the hash of its bytes | E17
context switch | the CPU saving one thread's registers and loading another's | L22
context window | most tokens a model can read and write in one request | E10
convention plugin | shared Gradle build logic packaged as a plugin and applied by id | L25
convoy effect | short jobs stuck behind one long job under FIFO scheduling | E16
Conway's law | systems end up mirroring the communication structure of the teams that build them | L58
cosine similarity | dot product divided by both lengths: how closely two vectors point the same way | E10 E12
count-min sketch | small 2-D counter array estimating frequencies; never underestimates | E05
counterexample trace | shortest sequence of steps a model checker finds that breaks an invariant | E27
counting sort | sort small integer keys by counting each value: O(n + k), stable | L18
coverage-guided fuzzing | fuzzing that keeps inputs reaching new code and mutates them further | E27
CQRS | separate models for writes (commands) and reads (queries) | L58
CrashLoopBackOff | Kubernetes state of a container that keeps crashing; restarts wait longer each time | E17
CRDT | replicated data type whose copies always merge to the same state without coordination | L57 E25
critical path | chain of spans that determines a request's total latency | E28
curse of dimensionality | in many dimensions distances bunch together, so space-partitioning search degrades | E04 E12
data lake | cheap object storage of raw files in open formats, schema applied on read | E23
data leakage | information unavailable at prediction time sneaking into training data | E09
data warehouse | database built for analytical queries over cleaned, structured history | E23
DataLoader | collects keys requested in one tick and loads them in one batch, fixing N+1 | E14
deadline propagation | passing the remaining time budget to every downstream call | E14
decision tree (sorting) | tree of all comparison outcomes; its height bounds a comparison sort's worst case | L18
definitely non-nullable type | Kotlin T & Any: a generic type that can never be null | L13
DEFLATE | LZ77 back-references plus Huffman coding; inside gzip, zip and PNG | E06
DEK / KEK | data-encryption key encrypts data; key-encryption key encrypts (wraps) the DEK | E15
delayed ACK | receiver waits briefly to combine acknowledgements; clashes with Nagle | E13
delivery semantics | at-most-once, at-least-once or exactly-once processing of each message | E26
delta debugging | automatically shrinking a failing input by removing chunks while it still fails | E27
delta-state CRDT | CRDT that ships only recent changes, merged like full state | E25
dependency rule | source dependencies point inward, toward the domain rules | L58
Deprecation / Sunset headers | HTTP headers announcing an API is deprecated and when it will stop working | L45
dictionary encoding | storing each distinct value once and replacing values with small codes | E23
DiffID / ChainID | hash of an uncompressed layer / hash chain over a layer and those below it | E17
difference array | stores differences so a range update is O(1); prefix sum rebuilds values | E04
differential testing | running two implementations on the same inputs and comparing outputs | L50 M3 E27
digest | content hash (e.g. sha256) identifying an image, layer or blob | E17
domain event | record that something meaningful happened in the domain, named in past tense | L58
downcall | Java calling a native function through the FFM linker | E18
drain | stop taking new work, finish in-flight work, then stop | L59 M4 E17
Edmonds–Karp | max flow by augmenting along shortest (BFS) paths: O(VE²) | E03
EEVDF | Linux scheduler (6.6+): runs the eligible task with the earliest virtual deadline | L22 E16
embedding | vector representing a token or text so similar meanings are close | E10 E12
entity | domain object identified by id; stays the same object as its fields change | L58
entropy | average information per symbol, −Σ p log₂ p; the floor for lossless compression | E06
envelope encryption | encrypt data with a DEK, then encrypt the DEK with a KEK held elsewhere | E15
eval | repeatable test of model output quality over a fixed set of cases | E11
event bus | in-process publisher that delivers events to subscribed handlers | L58
event sourcing | storing the sequence of events as the source of truth; state is replayed from it | L58
event time | when an event happened, as opposed to when it is processed | E26
excessive agency | LLM given more tools, permissions or autonomy than its task needs | E11
expand/contract | change schema in safe steps: add new, migrate and dual-write, then remove old | L59
expect/actual | Kotlin Multiplatform: declare in common code, implement per target | E19
F1 score | harmonic mean of precision and recall | E09
false sharing | threads writing different variables on one cache line slow each other down | E07
feature scaling | rescaling inputs to similar ranges (e.g. standardising) so gradient descent converges | E09
fencing token | increasing number issued with a lock; storage rejects requests with an older one | L57
Fenwick tree | array-based tree for prefix sums with O(log n) update and query | E04
FFM API | Java Foreign Function & Memory API: call native code, manage off-heap memory | E18
FIR | Kotlin K2 frontend's tree: resolved names, types and calls | L54
first-committer-wins | under snapshot isolation, the second of two concurrent writers to a row aborts | E21
flaky test | test that passes and fails on the same code, usually from time, order or concurrency | L11
flight recording | low-overhead JFR capture of JVM events for later profiling | L24 M3
Floyd–Warshall | all-pairs shortest paths by dynamic programming over intermediate nodes: Θ(V³) | E03
flow network | directed graph with edge capacities, a source and a sink | E03
forward secrecy | stealing a long-term key later can't decrypt past sessions | E15
frame of reference | encode values as small offsets from a block's minimum | E23
fsync | system call that forces a file's data from the page cache to the disk | L22 L56
fuzz target | function that feeds fuzzer bytes into the code under test | E27
G-Counter | grow-only CRDT counter: one count per replica, merge by max, value = sum | E25
generalisation | how well a model does on data it wasn't trained on | E09
golden master | recorded output of the current system used to detect any behaviour change | M3 M7
golden set | fixed, hand-checked inputs and expected answers used for evals | E11
gradient check | comparing analytic gradients with numeric finite differences | E10
gradient descent | repeatedly step parameters against the gradient of the loss | E09
graceful shutdown | stop accepting work, finish in-flight requests, then exit | L46 L59
grapheme cluster | what a reader sees as one character; may be several code points | L2
hallucination | fluent model output that is false or unsupported | E10
harvest-now-decrypt-later | recording encrypted traffic today to decrypt once quantum computers can | E15
hash flooding | attack sending keys that all collide, making hash table operations O(n) | L19
hash join | build a hash table on one input, probe it with the other | E20
HAMT | hash array mapped trie: persistent map using hash bits per level and bitmaps | E08
head-of-line blocking | one lost or slow item holds up everything queued behind it | E13
head / tail sampling | keep-or-drop decided when a trace starts / after it ends (keeps errors and slow ones) | E28
heartbeat | periodic “I'm alive” message; missing ones signal failure | L57 E17
heavy hitters | items whose frequency exceeds a threshold share of a stream | E05
helping | lock-free technique where a thread finishes another's half-done operation | E07
hexagonal architecture | ports and adapters: the core defines interfaces that outside adapters implement | L38 L58
HNSW | layered proximity graph for approximate nearest-neighbour search | E12
Horspool | Boyer–Moore simplification using only the bad-character shift | E02
HPACK | HTTP/2 header compression using static and dynamic tables | E13
Huffman coding | optimal prefix code built by repeatedly merging the two least frequent symbols | E06
hybrid key exchange | combining classical and post-quantum key exchange; secure if either holds | E15
HyperLogLog | sketch estimating distinct counts from maximum leading zeros of hashes | E05
hyperparameter | setting chosen before training (learning rate, λ), not learned | E09
idempotent producer | producer whose retries can't create duplicate records | E26
image layer | tar of filesystem changes; an image stacks layers | E17
incident commander | person coordinating an incident response, not fixing it themselves | L59
index nested-loop join | for each outer row, look up matches in an index on the inner table | E20
inline value class | Kotlin @JvmInline value class: one-field wrapper usually unboxed at run time | L7
inner class | nested class holding a reference to its outer instance | L6
inode | file metadata and block pointers; directory entries map names to inodes | L53 E16
interrupt | hardware signal that makes the CPU pause and run a kernel handler | L52
invariant checker | test helper that verifies a structure's invariants after every operation | E01
inverse Conway maneuver | shaping teams to get the architecture you want | L58
inverted index | map from each term to the documents containing it | L56 E22
JDWP | Java Debug Wire Protocol: how a debugger attaches to a running JVM | L12
join semilattice | set with a merge that is commutative, associative and idempotent | E25
journaling | write intended changes to a log first so a crash can be recovered | E16
JWK Set | JSON list of an issuer's public keys, selected by kid | L55
k-d tree | binary tree splitting space on alternating coordinates | E04
k-NN | finding the k vectors nearest a query | E12
KEM / ML-KEM | key encapsulation mechanism; ML-KEM is the standard post-quantum one | E15
key wrap | encrypting a key with another key | E15
keyset pagination | page by “after the last key seen” instead of OFFSET | L35
kill switch | flag that turns a feature off instantly without a deploy | L59
KMP | Knuth–Morris–Pratt: linear-time string search using the prefix function | E02
Kosaraju–Sharir | two-pass DFS algorithm finding strong components in O(V + E) | E03
lakehouse | data lake with table formats adding transactions and schemas | E23
late materialisation | carry row positions through a query; fetch other columns only at the end | E23
layered architecture | layers where each depends only on the one below | L58
lazy propagation | segment tree defers range updates until a node is visited | E04
LCP array | longest common prefix of adjacent suffixes in a suffix array | E02
Leader Completeness | Raft: a committed entry is in the log of every later leader | E24
learning rate | step size of each gradient descent update | E09
lease | lock or permission that expires automatically after a time | L57
LEB128 | variable-length integer encoding, 7 bits per byte, used by WebAssembly | E19
linearizability | every operation appears to take effect at one instant between its call and return | L43 E07 E24
linear memory | WebAssembly's flat byte array heap | E19
link register | Arm register (x30) holding the return address after BL | L52
liveness probe | health check that restarts the process if it fails; never checks dependencies | L46 L59 E17
LLM-as-judge | using a model to grade outputs; biased by position and length | E11
LLRB | left-leaning red-black tree: red links lean left, mirrors a 2-3 tree | E01
load average | average number of runnable (and on Linux, waiting) threads over 1, 5, 15 minutes | L22
load shedding | rejecting excess requests early so the rest are served on time | L43
Log Matching | Raft: logs with an entry of the same index and term agree up to there | E24
log loss | cross-entropy for yes/no predictions; punishes confident mistakes | E09
log-linear histogram | buckets exponential in magnitude, linear within each power | E28
logical plan | what a query computes, as relational operators | E20
logistic regression | linear model passed through a sigmoid to predict a probability | E09
logits | raw model scores before softmax | E10
lock-free | some thread always makes progress, even if others stall | E07
long polling | client request the server holds open until it has news | L31
loss | number measuring how wrong a model's predictions are | E09
lowbit | i & −i: the lowest set bit, used to step through a Fenwick tree | E04
LSH | locality-sensitive hashing: similar vectors likely share a hash bucket | E12
LWW-Register | CRDT register where the latest timestamp wins | E25
LZ77 | compression replacing repeats with (distance, length) back-references | E06
max-flow min-cut theorem | maximum flow equals the capacity of the smallest cut | E03
maxSurge / maxUnavailable | rolling update limits: extra pods allowed / pods allowed missing | E17
MemorySegment | FFM bounds-checked view of a region of memory | E18
microservice premium | extra cost of distribution that a system must be big enough to pay | L58
microservices | independently deployed services, each owning its data | L58
migration | versioned script that changes a database schema | L46 L59
migration runner | tool applying pending migrations in order and recording them | L59
min cut | smallest-capacity set of edges separating source from sink | E03
MLFQ | multi-level feedback queue: demotes CPU hogs, boosts all periodically | E16
MLP | multi-layer perceptron: stacked fully connected layers with activations | E10
model checking | exploring every reachable state of a model to check properties | E27
modular monolith | one deployable split into modules with enforced boundaries | L58
multi-level index | inode pointers to blocks of pointers, reaching large files | E16
MV-Register | multi-value register CRDT that keeps all concurrent values | E25
MVCC | multi-version concurrency control: readers see old versions, writers add new | E21
N+1 queries | one query for a list, then one per item | E14
Nagle's algorithm | TCP holds small writes until earlier data is acknowledged | E13
name resolution | compiler step that links each name to its declaration | L54
namespace (Linux) | gives a process its own view of PIDs, mounts, network or hostname | L22 E17
Native Image | GraalVM ahead-of-time compiler producing a standalone native executable | L23 E18
nDCG | ranking metric rewarding relevant results near the top, normalised to the ideal | E22
no-op entry | empty entry a new Raft leader appends to commit earlier-term entries | E24
nonce reuse | using one nonce twice with a key; breaks GCM confidentiality and integrity | E15
NSW | navigable small-world graph: greedy walk to nearest neighbours | E12
Null Object | do-nothing implementation used instead of null | L39
obstruction-free | a thread completes if it runs alone | E07
OLAP | analytical workloads: scans and aggregates over many rows | E23
OLTP | transactional workloads: many small reads and writes of few rows | E23
OOM killer | kernel mechanism killing a process when memory runs out | L22 L24
OpenTelemetry | vendor-neutral standard and SDKs for traces, metrics and logs | E28
OR-Set | CRDT set tagging each add uniquely; concurrent add wins over remove | E25
oracle (testing) | whatever decides whether a test's output is correct | E27
offline-first | app works on local data and syncs when connected | L57 E25
orphan process | process whose parent exited; adopted by PID 1 | L53
OTLP | OpenTelemetry protocol for sending telemetry | E28
over-fetching | getting more data than the client needs | L32
overfitting | model memorises training data and does worse on new data | E09
package by feature | packages grouped by business feature, not technical layer | L58
page cache | kernel's RAM cache of file data | L22
page fault | access to a page not in RAM; the kernel loads it | E16
partition (log) | ordered, append-only shard of a topic | E26
passkey | WebAuthn credential: per-site key pair, private key stays on the device | L55
path copying | persistent update copying only nodes on the path to the change | E08
persistent data structure | old versions remain usable after updates | E08
phrase query | match terms adjacent and in order, using positions | E22
physical plan | how a query runs: algorithms, indexes, order | E20
pipeline breaker | operator that must consume all input before output (sort, hash build) | E20
pivot (SSI) | transaction with both incoming and outgoing rw-antidependencies; aborted | E21
poison pill | special message telling a consumer to stop | L27 M4
pooling (search eval) | judging only the union of top results from several systems | E22
ports and adapters | core defines interfaces (ports); adapters connect them to the outside | L38 L58
postings list | the documents (and positions) where a term occurs | L56 E22
precision | of predicted positives, the share that are correct | E09
predicate pushdown | applying filters as early as possible, near the data | E20
preemption | the OS taking the CPU from a running thread, usually on a timer interrupt | L22 L52
prefix code | no codeword is a prefix of another, so decoding is unambiguous | E06
prefix function | for each position, length of the longest border of that prefix | E02
prefix sum | running total array; any range sum is a difference of two entries | L50
prompt injection | untrusted text that the model follows as instructions; indirect if from data | E11
PN-Counter | CRDT counter supporting decrements: one G-Counter for increments, one for decrements | E25
purge (CDN) | removing cached copies so the next request fetches fresh content | L41
quantisation | storing vectors in fewer bits to save memory, losing some accuracy | E12
query complexity analysis | rejecting GraphQL queries whose estimated cost exceeds a limit | E14
QUIC | UDP-based transport under HTTP/3; independent streams, built-in TLS | E13
quickselect | find the k-th smallest by partitioning and recursing into one side: expected O(n) | E05
radix sort | sort keys digit by digit with a stable sort, least significant first | L18
RAG | retrieval-augmented generation: fetch relevant passages, put them in the prompt | E11
rebalance | reassigning partitions when consumers join or leave a group | E26
recall | of actual positives, the share the model finds | E09
recall@k | share of true nearest neighbours found in the top k | E12
receive window | how much data the receiver can buffer; limits the sender | E13
reconciliation | controller loop driving actual state toward desired state | E17
red-black invariant | no red node has a red child; every root-to-leaf path has equal black count | L20 E01
regularisation | penalising model complexity (e.g. L2 weights) to reduce overfitting | E09
release/acquire | memory ordering: writes before a release are visible after the matching acquire | E07
residual graph | remaining capacities, including reverse edges, during max flow | E03
resource (OTel) | attributes describing what emits telemetry (service, host) | E28
response time | time from arrival until a job first runs | E16
restricted method | FFM method that can crash the JVM; needs --enable-native-access | E18
return address | where execution continues after a call returns | L52
readiness probe | health check that takes an instance out of traffic when not ready | L46 L59 E17
read-write lock | many concurrent readers or one writer | L26
rendezvous channel | channel with no buffer: send waits for a receiver | L29
reservoir sampling | uniform random sample of k items from a stream of unknown length | E05
RLE | run-length encoding: value plus repeat count | E23
rollback vs roll forward | undo by deploying the old version, or fix by deploying a new one | L59
rolling deploy | replace instances a few at a time | L59 E17
rolling hash | hash updated in O(1) as a window slides | L50 E02
rotation | O(1) tree restructuring that keeps BST order and changes heights | L20 E01
row group | horizontal slice of a Parquet file | E23
RP ID | WebAuthn relying-party id: the domain a passkey is bound to | L55
run queue | threads ready to run, waiting for a CPU | L22
rw-antidependency | T1 reads a version T2 later overwrites | E21
seam | place to change behaviour without editing code there | L37
segment (search) | immutable piece of a search index; merged over time | E22
segment tree | tree over array ranges answering range queries with updates in O(log n) | E04
selection vector | list of row positions passing a filter in a batch | E23
selectivity | fraction of rows a predicate keeps | E20
self time | span duration minus its children's | E28
sequenced collection | JDK 21 interface for collections with a defined order and first/last | L21
service registry | directory of live service instances | E17
shrinking | reducing a failing generated input to a minimal one | E27
sigmoid | 1/(1 + e^−z): squashes any number into 0..1 | E09
skip list | linked list with random express lanes: expected O(log n) search | E05
skip pointer | postings shortcut to jump ahead during intersection | E22
sketch | small summary of a stream giving approximate answers | E05
sliding window (LZ77) | recent bytes that back-references may point into | E06
slopsquatting | registering package names that AI tools hallucinate | L40
slow start | TCP doubles its window each RTT until loss or threshold | E13
snapshot isolation | transaction reads a consistent snapshot from its start | E21
source set | KMP group of sources compiled for some targets | E19
span event | timestamped note inside a span | E28
span status | span's outcome: unset, ok or error | E28
spurious wakeup | wait() returning without a notify; always recheck in a loop | L27
sprout method | add new logic as a new tested method called from old code | L37
SSE | server-sent events: server pushes text events over one HTTP response | L31
SSI | serialisable snapshot isolation: detects dangerous dependency patterns and aborts | E21
SSRF | server-side request forgery: tricking a server into fetching attacker-chosen URLs | L33
stack pointer | register holding the address of the top of the stack | L52
starvation | a job never gets the resource | E16
State Machine Safety | Raft: no two servers apply different commands at the same index | E24
State pattern | behaviour delegated to an object for the current state | L39
stemming | cutting words to a common stem (“running” → “run”) | E22
stop reason | why a model stopped: end of turn, max tokens, tool use | E11
stop word | very common word often dropped from indexes | E22
strangler fig | replace a system gradually, route by route, behind a facade | L37
strict 2PL | 2PL holding write locks until commit | E21
strong component | maximal set of nodes all reachable from each other | E03
structural sharing | new versions reuse unchanged parts of old ones | E08
suffix array | sorted starting positions of all suffixes | E02
symbolic link | file containing a path to another file | L53
system call | request from a program to the kernel, via a trap | L22 L52
technical debt | design shortcuts that make future change slower | L37
temperature | divides logits before softmax; higher = more random | E10
Template Method | base class fixes an algorithm's steps; subclasses fill some | L39
thrashing | constant paging because the working set exceeds memory | E16
time slice | how long a thread runs before the scheduler may switch | L22
TLA+ / TLC | specification language / its model checker | E27
TLB | cache of page-table translations; a miss means a page-table walk | E16
token | unit of text a model reads and writes | E10 E11
tolerant reader | client ignoring unknown fields so additive changes don't break it | L45 L59
tombstone | marker recording a deletion so merges don't resurrect data | E25
tool calling | model asks the app to run a named function with arguments | E11
top-p | sample only from the smallest set of tokens whose probability sums to p | E10
transactional outbox | write events to a DB table in the same transaction, publish later | L58
trap | switch into the kernel caused by an instruction (syscall, fault) | L52
treap | BST by key, heap by random priority | E01
Treiber stack | lock-free stack using CAS on the head | E07
trust anchor | root certificate a client trusts directly | E15
TTFT | time to first token of a streamed response | E11
TTL | time to live: how long an entry stays valid | L41 E17
tumbling / sliding window | fixed non-overlapping windows / overlapping windows | E26
turnaround time | completion time minus arrival time | E16
type checking | compiler step that checks every expression's type | L54
ubiquitous language | shared domain vocabulary used in code and conversation | L58
under-fetching | needing several requests for data one screen needs | L32
upsert | insert or, on key conflict, update | L36
validation set | data for tuning choices, separate from training and test | E09
value object | object equal by value, immutable, valid on creation | L58
VarHandle | Java handle for field/array access with chosen memory ordering | E07
varint | variable-length integer, 7 bits per byte | E14
vacuum | removing row versions no transaction can still see | E21
vectorised execution | operators process batches of values per call | E23
view | stored query used like a table | L34
VInt | Lucene variable-length integer | E22
Volcano model | iterator model: each operator pulls rows from children with next() | E20
wait-free | every thread finishes in a bounded number of steps | E07
waits-for graph | edge T1 → T2 if T1 waits for T2's lock; a cycle is a deadlock | E21
WasmGC | WebAssembly extension with garbage-collected structs and arrays | E19
watermark | estimate that no events older than it are still coming | E26
WebAssembly | portable bytecode format for browsers and other hosts | E19
webhook | provider calls your URL when an event happens | L32
WebSocket | full-duplex messages over one upgraded HTTP connection | L31
whiteout | marker file in an upper layer hiding a lower layer's file | E17
wire type | protobuf tag bits telling how to read the field's bytes | E14
work stealing | idle threads take tasks from other threads' queues | L28 E07
working set | pages a process is actively using | E16
wrap method | rename old method; new method with old name calls it plus new behaviour | L37
write skew | two transactions read overlapping data, write different rows, break an invariant | E21
zombie process | exited process whose parent hasn't collected its status | L53
ZigZag encoding | maps signed to unsigned so small negatives stay small | E14
zone map | min/max per block, used to skip blocks | E23
SIMD / lane | one instruction on many values; each value slot is a lane | E18
target (KMP) | platform a Kotlin Multiplatform module compiles for (JVM, JS, Wasm, native) | E19
nextIndex / matchIndex | Raft leader's per-follower next entry to send / highest entry known replicated | E24
sort-merge join | sort both inputs on the join key, then merge them in one pass | E20
coordinated omission | load generator waits for slow replies, so it skips the requests that would have queued | L46
congestion window | sender's estimate of how much data the network can hold in flight | E13
@Contended | JDK annotation padding a field onto its own cache line to avoid false sharing | E07
ECB mode | block cipher mode encrypting each block alone; equal blocks give equal ciphertext | E15
traceparent | W3C header carrying trace id, parent span id and flags between services | E28
offset (log) | position of a record in a partition; consumers commit the next one to read | E26
processing time | when the system handles an event, as opposed to when it happened | E26
fuzz corpus | saved inputs a fuzzer starts from and mutates | E27
hard link | another directory entry for the same inode | L53
"""
