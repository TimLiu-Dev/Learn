import java.util.TreeMap

// One page per key. The disk and the flushed part of the log survive a crash; the buffer pool does not.
sealed interface Rec { val tx: Int }
data class Update(override val tx: Int, val key: String, val before: Int, val after: Int) : Rec
data class Commit(override val tx: Int) : Rec

data class Mode(val name: String, val walRule: Boolean = true, val flushBeforeAck: Boolean = true,
                val redo: Boolean = true, val undo: Boolean = true)

class Crash : RuntimeException()

class Db(private val mode: Mode, private val crashAt: Int) {
    val disk = TreeMap(mapOf("a" to 0, "b" to 0))
    val log = mutableListOf<Rec>()
    var flushed = 0                                    // log[0 until flushed] is on disk
    val acked = mutableSetOf<Int>()                    // commits we told the client about
    val trace = mutableListOf<String>()
    private val buffer = TreeMap(disk)
    private var steps = 0

    private fun step(what: String) {                   // crashAt = k: crash just before step k
        if (++steps == crashAt) throw Crash()
        trace += "%2d  %s".format(steps, what)
    }
    fun write(tx: Int, key: String, value: Int) {
        step("T$tx log update $key: ${buffer[key]}→$value")
        log += Update(tx, key, buffer.getValue(key), value); buffer[key] = value
    }
    fun commit(tx: Int) {
        step("T$tx log COMMIT"); log += Commit(tx)
        if (mode.flushBeforeAck) { flushLog(); step("T$tx ack to client"); acked += tx }
        else { step("T$tx ack to client"); acked += tx; flushLog() }
    }
    private fun flushLog() {
        if (flushed == log.size) return
        step("flush log through record ${log.size}"); flushed = log.size
    }
    fun flushPage(key: String) {
        if (mode.walRule) flushLog()                   // write-ahead: log first, then the page
        step("write page $key=${buffer[key]} to disk"); disk[key] = buffer.getValue(key)
    }
}

fun workload(db: Db) {
    db.write(1, "a", 10)
    db.commit(1)
    db.write(2, "b", 20)
    db.flushPage("b")                                  // STEAL: T2 hasn't committed
    db.write(2, "a", 15)
    db.flushPage("a")
    db.commit(2)
}

fun recover(mode: Mode, disk: Map<String, Int>, log: List<Rec>): TreeMap<String, Int> {
    val d = TreeMap(disk)
    val winners = log.filterIsInstance<Commit>().map { it.tx }.toSet()
    val updates = log.filterIsInstance<Update>()
    if (mode.redo) for (u in updates) if (mode.undo || u.tx in winners) d[u.key] = u.after
    if (mode.undo) for (u in updates.asReversed()) if (u.tx !in winners) d[u.key] = u.before
    return d
}

fun expected(log: List<Rec>): TreeMap<String, Int> {        // the oracle: committed writes only
    val winners = log.filterIsInstance<Commit>().map { it.tx }.toSet()
    val m = TreeMap(mapOf("a" to 0, "b" to 0))
    for (u in log.filterIsInstance<Update>()) if (u.tx in winners) m[u.key] = u.after
    return m
}

fun main() {
    val modes = listOf(
        Mode("WAL, undo + redo"), Mode("no undo", undo = false), Mode("no redo", redo = false),
        Mode("page before log", walRule = false), Mode("ack before flush", flushBeforeAck = false))
    val full = Db(modes[0], 0).also { workload(it) }
    full.trace.forEach(::println)
    val points = full.trace.size + 1
    println("crash points: $points (before each step, and after the last)")
    for (mode in modes) {
        var ok = 0; var firstBad = ""
        for (k in 1..points) {
            val db = Db(mode, k)
            try { workload(db) } catch (_: Crash) { }
            val stable = db.log.take(db.flushed)
            val got = recover(mode, db.disk, stable); val want = expected(stable)
            val lost = db.acked.filter { tx -> stable.none { it is Commit && it.tx == tx } }
            if (got == want && lost.isEmpty()) ok++
            else if (firstBad.isEmpty())
                firstBad = "crash at $k: got $got want $want" + if (lost.isEmpty()) "" else ", acked T${lost.joinToString()} lost"
        }
        println("%-17s %2d/%d ok  %s".format(mode.name, ok, points, firstBad).trimEnd())
    }
}
