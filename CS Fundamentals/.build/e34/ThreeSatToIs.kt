import java.util.Random

// A 3-CNF formula is a list of clauses; a literal is +v for x_v and -v for "not x_v" (v from 1).
// The reduction: one vertex per literal occurrence (vertex 3c + p is literal p of clause c),
// a triangle per clause, and an edge between every x_v and every -x_v. Ask for k = #clauses.
fun reduce(clauses: List<IntArray>): LongArray {
    val lits = clauses.flatMap { it.toList() }
    return LongArray(lits.size) { a ->
        var mask = 0L
        for (b in lits.indices) if (a != b && (a / 3 == b / 3 || lits[a] == -lits[b])) mask = mask or (1L shl b)
        mask
    }
}

// Mapping back: the chosen literals are all true (no x and -x both chosen); unmentioned variables are false.
fun assignmentFrom(clauses: List<IntArray>, set: Long, vars: Int): BooleanArray {
    val lits = clauses.flatMap { it.toList() }
    val value = BooleanArray(vars + 1)
    for (a in lits.indices) if (set shr a and 1L == 1L && lits[a] > 0) value[lits[a]] = true
    return value
}

fun satisfies(clauses: List<IntArray>, value: BooleanArray) = clauses.all { c -> c.any { (it > 0) == value[Math.abs(it)] } }

fun bruteForceSat(clauses: List<IntArray>, vars: Int) = (0 until (1 shl vars)).any { m ->
    satisfies(clauses, BooleanArray(vars + 1) { v -> v > 0 && m shr (v - 1) and 1 == 1 })
}

// Generic search for an independent set of size `need`. The bound: an independent set holds at most one
// vertex of any clique, so a greedy split of the candidates into cliques caps what's still possible.
fun cliqueBound(adj: LongArray, cand: Long): Int {
    var rest = cand; var count = 0
    while (rest != 0L) {
        val v = java.lang.Long.numberOfTrailingZeros(rest)
        var clique = 1L shl v
        var others = rest and adj[v]
        while (others != 0L) {
            val u = java.lang.Long.numberOfTrailingZeros(others)
            clique = clique or (1L shl u)
            others = others and adj[u]
        }
        rest = rest and clique.inv(); count++
    }
    return count
}

fun findIndependent(adj: LongArray, cand: Long, chosen: Long, need: Int): Long? {
    if (need == 0) return chosen
    if (cliqueBound(adj, cand) < need) return null
    val v = java.lang.Long.numberOfTrailingZeros(cand)
    val bit = 1L shl v
    return findIndependent(adj, cand and adj[v].inv() and bit.inv(), chosen or bit, need - 1)
        ?: findIndependent(adj, cand and bit.inv(), chosen, need)
}

fun show(c: IntArray) = c.joinToString(" ∨ ", "(", ")") { if (it > 0) "x$it" else "¬x${-it}" }

fun main() {
    val small = listOf(intArrayOf(1, 2, -3), intArrayOf(-1, 3, 4), intArrayOf(-2, -3, -4))
    val g = reduce(small)
    println(small.joinToString(" ∧ ") { show(it) })
    println("  graph: ${g.size} vertices, ${g.sumOf { java.lang.Long.bitCount(it) } / 2} edges, k = ${small.size}")
    val set = findIndependent(g, (1L shl g.size) - 1, 0L, small.size)!!
    val lits = small.flatMap { it.toList() }
    val chosen = (0 until g.size).filter { set shr it and 1L == 1L }.map { lits[it] }
    val value = assignmentFrom(small, set, 4)
    println("  independent set picks literals $chosen -> x1..x4 = ${(1..4).map { if (value[it]) 1 else 0 }}, satisfies: ${satisfies(small, value)}")

    val rnd = Random(36)
    var sat = 0; var agree = 0; var mapped = 0
    repeat(200) {
        val clauses = List(16) {
            val vs = (1..4).shuffled(rnd).take(3)
            IntArray(3) { p -> if (rnd.nextBoolean()) vs[p] else -vs[p] }
        }
        val truth = bruteForceSat(clauses, 4)
        val adj = reduce(clauses)
        val found = findIndependent(adj, (1L shl adj.size) - 1, 0L, clauses.size)
        if (truth) sat++
        if (truth == (found != null)) agree++
        if (found != null && satisfies(clauses, assignmentFrom(clauses, found, 4))) mapped++
    }
    println("200 random formulas, 4 variables, 16 clauses (48 vertices each):")
    println("  satisfiable by brute force: $sat, unsatisfiable: ${200 - sat}")
    println("  independent set of size 16 exists exactly when satisfiable: $agree of 200")
    println("  found sets that map back to satisfying assignments: $mapped of $sat")
}
