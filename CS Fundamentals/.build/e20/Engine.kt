import java.io.File
import java.nio.file.Files
import kotlin.random.Random

typealias Row = Map<String, Any>

// ===== 0. data: three CSV files, written once with a seed =====
fun writeCsvs(dir: File) {
    val rnd = Random(2026)
    val countries = listOf("Norway", "Nigeria", "Japan", "Chile", "Canada", "India", "Italy", "Kenya")
    val genres = listOf("poetry", "fantasy", "history", "crime", "science")
    File(dir, "authors.csv").printWriter().use { w -> w.println("id,name,country")
        for (i in 1..200) w.println("$i,author$i,${countries[rnd.nextInt(countries.size)]}") }
    File(dir, "books.csv").printWriter().use { w -> w.println("id,title,author_id,genre,year")
        for (i in 1..5_000) w.println("$i,book$i,${1 + rnd.nextInt(200)},${genres[rnd.nextInt(genres.size)]},${1990 + rnd.nextInt(36)}") }
    File(dir, "loans.csv").printWriter().use { w -> w.println("id,book_id,year")
        for (i in 1..50_000) w.println("$i,${1 + rnd.nextInt(5_000)},${2015 + rnd.nextInt(12)}") }
}

fun loadCsv(file: File): List<Map<String, Any>> {
    val lines = file.readLines()
    val header = lines.first().split(",")
    return lines.drop(1).map { line ->
        header.zip(line.split(",")).associate { (k, v) -> k to (v.toIntOrNull() ?: v) } }
}

// ===== 1. parse: SELECT cols FROM t a [JOIN t a ON x = y]... [WHERE col op literal [AND ...]] =====
data class Pred(val col: String, val op: String, val value: Any)
data class JoinOn(val a: String, val b: String)
data class Query(val cols: List<String>, val tables: Map<String, String>, val joins: List<JoinOn>, val preds: List<Pred>)

fun parse(sql: String): Query {
    val t = Regex("""\s*([A-Za-z_][\w.]*|\d+|'[^']*'|<=|>=|[=<>,])""").findAll(sql).map { it.groupValues[1] }.toList()
    var i = 0
    fun next() = t[i++]
    fun expect(w: String) = check(next().equals(w, true)) { "expected $w at token ${i - 1}" }
    fun peekIs(w: String) = i < t.size && t[i].equals(w, true)
    expect("SELECT")
    val cols = mutableListOf(next()); while (peekIs(",")) { next(); cols += next() }
    expect("FROM")
    val tables = linkedMapOf<String, String>(); val joins = mutableListOf<JoinOn>(); val preds = mutableListOf<Pred>()
    next().let { tables[next()] = it }                                   // alias -> table name
    while (peekIs("JOIN")) {
        next(); next().let { tables[next()] = it }
        expect("ON"); val a = next(); expect("="); joins += JoinOn(a, next())
    }
    if (peekIs("WHERE")) do {
        next(); val c = next(); val op = next(); val v = next()
        preds += Pred(c, op, if (v.startsWith("'")) v.trim('\'') else v.toInt())
    } while (peekIs("AND"))
    check(i == t.size) { "unexpected '${t[i]}'" }
    return Query(cols, tables, joins, preds)
}

// ===== 2. statistics and estimates =====
class Stats(rows: List<Map<String, Any>>) {
    val count = rows.size
    val distinct = rows.first().keys.associateWith { c -> rows.map { it.getValue(c) }.toSet().size }
    val min = rows.first().keys.associateWith { c -> rows.mapNotNull { it[c] as? Int }.minOrNull() }
    val max = rows.first().keys.associateWith { c -> rows.mapNotNull { it[c] as? Int }.maxOrNull() }
}
fun alias(col: String) = col.substringBefore('.')
fun bare(col: String) = col.substringAfter('.')

fun selectivity(p: Pred, s: Stats): Double {
    val c = bare(p.col)
    if (p.op == "=") return 1.0 / s.distinct.getValue(c)                        // uniformity
    val lo = s.min[c] ?: return 1.0 / 3; val hi = s.max[c] ?: return 1.0 / 3    // strings: a plain guess
    val v = (p.value as Int).toDouble(); val width = (hi - lo + 1).toDouble()
    val f = when (p.op) { "<" -> (v - lo) / width; "<=" -> (v - lo + 1) / width
        ">" -> (hi - v) / width; else -> (hi - v + 1) / width }                  // values spread evenly
    return f.coerceIn(0.0, 1.0)
}

