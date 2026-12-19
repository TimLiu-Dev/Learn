// Graphs are adjacency matrices: adj[u][v] is true when u–v is an edge.

// Independent set (G, k)  ->  vertex cover (G, ?)
fun isToVertexCover(n: Int, k: Int): Int {
    TODO("which cover size matches an independent set of size k?")
}

// Independent set (G, k)  ->  clique (complement of G, k)
fun complement(adj: Array<BooleanArray>): Array<BooleanArray> {
    TODO("u–v is an edge of the complement when u != v and u–v is not an edge of G")
}

// Mapping a solution back: a vertex cover of G gives an independent set of G.
fun independentFromCover(n: Int, cover: Set<Int>): Set<Int> {
    TODO("which vertices are independent?")
}
