import kotlin.random.Random

typealias R = Map<String, Int>                               // "m.city" -> 7

// ---------- data: members live in cities, every city is in exactly ONE country ----------
val rnd = Random(7)
val members: List<R> = (0 until 10_000).map { val city = rnd.nextInt(100)
    mapOf("m.id" to it, "m.city" to city, "m.country" to city % 10) }
val books: List<R> = (0 until 5_000).map { mapOf("b.id" to it, "b.genre" to rnd.nextInt(20)) }
val loans: List<R> = (0 until 200_000).map {
    mapOf("l.id" to it, "l.member_id" to rnd.nextInt(10_000), "l.book_id" to rnd.nextInt(5_000)) }
val tables = mapOf("m" to members, "b" to books, "l" to loans)

// ---------- ANALYZE: the only statistics we keep ----------
val rowCount = tables.mapValues { it.value.size }
val distinct: Map<String, Int> = tables.values.flatMap { rows ->
    rows.first().keys.map { col -> col to rows.map { it.getValue(col) }.toSet().size } }.toMap()

data class Eq(val col: String, val value: Int)                // col = value
data class JoinOn(val a: String, val b: String)               // a = b
fun alias(col: String) = col.substringBefore('.')

// selectivity of col = v is 1 / V(col): assumes every value is equally common (uniformity)
fun estimateFilter(t: String, preds: List<Eq>): Double =       // AND = multiply (independence)
    preds.filter { alias(it.col) == t }.fold(rowCount.getValue(t).toDouble()) { n, p -> n / distinct.getValue(p.col) }
fun actualFilter(t: String, preds: List<Eq>): List<R> =
    tables.getValue(t).filter { row -> preds.filter { alias(it.col) == t }.all { row[it.col] == it.value } }

// ---------- join order: try every permutation, estimate, keep the cheapest ----------
fun estimateOrder(order: List<String>, preds: List<Eq>, joins: List<JoinOn>): List<Double> {
    var est = estimateFilter(order[0], preds); val seen = mutableSetOf(order[0]); val sizes = mutableListOf<Double>()
    for (t in order.drop(1)) {
        val on = joins.filter { (alias(it.a) in seen && alias(it.b) == t) || (alias(it.b) in seen && alias(it.a) == t) }
        est = est * estimateFilter(t, preds) /                 // no predicate at all = cross product
            on.fold(1.0) { d, j -> d * maxOf(distinct.getValue(j.a), distinct.getValue(j.b)) }
        seen += t; sizes += est
    }
    return sizes                                               // estimated rows after each join
}

fun runOrder(order: List<String>, preds: List<Eq>, joins: List<JoinOn>): List<Int> {
    var cur = actualFilter(order[0], preds); val seen = mutableSetOf(order[0]); val sizes = mutableListOf<Int>()
    for (t in order.drop(1)) {
        val right = actualFilter(t, preds)
        val on = joins.filter { (alias(it.a) in seen && alias(it.b) == t) || (alias(it.b) in seen && alias(it.a) == t) }
            .map { if (alias(it.a) == t) JoinOn(it.b, it.a) else it }          // (left col, right col)
        cur = if (on.isEmpty()) cur.flatMap { l -> right.map { r -> l + r } } // cross product
        else {
            val table = right.groupBy { it.getValue(on[0].b) }                 // hash join on the first key
            cur.flatMap { l -> table[l.getValue(on[0].a)].orEmpty().map { l + it } }
                .filter { row -> on.drop(1).all { row[it.a] == row[it.b] } }   // any other keys
        }
        seen += t; sizes += cur.size
    }
    return sizes
}

fun <T> permutations(xs: List<T>): List<List<T>> =
    if (xs.size <= 1) listOf(xs) else xs.flatMap { x -> permutations(xs - x).map { listOf(x) + it } }

fun main() {
    println("ANALYZE: rows $rowCount")
    println("  distinct: " + distinct.filterKeys { !it.endsWith(".id") || it == "m.id" })

    println("\n1. single-table estimates (rows)")
    val city = Eq("m.city", 7); val country = Eq("m.country", 7); val genre = Eq("b.genre", 3)
    for ((label, t, ps) in listOf(Triple("m.city = 7", "m", listOf(city)), Triple("b.genre = 3", "b", listOf(genre)),
                                  Triple("m.city = 7 AND m.country = 7", "m", listOf(city, country)))) {
        println("  %-30s estimate %6.0f   actual %5d".format(label, estimateFilter(t, ps), actualFilter(t, ps).size))
    }

    println("\n2. join order for m JOIN l JOIN b WHERE m.city = 7 AND b.genre = 3")
    val preds = listOf(city, genre)
    val joins = listOf(JoinOn("l.member_id", "m.id"), JoinOn("l.book_id", "b.id"))
    val ranked = permutations(listOf("m", "l", "b")).map { it to estimateOrder(it, preds, joins) }
        .sortedBy { it.second.sum() }
    for ((order, est) in ranked) {
        val actual = runOrder(order, preds, joins)
        println("  %-9s estimated %-18s cost %8.0f   actual %s".format(order.joinToString(" "),
            est.map { "%.0f".format(it) }, est.sum(), actual))
    }
    println("  chosen: ${ranked.first().first.joinToString(" ")}")

    println("\n3. members(city = 7 AND country = 7) JOIN loans: which algorithm?")
    // SQLite's rule for a query-time index: only build one if the lookup will run more than log N times.
    fun choose(estOuter: Double) = if (estOuter > Math.log(loans.size.toDouble()) / Math.log(2.0)) "hash join" else "nested loop"
    val outer = actualFilter("m", listOf(city, country))
    fun nestedLoop() = outer.sumOf { m -> loans.count { it["l.member_id"] == m["m.id"] } }
    fun hashJoin(): Int { val t = outer.groupBy { it.getValue("m.id") }; return loans.sumOf { t[it["l.member_id"]]?.size ?: 0 } }
    for ((label, est) in listOf("independence estimate" to estimateFilter("m", listOf(city, country)),
                                "true count" to outer.size.toDouble())) {
        val algo = choose(est)
        repeat(2) { if (algo == "hash join") hashJoin() else nestedLoop() }             // warm-up
        val t0 = System.nanoTime()
        val rows = if (algo == "hash join") hashJoin() else nestedLoop()
        println("  %-22s %4.0f rows -> %-11s %5d rows in %6.1f ms".format(label, est, algo, rows, (System.nanoTime() - t0) / 1e6))
    }
}
