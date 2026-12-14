data class Edge(val a: String, val b: String, val va: Double, val vb: Double)   // a.x = b.y, with V(a.x) and V(b.y)

// Given: every ordering of the tables (L50 backtracking would write this by hand).
fun orders(names: List<String>): List<List<String>> =
    if (names.size <= 1) listOf(names) else names.flatMap { x -> orders(names - x).map { listOf(x) + it } }

// Given: the predicates joining table t to the tables already in the plan.
fun connecting(seen: List<String>, t: String, edges: List<Edge>) =
    edges.filter { (it.a in seen && it.b == t) || (it.b in seen && it.a == t) }

fun joinEstimate(left: Double, right: Double, on: List<Edge>): Double =
    TODO("left * right / max(va, vb) for each edge; no edges = cross product")

// rows: estimated rows of each table AFTER its own WHERE filters
fun cost(order: List<String>, rows: Map<String, Double>, edges: List<Edge>): Double =
    TODO("sum of the estimated sizes after each join, left to right")

fun cheapest(rows: Map<String, Double>, edges: List<Edge>): List<String> =
    TODO("the order with the lowest cost; ties go to the first one orders() gives")
