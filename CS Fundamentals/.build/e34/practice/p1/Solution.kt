// Graphs are adjacency matrices: adj[u][v] is true when u–v is an edge.

// S is independent exactly when V − S touches every edge, so sizes k and n − k go together.
fun isToVertexCover(n: Int, k: Int): Int = n - k

// Independent in G = pairwise non-adjacent in G = pairwise adjacent in the complement.
fun complement(adj: Array<BooleanArray>): Array<BooleanArray> =
    Array(adj.size) { u -> BooleanArray(adj.size) { v -> u != v && !adj[u][v] } }

// Every edge has an end in the cover, so no edge has both ends outside it.
fun independentFromCover(n: Int, cover: Set<Int>): Set<Int> = (0 until n).toSet() - cover
