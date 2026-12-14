// 2-SAT with strong components. Each talk is a variable: true = morning, false = afternoon.
// A clause "p|q" means p or q; "!" negates. Literal x is vertex 2i, its negation 2i + 1.
val talks = listOf("ann", "bo", "cy", "di")

fun lit(s: String): Int {
    val neg = s.startsWith("!")
    return 2 * talks.indexOf(s.removePrefix("!")) + if (neg) 1 else 0
}

// Kosaraju on vertices 0 until n; comp ids come out sinks first, as in Scc.kt.
fun components(n: Int, adj: List<List<Int>>): IntArray {
    val rev = List(n) { mutableListOf<Int>() }
    for (v in 0 until n) for (w in adj[v]) rev[w] += v
    val seen = BooleanArray(n)
    val post = mutableListOf<Int>()
    fun dfs1(v: Int) { seen[v] = true; for (w in rev[v]) if (!seen[w]) dfs1(w); post += v }
    for (v in 0 until n) if (!seen[v]) dfs1(v)
    val comp = IntArray(n) { -1 }
    var count = 0
    fun dfs2(v: Int) { comp[v] = count; for (w in adj[v]) if (comp[w] == -1) dfs2(w) }
    for (v in post.asReversed()) if (comp[v] == -1) { dfs2(v); count++ }
    return comp
}

fun solve(clauses: List<String>): BooleanArray? {
    val n = 2 * talks.size
    val adj = List(n) { mutableListOf<Int>() }
    for (c in clauses) {
        val (p, q) = c.split("|").map(::lit)
        adj[p xor 1] += q          // not p implies q
        adj[q xor 1] += p          // not q implies p
    }
    val comp = components(n, adj)
    if (talks.indices.any { comp[2 * it] == comp[2 * it + 1] }) return null   // x and !x in one component
    // Take x true when its component is found first: nearer the sinks, later in topological order.
    return BooleanArray(talks.size) { comp[2 * it] < comp[2 * it + 1] }
}

fun satisfies(a: BooleanArray, clauses: List<String>) = clauses.all { c ->
    c.split("|").any { s -> a[talks.indexOf(s.removePrefix("!"))] != s.startsWith("!") }
}

fun bruteForce(clauses: List<String>) = (0 until (1 shl talks.size)).any { mask ->
    satisfies(BooleanArray(talks.size) { (mask shr it) and 1 == 1 }, clauses)
}

fun report(name: String, clauses: List<String>) {
    val a = solve(clauses)
    val shown = a?.let { talks.indices.joinToString { i -> talks[i] + "=" + if (a[i]) "am" else "pm" } } ?: "unsatisfiable"
    val ok = if (a == null) !bruteForce(clauses) else satisfies(a, clauses)
    println("$name: $shown  (checked: $ok)")
}

fun main() {
    val week = listOf("ann|bo", "!ann|!bo", "bo|cy", "cy|di", "!cy|!di", "!bo|di")
    report("week 1", week)
    report("week 2", week + "bo|di" + "!bo|!di")   // now Bo and Di must differ too
}
