from lib import *
core=[
sec('Views, paging &amp; upserts (L34, L35, L36)',[
 ('View','<code>CREATE VIEW v AS SELECT …</code>: a named query, no stored data'),
 ('Crow’s foot','<code>|</code> one · <code>○</code> zero · <code>&lt;</code> many; read the mark at the far end'),
 ('Keyset paging','<code>WHERE (t, id) &lt; (?, ?) ORDER BY t DESC, id DESC LIMIT n</code>: index seek'),
 ('OFFSET ★','reads and drops k rows: slower on every page; rows shift under you'),
 ('Upsert','<code>INSERT … ON CONFLICT(email) DO UPDATE SET n = excluded.n</code>'),
 ('INSERT OR REPLACE ★','deletes then inserts: new rowid, unset columns reset, delete cascades fire'),
 ('Job queue','PostgreSQL <code>FOR UPDATE SKIP LOCKED LIMIT 1</code>; SQLite has none'),
],L(34)+' · '+L(35)+' · '+L(36)+' · <a href="https://www.sqlite.org/lang_upsert.html">SQLite UPSERT</a> · <a href="https://www.postgresql.org/docs/current/sql-select.html#SQL-FOR-UPDATE-SHARE">PostgreSQL FOR UPDATE</a>'),
sec('Full-text search (L56)',[
 ('Inverted index','term → postings list (doc ids, positions)'),
 ('SQLite FTS5','<code>CREATE VIRTUAL TABLE t USING fts5(title, body)</code>'),
 ('Query','<code>WHERE t MATCH \'cat AND dog\' ORDER BY rank</code> (BM25)'),
 ('vs <code>LIKE \'%x%\'</code> ★','LIKE scans every row; FTS looks terms up'),
],L(56)+' · <a href="https://www.sqlite.org/fts5.html">SQLite FTS5</a>'),
]
elect=[
sec('Query engines (%s)'%E(20),[
 ('Plans','logical (what) → physical (how: join kind, index, order)'),
 ('Volcano','<code>open/next/close</code>; rows pulled one at a time from the root'),
 ('Pipeline breaker','sort, hash-join build, aggregate: must read all input first'),
 ('Joins','hash: build small side, probe big, O(N+M) · INLJ: index lookup per outer row'),
 ('Selectivity','fraction of rows kept; <code>col = ?</code> ≈ 1/V(col)'),
 ('Join estimate','N<sub>R</sub>·N<sub>S</sub> / max(V(R,a), V(S,a))'),
 ('SQLite','no index for a join → builds an automatic (temporary) index'),
],'<a href="https://15445.courses.cs.cmu.edu/">CMU 15-445</a> · <a href="https://www.sqlite.org/optoverview.html#autoindex">SQLite automatic indexes</a>'),
sec('Concurrency control (%s)'%E(21),[
 ('Locks','S + S compatible; X conflicts with everything'),
 ('Strict 2PL','hold every lock to commit → serialisable, no cascading aborts'),
 ('Deadlock','cycle in the waits-for graph → abort a victim'),
 ('Snapshot isolation','read the snapshot at start; first committer wins on the same row'),
 ('Write skew ★','both read overlap, write different rows, both commit: invariant broken'),
 ('SSI','track rw-antidependencies; pivot (in + out) → abort'),
 ('Retry','PostgreSQL SERIALIZABLE: SQLSTATE <code>40001</code> → rerun the whole txn'),
],'<a href="https://www.postgresql.org/docs/current/transaction-iso.html">PostgreSQL isolation</a> · <a href="https://drkp.net/papers/ssi-vldb12.pdf">Ports &amp; Grittner 2012</a>'),
sec('Search engines (%s)'%E(22),[
 ('Analyzer','char filters → tokenizer → token filters (lowercase, stop words, stem); same at query ★'),
 ('BM25','idf · tf(k1+1) / (tf + k1(1 − b + b·dl/avgdl)); k1 = 1.2, b = 0.75'),
 ('Metrics','P@k = relevant in top k / k · nDCG = DCG / ideal DCG'),
 ('Postings','doc-id gaps as VInts; skip pointers every 128 docs'),
 ('Index = LSM','immutable segments, merged in the background; deletes are bitmaps'),
],'<a href="https://nlp.stanford.edu/IR-book/">Manning et al., <em>IR</em></a> · <a href="https://lucene.apache.org/core/">Lucene</a>'),
sec('Columnar &amp; analytics (%s)'%E(23),[
 ('OLTP vs OLAP','few rows, all columns · many rows, few columns → store by column'),
 ('Encodings','dictionary · RLE · bit-packing · frame of reference'),
 ('Zone map','min/max per block: skip blocks the filter can’t match'),
 ('Parquet','file → row groups → column chunks → pages; footer metadata'),
 ('Vectorised','~1,024-value batches + selection vector; late materialisation'),
],'<a href="https://parquet.apache.org/docs/file-format/">Parquet format</a> · <a href="https://www.cidrdb.org/cidr2005/papers/P19.pdf">MonetDB/X100</a>'),
]
apply('databases.html',core,elect,kicker_add=', plus electives '+', '.join(E(i) for i in (20,21,22,23)))
