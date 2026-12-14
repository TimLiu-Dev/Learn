import kotlin.random.Random

typealias Row = Map<String, Any>

// ---------- data: wide-ish rows, as real tables have ----------
val rnd = Random(3)
val tables: Map<String, List<Map<String, Any>>> = mapOf(
    "members" to (0 until 10_000).map { mapOf("id" to it, "name" to "member$it", "city" to rnd.nextInt(100),
        "email" to "m$it@example.com", "joined" to 2000 + rnd.nextInt(26)) },
    "loans" to (0 until 200_000).map { mapOf("id" to it, "member_id" to rnd.nextInt(10_000),
        "book_id" to rnd.nextInt(5_000), "loaned" to 20_000 + rnd.nextInt(600), "returned" to rnd.nextInt(2)) })

// ---------- the logical plan from Part 1, plus a column list on Scan ----------
data class Pred(val col: String, val value: Any)                      // col = value
sealed interface Plan
data class Scan(val table: String, val alias: String) : Plan
data class Filter(val pred: Pred, val child: Plan) : Plan
data class Project(val cols: List<String>, val child: Plan) : Plan
data class Join(val left: Plan, val right: Plan, val leftCol: String, val rightCol: String) : Plan

fun aliases(p: Plan): Set<String> = when (p) {
    is Scan -> setOf(p.alias); is Filter -> aliases(p.child); is Project -> aliases(p.child)
    is Join -> aliases(p.left) + aliases(p.right)
}
fun alias(col: String) = col.substringBefore('.')

// ---------- rule 1: predicate pushdown. Filter above a Join moves to the side that owns its column ----------
fun pushDown(p: Plan): Plan = when (p) {
    is Filter -> when (val c = pushDown(p.child)) {
        is Join -> when (alias(p.pred.col)) {
            in aliases(c.left) -> c.copy(left = pushDown(Filter(p.pred, c.left)))
            in aliases(c.right) -> c.copy(right = pushDown(Filter(p.pred, c.right)))
            else -> Filter(p.pred, c)
        }
        else -> Filter(p.pred, c)
    }
    is Project -> Project(p.cols, pushDown(p.child))
    is Join -> Join(pushDown(p.left), pushDown(p.right), p.leftCol, p.rightCol)
    is Scan -> p
}

// ---------- rule 2: projection pruning. Each scan keeps only the columns someone above it uses ----------
fun used(p: Plan): Set<String> = when (p) {
    is Scan -> emptySet(); is Filter -> used(p.child) + p.pred.col; is Project -> used(p.child) + p.cols
    is Join -> used(p.left) + used(p.right) + p.leftCol + p.rightCol
}
fun prune(p: Plan, needed: Set<String> = used(p)): Plan = when (p) {
    is Scan -> Project(needed.filter { alias(it) == p.alias }.sorted(), p)
    is Filter -> Filter(p.pred, prune(p.child, needed))
    is Project -> Project(p.cols, prune(p.child, needed))
    is Join -> Join(prune(p.left, needed), prune(p.right, needed), p.leftCol, p.rightCol)
}

fun explain(p: Plan, d: Int = 0): String = "  ".repeat(d) + when (p) {
    is Scan -> "Scan ${p.table} AS ${p.alias}"
    is Filter -> "Filter ${p.pred.col} = ${p.pred.value}\n" + explain(p.child, d + 1)
    is Project -> "Project ${p.cols}\n" + explain(p.child, d + 1)
    is Join -> "Join ${p.leftCol} = ${p.rightCol}\n" + explain(p.left, d + 1) + "\n" + explain(p.right, d + 1)
}

// ---------- a materialising executor that counts what flows into joins ----------
var joinRowsIn = 0L; var joinValuesIn = 0L; var joinRowsOut = 0L
fun exec(p: Plan): List<Row> = when (p) {
    is Scan -> tables.getValue(p.table).map { r -> r.mapKeys { "${p.alias}.${it.key}" } }
    is Filter -> exec(p.child).filter { it[p.pred.col] == p.pred.value }
    is Project -> exec(p.child).map { r -> p.cols.associateWith { r.getValue(it) } }
    is Join -> {
        val l = exec(p.left); val r = exec(p.right)
        joinRowsIn += l.size + r.size; joinValuesIn += l.sumOf { it.size } + r.sumOf { it.size }
        val table = r.groupBy { it.getValue(p.rightCol) }                  // hash join
        l.flatMap { a -> table[a.getValue(p.leftCol)].orEmpty().map { a + it } }.also { joinRowsOut += it.size }
    }
}

fun report(title: String, plan: Plan): List<Row> {
    joinRowsIn = 0; joinValuesIn = 0; joinRowsOut = 0
    val rows = exec(plan)
    println("$title\n${explain(plan)}")
    println("  join read %,d rows (%,d values), produced %,d rows; result %,d rows\n"
        .format(joinRowsIn, joinValuesIn, joinRowsOut, rows.size))
    return rows
}

fun main() {
    // SELECT m.name, l.loaned FROM loans l JOIN members m ON l.member_id = m.id
    //  WHERE m.city = 7 AND l.returned = 0           (as Part 1's parser builds it)
    val naive: Plan = Project(listOf("m.name", "l.loaned"),
        Filter(Pred("l.returned", 0), Filter(Pred("m.city", 7),
            Join(Scan("loans", "l"), Scan("members", "m"), "l.member_id", "m.id"))))
    val before = report("BEFORE", naive)
    val after = report("AFTER pushdown + pruning", prune(pushDown(naive)))
    println("same result: ${before.toSet() == after.toSet()}")
}
