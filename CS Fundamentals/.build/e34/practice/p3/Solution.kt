// Make literal `lit` true: drop the clauses it satisfies, and delete -lit from the rest.
fun simplify(clauses: List<List<Int>>, lit: Int): List<List<Int>> =
    clauses.filter { lit !in it }.map { c -> c.filter { it != -lit } }

// The literals set true on the way to a solution, or null if there is none.
fun dpll(clauses: List<List<Int>>): List<Int>? {
    if (clauses.isEmpty()) return emptyList()                 // every clause satisfied
    if (clauses.any { it.isEmpty() }) return null             // a clause with no way left to be true
    val unit = clauses.firstOrNull { it.size == 1 }
    if (unit != null) return dpll(simplify(clauses, unit[0]))?.let { listOf(unit[0]) + it }   // forced: no branch
    val lit = clauses[0][0]
    dpll(simplify(clauses, lit))?.let { return listOf(lit) + it }
    return dpll(simplify(clauses, -lit))?.let { listOf(-lit) + it }
}
