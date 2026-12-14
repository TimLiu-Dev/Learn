// Both passes on the original graph: the first tree can swallow vertices from other components.
fun strongComponents(n: Int, edges: List<Pair<Int, Int>>): IntArray {
    val out = List(n) { mutableListOf<Int>() }
    for ((u, v) in edges) out[u] += v

    val seen = BooleanArray(n)
    val finished = mutableListOf<Int>()
    fun dfs1(v: Int) {
        seen[v] = true
        for (w in out[v]) if (!seen[w]) dfs1(w)
        finished += v
    }
    for (v in 0 until n) if (!seen[v]) dfs1(v)

    val id = IntArray(n) { -1 }
    var count = 0
    fun dfs2(v: Int) {
        id[v] = count
        for (w in out[v]) if (id[w] == -1) dfs2(w)
    }
    for (v in finished.asReversed()) if (id[v] == -1) { dfs2(v); count++ }
    return id
}
