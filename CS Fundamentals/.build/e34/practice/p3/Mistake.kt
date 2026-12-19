// Make literal `lit` true: drop the clauses it satisfies, and delete -lit from the rest.
fun simplify(clauses: List<List<Int>>, lit: Int): List<List<Int>> =
    clauses.filter { lit !in it }.map { c -> c.filter { it != -lit } }

// The mistake: no backtracking. If "lit true" fails, it gives up instead of trying "lit false".
fun dpll(clauses: List<List<Int>>): List<Int>? {
    if (clauses.isEmpty()) return emptyList()
    if (clauses.any { it.isEmpty() }) return null
    val unit = clauses.firstOrNull { it.size == 1 }
    if (unit != null) return dpll(simplify(clauses, unit[0]))?.let { listOf(unit[0]) + it }
    val lit = clauses[0][0]
    return dpll(simplify(clauses, lit))?.let { listOf(lit) + it }
}
