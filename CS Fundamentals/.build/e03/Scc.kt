// Strong components with Kosaraju–Sharir, on a module dependency graph.
// An edge a -> b means "a depends on b".
val deps = linkedMapOf(
    "app" to listOf("ui", "billing"),
    "ui" to listOf("core", "theme"),
    "theme" to listOf("ui"),                 // cycle: ui <-> theme
    "billing" to listOf("payments"),
    "payments" to listOf("ledger"),
    "ledger" to listOf("billing", "core"),   // cycle: billing -> payments -> ledger -> billing
    "core" to listOf("util"),
    "util" to listOf(),
)

fun strongComponents(g: Map<String, List<String>>): List<List<String>> {
    // The reverse graph: every edge flipped.
    val rev = g.keys.associateWith { mutableListOf<String>() }
    for ((v, ws) in g) for (w in ws) rev.getValue(w) += v

    // Pass 1: DFS on the reverse graph, recording each vertex when it finishes (postorder).
    val seen = mutableSetOf<String>()
    val post = mutableListOf<String>()
    fun dfs1(v: String) {
        seen += v
        for (w in rev.getValue(v)) if (w !in seen) dfs1(w)
        post += v
    }
    for (v in g.keys) if (v !in seen) dfs1(v)

    // Pass 2: DFS on the original graph, starting points in reverse postorder.
    // Each DFS tree is exactly one strong component.
    seen.clear()
    val comps = mutableListOf<List<String>>()
    fun dfs2(v: String, comp: MutableList<String>) {
        seen += v
        comp += v
        for (w in g.getValue(v)) if (w !in seen) dfs2(w, comp)
    }
    for (v in post.asReversed()) if (v !in seen) comps += mutableListOf<String>().also { dfs2(v, it) }
    return comps
}

fun main() {
    val comps = strongComponents(deps)
    val id = HashMap<String, Int>()
    comps.forEachIndexed { i, c -> c.forEach { id[it] = i } }
    println("components, in the order found:")
    comps.forEachIndexed { i, c -> println("  C$i $c" + if (c.size > 1) "  <- cycle" else "") }

    // The condensation: one vertex per component, an edge wherever some edge crosses components.
    val dag = sortedSetOf<String>()
    for ((v, ws) in deps) for (w in ws) if (id[v] != id[w]) dag += "C${id[v]} -> C${id[w]}"
    println("condensation edges: $dag")
}
