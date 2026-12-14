// SQL text -> tokens -> logical plan -> physical operators (open/next/close).
typealias Row = Map<String, Any>   // "b.title" -> "Dune"

// ---------- data: two tiny in-memory tables ----------
val tables: Map<String, List<Map<String, Any>>> = mapOf(
    "authors" to listOf(
        mapOf("id" to 1, "name" to "Le Guin"), mapOf("id" to 2, "name" to "Herbert"),
        mapOf("id" to 3, "name" to "Jemisin")),
    "books" to listOf(
        mapOf("id" to 10, "title" to "Dune", "author_id" to 2, "year" to 1965),
        mapOf("id" to 11, "title" to "The Dispossessed", "author_id" to 1, "year" to 1974),
        mapOf("id" to 12, "title" to "The Fifth Season", "author_id" to 3, "year" to 2015),
        mapOf("id" to 13, "title" to "Lavinia", "author_id" to 1, "year" to 2008)))

// ---------- 1. tokens ----------
fun tokenize(sql: String): List<String> =
    Regex("""\s*([A-Za-z_][\w.]*|\d+|'[^']*'|<=|>=|[=<>,*])""").findAll(sql)
        .map { it.groupValues[1] }.toList()

// ---------- 2. logical plan: WHAT to compute ----------
data class Pred(val col: String, val op: String, val value: Any)   // b.year >= 2000

sealed interface Logical
data class Scan(val table: String, val alias: String) : Logical
data class Filter(val pred: Pred, val child: Logical) : Logical
data class Project(val cols: List<String>, val child: Logical) : Logical
data class Join(val left: Logical, val right: Logical, val leftCol: String, val rightCol: String) : Logical

class Parser(private val t: List<String>) {
    private var i = 0
    private fun next() = t[i++]
    private fun expect(word: String) = check(next().equals(word, true)) { "expected $word at token ${i - 1}" }
    private fun peekIs(word: String) = i < t.size && t[i].equals(word, true)
    private fun literal(s: String): Any = if (s.startsWith("'")) s.trim('\'') else s.toInt()

    fun parse(): Logical {
        expect("SELECT")
        val cols = mutableListOf(next())
        while (peekIs(",")) { next(); cols += next() }
        expect("FROM")
        var plan: Logical = Scan(next(), next())
        if (peekIs("JOIN")) {
            next(); val right = Scan(next(), next())
            expect("ON"); val l = next(); expect("="); val r = next()
            plan = Join(plan, right, l, r)
        }
        if (peekIs("WHERE")) {
            do {
                next()                                  // WHERE, then each AND
                plan = Filter(Pred(next(), next(), literal(next())), plan)
            } while (peekIs("AND"))
        }
        return Project(cols, plan)          // projection always on top
    }
}

fun explain(p: Logical, depth: Int = 0): String = "  ".repeat(depth) + when (p) {
    is Scan -> "Scan ${p.table} AS ${p.alias}"
    is Filter -> "Filter ${p.pred.col} ${p.pred.op} ${p.pred.value}\n" + explain(p.child, depth + 1)
    is Project -> "Project ${p.cols}\n" + explain(p.child, depth + 1)
    is Join -> "Join ${p.leftCol} = ${p.rightCol}\n" + explain(p.left, depth + 1) + "\n" + explain(p.right, depth + 1)
}

// ---------- 3. physical operators: HOW, one row per next() ----------
interface Operator { fun open(); fun next(): Row?; fun close() }

class SeqScan(private val table: String, private val alias: String) : Operator {
    private var it: Iterator<Map<String, Any>> = emptyList<Map<String, Any>>().iterator()
    var pulled = 0
    override fun open() { it = tables.getValue(table).iterator() }
    override fun next(): Row? {
        if (!it.hasNext()) return null
        pulled++
        return it.next().mapKeys { (k, _) -> "$alias.$k" }        // qualify names: id -> b.id
    }
    override fun close() {}
}

@Suppress("UNCHECKED_CAST")
fun test(p: Pred, row: Row): Boolean {
    val c = (row.getValue(p.col) as Comparable<Any>).compareTo(p.value)
    return when (p.op) { "=" -> c == 0; "<" -> c < 0; ">" -> c > 0; "<=" -> c <= 0; ">=" -> c >= 0
        else -> error("bad op ${p.op}") }
}

class FilterOp(private val pred: Pred, private val child: Operator) : Operator {
    override fun open() = child.open()
    override fun next(): Row? {
        while (true) {
            val row = child.next() ?: return null
            if (test(pred, row)) return row
        }
    }
    override fun close() = child.close()
}

class ProjectOp(private val cols: List<String>, private val child: Operator) : Operator {
    override fun open() = child.open()
    override fun next(): Row? = child.next()?.let { row -> cols.associateWith { row.getValue(it) } }
    override fun close() = child.close()
}

// Simple nested loop: re-open the inner side for every outer row.
class NestedLoopJoinOp(private val outer: Operator, private val inner: Operator,
                       private val outerCol: String, private val innerCol: String) : Operator {
    private var current: Row? = null
    override fun open() { outer.open(); current = null }
    override fun next(): Row? {
        while (true) {
            if (current == null) {
                current = outer.next() ?: return null
                inner.open()
            }
            val r = inner.next()
            if (r == null) { current = null; continue }
            if (current!!.getValue(outerCol) == r.getValue(innerCol)) return current!! + r
        }
    }
    override fun close() { outer.close(); inner.close() }
}

val scans = mutableListOf<SeqScan>()
fun physical(p: Logical): Operator = when (p) {
    is Scan -> SeqScan(p.table, p.alias).also { scans += it }
    is Filter -> FilterOp(p.pred, physical(p.child))
    is Project -> ProjectOp(p.cols, physical(p.child))
    is Join -> NestedLoopJoinOp(physical(p.left), physical(p.right), p.leftCol, p.rightCol)
}

fun run(sql: String) {
    println("SQL: $sql")
    println("tokens: ${tokenize(sql)}")
    val logical = Parser(tokenize(sql)).parse()
    println(explain(logical))
    scans.clear()
    val root = physical(logical)
    root.open()
    while (true) println("  -> " + (root.next() ?: break))
    root.close()
    println("rows pulled from scans: ${scans.map { it.pulled }}\n")
}

fun main() {
    run("SELECT b.title, b.year FROM books b WHERE b.year >= 2000")
    run("SELECT b.title, a.name FROM books b JOIN authors a ON b.author_id = a.id WHERE a.name = 'Le Guin'")
}