class Planned(val order: List<String>, val est: List<Double>)

fun plan(q: Query, stats: Map<String, Stats>): Planned {
    fun filtered(a: String) = q.preds.filter { alias(it.col) == a }
        .fold(stats.getValue(a).count.toDouble()) { n, p -> n * selectivity(p, stats.getValue(a)) }
    fun estimate(order: List<String>): List<Double> {
        val sizes = mutableListOf(filtered(order[0]))
        for (k in 1 until order.size) {
            val seen = order.take(k); val t = order[k]
            val on = q.joins.filter { (alias(it.a) in seen && alias(it.b) == t) || (alias(it.b) in seen && alias(it.a) == t) }
            val d = on.fold(1.0) { acc, j -> acc * maxOf(stats.getValue(alias(j.a)).distinct.getValue(bare(j.a)),
                                                          stats.getValue(alias(j.b)).distinct.getValue(bare(j.b))) }
            sizes += sizes.last() * filtered(t) / d
        }
        return sizes
    }
    fun perms(xs: List<String>): List<List<String>> =
        if (xs.size <= 1) listOf(xs) else xs.flatMap { x -> perms(xs - x).map { listOf(x) + it } }
    val best = perms(q.tables.keys.toList()).minBy { estimate(it).sum() }     // cost = rows produced
    return Planned(best, estimate(best))
}

// ===== 3. execute: Volcano operators =====
interface Op { fun open(); fun next(): Row?; fun close() }

@Suppress("UNCHECKED_CAST")
fun test(p: Pred, row: Row): Boolean {
    val c = (row.getValue(p.col) as Comparable<Any>).compareTo(p.value)
    return when (p.op) { "=" -> c == 0; "<" -> c < 0; ">" -> c > 0; "<=" -> c <= 0; else -> c >= 0 }
}

class ScanFilter(val rows: List<Map<String, Any>>, val alias: String, val preds: List<Pred>) : Op {
    private var i = 0
    override fun open() { i = 0 }
    override fun next(): Row? {                                                 // pushed-down filters
        while (i < rows.size) {
            val row = rows[i++].mapKeys { "$alias.${it.key}" }
            if (preds.all { test(it, row) }) return row
        }
        return null
    }
    override fun close() {}
}

class HashJoin(val probe: Op, val build: Op, val probeCol: String, val buildCol: String, val extra: List<JoinOn>) : Op {
    private val table = HashMap<Any, MutableList<Row>>()
    private var pending = ArrayDeque<Row>()
    override fun open() {                                                       // pipeline breaker: build it all
        build.open(); while (true) { val r = build.next() ?: break; table.getOrPut(r.getValue(buildCol)) { mutableListOf() } += r }
        build.close(); probe.open()
    }
    override fun next(): Row? {
        while (pending.isEmpty()) {
            val p = probe.next() ?: return null
            table[p.getValue(probeCol)]?.forEach { b -> val row = p + b
                if (extra.all { row[it.a] == row[it.b] }) pending.addLast(row) }
        }
        return pending.removeFirst()
    }
    override fun close() = probe.close()
}

class CrossJoin(val left: Op, val right: List<Row>) : Op {
    private var cur: Row? = null; private var j = 0
    override fun open() { left.open(); cur = null }
    override fun next(): Row? {
        while (true) {
            if (cur == null || j == right.size) { cur = left.next() ?: return null; j = 0 }
            if (j < right.size) return cur!! + right[j++]
        }
    }
    override fun close() = left.close()
}

fun build(q: Query, p: Planned, data: Map<String, List<Map<String, Any>>>): Op {
    fun scan(a: String) = ScanFilter(data.getValue(a), a, q.preds.filter { alias(it.col) == a })
    var op: Op = scan(p.order[0])
    for (k in 1 until p.order.size) {
        val seen = p.order.take(k); val t = p.order[k]
        val on = q.joins.filter { (alias(it.a) in seen && alias(it.b) == t) || (alias(it.b) in seen && alias(it.a) == t) }
            .map { if (alias(it.a) == t) JoinOn(it.b, it.a) else it }           // (seen col, new col)
        op = if (on.isEmpty()) CrossJoin(op, scan(t).let { s -> s.open(); generateSequence { s.next() }.toList() })
             else HashJoin(op, scan(t), on[0].a, on[0].b, on.drop(1))
    }
    return op
}

