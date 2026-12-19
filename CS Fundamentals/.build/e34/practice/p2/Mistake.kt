// The mistake: only the triangles. Without the x / -x edges, choosing one literal per clause is
// always possible, so every formula looks satisfiable.
fun reduce(clauses: List<IntArray>): Array<BooleanArray> {
    val n = 3 * clauses.size
    return Array(n) { a -> BooleanArray(n) { b -> a != b && a / 3 == b / 3 } }
}

fun assignmentFrom(clauses: List<IntArray>, chosen: Set<Int>, vars: Int): BooleanArray {
    val value = BooleanArray(vars + 1)
    for (a in chosen) {
        val lit = clauses[a / 3][a % 3]
        if (lit > 0) value[lit] = true
    }
    return value
}
