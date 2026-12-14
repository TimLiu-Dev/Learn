// A component id for each vertex 0 until n, numbered sinks first: an edge u -> v has id[u] >= id[v].
fun strongComponents(n: Int, edges: List<Pair<Int, Int>>): IntArray {
    val out = List(n) { mutableListOf<Int>() }
    val rev = List(n) { mutableListOf<Int>() }
    for ((u, v) in edges) { out[u] += v; rev[v] += u }
    TODO("pass 1: DFS on rev, record finish order; pass 2: DFS on out in reverse finish order, one id per tree")
}
