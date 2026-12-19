fun isToVertexCover(n: Int, k: Int): Int = n - k

// The mistake: flipping every entry, the diagonal included, gives every vertex a self-loop.
fun complement(adj: Array<BooleanArray>): Array<BooleanArray> =
    Array(adj.size) { u -> BooleanArray(adj.size) { v -> !adj[u][v] } }

fun independentFromCover(n: Int, cover: Set<Int>): Set<Int> = (0 until n).toSet() - cover
