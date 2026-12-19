// Literals: +v is x_v, -v is "not x_v". Vertex 3c + p is literal p of clause c.
fun reduce(clauses: List<IntArray>): Array<BooleanArray> {
    TODO("triangle inside each clause; an edge between x_v and -x_v wherever they occur")
}

fun assignmentFrom(clauses: List<IntArray>, chosen: Set<Int>, vars: Int): BooleanArray {
    TODO("make every chosen literal true; everything else false")
}
