data class Edge(val a: String, val b: String, val va: Double, val vb: Double)   // a.x = b.y, with V(a.x) and V(b.y)

// Given: every ordering of the tables (L50 backtracking would write this by hand).
fun orders(names: List<String>): List<List<String>> =
    if (names.size <= 1) listOf(names) else names.flatMap { x -> orders(names - x).map { listOf(x) + it } }

// Given: the predicates joining table t to the tables already in the plan.
fun connecting(seen: List<String>, t: String, edges: List<Edge>) =
    edges.filter { (it.a in seen && it.b == t) || (it.b in seen && it.a == t) }

fun joinEstimate(left: Double, right: Double, on: List<Edge>): Double =
    on.fold(left * right) { est, e -> est / minOf(e.va, e.vb) }   // divides by the smaller V

// rows: estimated rows of each table AFTER its own WHERE filters
fun cost(order: List<String>, rows: Map<String, Double>, edges: List<Edge>): Double {
    var size = rows.getValue(order[0])
    var total = 0.0
    for (k in 1 until order.size) {
        size = joinEstimate(size, rows.getValue(order[k]), connecting(order.take(k), order[k], edges))
        total += size                                             // every intermediate result costs work
    }
    return total
}

fun cheapest(rows: Map<String, Double>, edges: List<Edge>): List<String> =
    orders(rows.keys.toList()).minBy { cost(it, rows, edges) }   // minBy keeps the first of equal costs
