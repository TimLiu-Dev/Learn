fun main() {
    val n = 4
    val edges = listOf(0 to 1, 1 to 2, 2 to 1, 2 to 3)
    val out = List(n) { v -> edges.filter { it.first == v }.map { it.second } }
    val rev = List(n) { v -> edges.filter { it.second == v }.map { it.first } }
    val seen = BooleanArray(n)
    val finished = mutableListOf<Int>()
    fun dfs1(v: Int) { seen[v] = true; for (w in rev[v]) if (!seen[w]) dfs1(w); finished += v }
    for (v in 0 until n) if (!seen[v]) dfs1(v)
    val id = IntArray(n) { -1 }
    var count = 0
    fun dfs2(v: Int) { id[v] = count; for (w in out[v]) if (id[w] == -1) dfs2(w) }
    for (v in finished.asReversed()) if (id[v] == -1) { dfs2(v); count++ }
    println(id.toList())
}