fun explain(q: Query, p: Planned) = p.order.mapIndexed { k, a ->
    val where = q.preds.filter { alias(it.col) == a }.joinToString(" AND ") { "${it.col} ${it.op} ${it.value}" }
    val head = if (k == 0) "SCAN $a (${q.tables[a]})" else {
        val on = q.joins.filter { alias(it.a) == a || alias(it.b) == a }.filter { alias(it.a) in p.order.take(k) || alias(it.b) in p.order.take(k) }
        if (on.isEmpty()) "CROSS JOIN $a (${q.tables[a]})" else "HASH JOIN $a (${q.tables[a]}) ON ${on.joinToString(" AND ") { "${it.a} = ${it.b}" }}"
    }
    "  %d. est %5.0f  %s".format(k + 1, p.est[k], head + if (where.isEmpty()) "" else " WHERE $where")
}.joinToString("\n")

// ===== 4. the oracle: the same CSVs and query through /usr/bin/sqlite3 =====
fun sqlite(dir: File, data: Map<String, List<Map<String, Any>>>, q: Query, sql: String): List<String> {
    val script = buildString {
        for ((name, rows) in data.mapKeys { q.tables.getValue(it.key) }) {
            val cols = rows.first().entries.joinToString { (k, v) -> "$k ${if (v is Int) "INTEGER" else "TEXT"}" }
            appendLine("CREATE TABLE $name ($cols);")
            appendLine(".import --csv --skip 1 ${File(dir, "$name.csv").path} $name")
        }
        appendLine(".mode list"); appendLine("$sql;")
    }
    val proc = ProcessBuilder("/usr/bin/sqlite3", ":memory:").redirectErrorStream(true).start()
    proc.outputStream.bufferedWriter().use { it.write(script) }
    return proc.inputStream.bufferedReader().readLines().also { proc.waitFor() }
}

fun main() {
    val dir = Files.createTempDirectory("e20").toFile()
    writeCsvs(dir)
    val all = listOf("authors", "books", "loans").associateWith { loadCsv(File(dir, "$it.csv")) }
    val stats = all.mapValues { Stats(it.value) }
    val queries = listOf(
        "SELECT b.title, b.year FROM books b WHERE b.genre = 'poetry' AND b.year >= 2024",
        "SELECT b.title, a.name FROM books b JOIN authors a ON b.author_id = a.id WHERE a.country = 'Norway' AND b.year < 1992",
        "SELECT a.name, l.id FROM loans l JOIN books b ON l.book_id = b.id JOIN authors a ON b.author_id = a.id WHERE a.country = 'Kenya' AND b.genre = 'poetry' AND l.year = 2026",
        "SELECT l.id, b.title FROM loans l JOIN books b ON l.book_id = b.id WHERE b.year > 2024 AND l.year < 2016",
        "SELECT a.name, b.title, l.year FROM authors a JOIN books b ON a.id = b.author_id JOIN loans l ON l.book_id = b.id WHERE b.id = 4242")
    var agreed = 0
    for ((n, sql) in queries.withIndex()) {
        val q = parse(sql)
        val data = q.tables.mapValues { all.getValue(it.value) }
        val p = plan(q, q.tables.mapValues { stats.getValue(it.value) })
        val root = build(q, p, data)
        val rows = mutableListOf<String>()
        root.open(); while (true) { val r = root.next() ?: break; rows += q.cols.joinToString("|") { r.getValue(it).toString() } }
        root.close()
        val oracle = sqlite(dir, data, q, sql)
        val same = rows.sorted() == oracle.sorted()
        if (same) agreed++
        println("Q${n + 1}: $sql\n${explain(q, p)}")
        println("  -> ${rows.size} rows, first: ${rows.sorted().take(2)}")
        println("  sqlite3: ${oracle.size} rows, ${if (same) "same rows" else "DIFFERENT"}; its plan:")
        sqlite(dir, data, q, "EXPLAIN QUERY PLAN $sql").drop(1).forEach { println("    $it") }
        println()
    }
    println("$agreed/${queries.size} queries agree with sqlite3")
    dir.deleteRecursively()
}
