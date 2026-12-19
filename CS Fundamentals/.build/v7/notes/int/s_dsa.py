from lib import *
core=[
sec('Bounds &amp; sorting limits (%s, %s, %s)'%(L(16),L(18),L(19)),[
 ('O · Ω · Θ','upper · lower · tight bound on a growth rate'),
 ('Cases ≠ bounds ★','best / worst / average pick the inputs; each case has its own O, Ω, Θ'),
 ('Comparison sort','Ω(n log n) worst case: the decision tree has n! leaves, height ≥ lg n!'),
 ('Counting sort','O(n + k) for keys in <code>0..k-1</code>; stable; compares nothing'),
 ('Radix sort','stable counting sort per digit, least significant first: O(d·(n + k))'),
 ('Hash flooding ★','crafted colliding keys → O(n) per op; JDK bins become trees, O(log n)'),
],'<a href="https://algs4.cs.princeton.edu/23quicksort/"><em>Algorithms</em> §2.3</a> (lower bound) · <a href="https://algs4.cs.princeton.edu/51radix/">§5.1</a> · CLRS ch. 3, 8'),
sec('Balancing, cycles &amp; sequenced collections (%s, %s)'%(L(20),L(21)),[
 ('Rotation','O(1) relink of 3 pointers: keeps BST order, moves one level of height'),
 ('AVL invariant','child heights differ by ≤ 1 → h ≤ 1.44 lg n'),
 ('Red-black invariant','no red node has a red child; same black count on every path → h ≤ 2 lg(n+1)'),
 ('RB insert','recolour up the tree + at most 2 rotations'),
 ('Three-colour DFS','white unseen · gray on the stack · black finished; edge to gray = cycle ★'),
 ('Sequenced (JDK 21)','<code>getFirst</code> · <code>getLast</code> · <code>addFirst</code> · <code>reversed()</code> on List, Deque, LinkedHashSet/Map'),
],'<a href="https://openjdk.org/jeps/431">JEP 431</a> · CLRS ch. 13, 20 · <a href="https://algs4.cs.princeton.edu/33balanced/">algs4 §3.3</a>'),
sec('Prefix sums (%s)'%L(50),[
 ('Build','<code>p[0] = 0</code>, <code>p[i+1] = p[i] + a[i]</code>: O(n) once'),
 ('Range sum','<code>a[l..r)</code> = <code>p[r] - p[l]</code>: O(1) per query'),
 ('Count sum = k','map of prefix sums seen, start <code>{0: 1}</code>; add <code>count[p - k]</code>: O(n), negatives OK ★'),
 ('Rolling hash (optional)','Rabin–Karp: update the window hash in O(1); confirm every hash match ★'),
],'L50 · <a href="https://algs4.cs.princeton.edu/53substring/">algs4 §5.3</a> (Rabin–Karp)'),
]
elect=[
sec('Balanced trees (%s)'%E(1),[
 ('Balance factor','h(left) − h(right) ∈ {−1, 0, 1}'),
 ('AVL fixes','LL → rotate right · RR → rotate left · LR / RL → rotate child, then node'),
 ('LLRB','right red → <code>rotateLeft</code> · two reds in a row → <code>rotateRight</code> · red pair → <code>flipColors</code>'),
 ('≡ 2-3 tree','red link = glued 3-node; flip = split a 4-node; h ≤ 2 lg n'),
 ('TreeMap','CLR red-black with parent pointers; 1M sorted keys: h 37 vs AVL/LLRB 20'),
 ('Treap','BST on keys + heap on random priorities: expected O(log n)'),
 ('Test it','invariant checker after every op + differential test vs <code>TreeMap</code>'),
],'<a href="https://algs4.cs.princeton.edu/33balanced/">algs4 §3.3</a> · <a href="https://www.cs.princeton.edu/~rs/talks/LLRB/LLRB.pdf">Sedgewick 2008</a> · CLRS ch. 13'),
part('e02.html'),
sec('Advanced graphs (%s)'%E(3),[
 ('Kosaraju–Sharir','reverse postorder of Gᴿ, then DFS G in that order; each tree = one SCC; O(V+E)'),
 ('Condensation','one node per strong component: always a DAG'),
 ('2-SAT','a∨b → ¬a→b, ¬b→a; unsatisfiable iff x, ¬x in one SCC'),
 ('A*','f = g + h; admissible h (never overestimates) → optimal; consistent → no reopening'),
 ('Floyd–Warshall','Θ(V³), <code>k</code> loop outermost ★; <code>d[v][v] &lt; 0</code> → negative cycle'),
 ('Edmonds–Karp','augment along BFS paths in the residual graph: O(VE²)'),
 ('Max-flow = min-cut','min cut = edges from residual-reachable set to the rest'),
 ('Bipartite matching','s→L→R→t, capacity 1 each: max flow = max matching'),
],'<a href="https://algs4.cs.princeton.edu/42digraph/">algs4 §4.2</a> · <a href="https://algs4.cs.princeton.edu/64maxflow/">§6.4</a> · CLRS ch. 23, 24'),
part('e04.html'),
sec('Randomised &amp; streaming (%s)'%E(5),[
 ('Quickselect','random pivot, recurse one side: expected O(n), worst O(n²)'),
 ('Reservoir (Algorithm R)','keep first k; item i: <code>j = nextInt(i + 1)</code>, replace slot j if j &lt; k'),
 ('Check randomness','chi-square of bucket counts vs expected'),
 ('Skip list','towers with p = ½: expected O(log n); <code>ConcurrentSkipListMap</code>'),
 ('Count-min','w = ⌈e/ε⌉, d = ⌈ln 1/δ⌉; estimate = min of rows; never under ★'),
 ('HyperLogLog','m = 2ᵇ registers, error ≈ 1.04/√m; merge = per-register max'),
],'CLRS §9.2 · <a href="https://dl.acm.org/doi/10.1145/3147.3165">Vitter 1985</a> · <a href="https://algo.inria.fr/flajolet/Publications/FlFuGaMe07.pdf">Flajolet et al. 2007</a>'),
sec('Compression (%s)'%E(6),[
 ('Entropy floor','H = −Σ p·lg p bits/symbol: no lossless code beats it on average'),
 ('Huffman','min-heap; merge the two lightest until one tree: optimal prefix code'),
 ('Canonical codes','send only lengths; codes assigned in (length, symbol) order'),
 ('LZ77','(distance, length) back-reference into a sliding window'),
 ('Overlap ★','length &gt; distance: copy byte by byte, not <code>arraycopy</code>'),
 ('DEFLATE','LZ77 (32 KiB window) + Huffman; gzip = header + DEFLATE + CRC-32 + size'),
 ('CRIME / BREACH ★','secret + attacker text compressed together: length leaks the secret'),
],'<a href="https://www.rfc-editor.org/rfc/rfc1951">RFC 1951</a> §3.2.2 · <a href="https://www.rfc-editor.org/rfc/rfc1952">RFC 1952</a>'),
sec('Persistent structures (%s)'%E(8),[
 ('Persistent update','copy the path to the change, share the rest: O(log n) new nodes'),
 ('Structural sharing','old and new versions both stay valid and immutable'),
 ('HAMT','5 hash bits per level + bitmap; slot = <code>bitCount(bitmap &amp; (bit - 1))</code>'),
],'<a href="https://lampwww.epfl.ch/papers/idealhashtrees.pdf">Bagwell HAMT</a> · Okasaki, <em>Purely Functional Data Structures</em>'),
]
apply('data-structures-and-algorithms.html',core,elect,kicker_add=', plus electives '+', '.join(E(i) for i in (1,2,3,4,5,6,8)))
