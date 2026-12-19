// Make literal `lit` true: drop the clauses it satisfies, and delete -lit from the rest.
fun simplify(clauses: List<List<Int>>, lit: Int): List<List<Int>> =
    clauses.filter { lit !in it }.map { c -> c.filter { it != -lit } }

// The literals set true on the way to a solution, or null if there is none.
fun dpll(clauses: List<List<Int>>): List<Int>? {
    TODO("done? failed? a unit clause? otherwise branch on clauses[0][0]")
}
