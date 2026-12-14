// A component id for each vertex 0 until n, numbered sinks first: an edge u -> v has id[u] >= id[v].
fun strongComponents(n: Int, edges: List<Pair<Int, Int>>): IntArray {
    val out = List(n) { mutableListOf<Int>() }
    val rev = List(n) { mutableListOf<Int>() }
    for ((u, v) in edges) { out[u] += v; rev[v] += u }

    val seen = BooleanArray(n)
    val finished = mutableListOf<Int>()
    fun dfs1(v: Int) {                       // pass 1, on the reverse graph
        seen[v] = true
        for (w in rev[v]) if (!seen[w]) dfs1(w)
        finished += v                        // postorder
    }
    for (v in 0 until n) if (!seen[v]) dfs1(v)

    val id = IntArray(n) { -1 }
    var count = 0
    fun dfs2(v: Int) {                       // pass 2, on the original graph
        id[v] = count
        for (w in out[v]) if (id[w] == -1) dfs2(w)
    }
    for (v in finished.asReversed()) if (id[v] == -1) { dfs2(v); count++ }
    return id
}
