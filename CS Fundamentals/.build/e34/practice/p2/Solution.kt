// Literals: +v is x_v, -v is "not x_v". Vertex 3c + p is literal p of clause c.
fun reduce(clauses: List<IntArray>): Array<BooleanArray> {
    val lits = clauses.flatMap { it.toList() }
    return Array(lits.size) { a ->
        BooleanArray(lits.size) { b -> a != b && (a / 3 == b / 3 || lits[a] == -lits[b]) }
    }
}

// An independent set never holds both x_v and -x_v (they're joined), so this is consistent.
fun assignmentFrom(clauses: List<IntArray>, chosen: Set<Int>, vars: Int): BooleanArray {
    val value = BooleanArray(vars + 1)
    for (a in chosen) {
        val lit = clauses[a / 3][a % 3]
        if (lit > 0) value[lit] = true
    }
    return value
}
