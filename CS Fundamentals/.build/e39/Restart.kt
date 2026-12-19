import java.util.TreeMap

// Every log record has an LSN (its position, from 1) and prev: the same transaction's previous LSN (0 = none).
sealed interface Rec { val lsn: Int; val tx: Int; val prev: Int }
data class Update(override val lsn: Int, override val tx: Int, override val prev: Int,
                  val page: Int, val key: String, val before: Int, val after: Int) : Rec {
    override fun toString() = "$lsn T$tx UPDATE P$page $key: $before→$after prev=$prev"
}
data class Clr(override val lsn: Int, override val tx: Int, override val prev: Int,
               val page: Int, val key: String, val value: Int, val undoNext: Int) : Rec {
    override fun toString() = "$lsn T$tx CLR P$page $key=$value prev=$prev undoNext=$undoNext"
}
data class Commit(override val lsn: Int, override val tx: Int, override val prev: Int) : Rec {
    override fun toString() = "$lsn T$tx COMMIT prev=$prev"
}
data class Abort(override val lsn: Int, override val tx: Int, override val prev: Int) : Rec {
    override fun toString() = "$lsn T$tx ABORT prev=$prev"
}
data class End(override val lsn: Int, override val tx: Int, override val prev: Int) : Rec {
    override fun toString() = "$lsn T$tx END prev=$prev"
}
data class CkBegin(override val lsn: Int) : Rec {
    override val tx = 0; override val prev = 0
    override fun toString() = "$lsn CHECKPOINT-BEGIN"
}
data class CkEnd(override val lsn: Int, val att: Map<Int, Int>, val dpt: Map<Int, Int>) : Rec {
    override val tx = 0; override val prev = 0
    override fun toString() = "$lsn CHECKPOINT-END att=$att dpt=$dpt"
}

class Page(val data: TreeMap<String, Int>, var lsn: Int) {
    fun copy() = Page(TreeMap(data), lsn)
    override fun toString() = "$data pageLSN=$lsn"
}

data class Durable(val log: List<Rec>, val disk: Map<Int, Page>, val master: Int)   // what a crash leaves
class Crash : RuntimeException()

class Recovery(from: Durable, private val crashAt: Int, private val rnd: java.util.Random, private val say: (String) -> Unit) {
    val log = from.log.toMutableList()
    var flushedLsn = log.size
    val disk = TreeMap(from.disk.mapValues { it.value.copy() })
    private val master = from.master
    private val pool = TreeMap<Int, Page>()
    val att = TreeMap<Int, Int>()                                // tx -> lastLSN
    val dpt = TreeMap<Int, Int>()                                // page -> recLSN
    val winners = sortedSetOf<Int>()                             // committed, but no END yet
    private var steps = 0

    private fun step() { if (++steps == crashAt) throw Crash() }
    fun durable() = Durable(log.take(flushedLsn), disk.mapValues { it.value.copy() }, master)
    private fun page(p: Int) = pool.getOrPut(p) { disk.getValue(p).copy() }
    private fun flushLog() { if (flushedLsn < log.size) { step(); flushedLsn = log.size } }
    private fun maybeFlushPage() {                               // the buffer pool may write a page any time
        if (pool.isEmpty() || rnd.nextInt(3) != 0) return
        val p = pool.keys.elementAt(rnd.nextInt(pool.size))
        if (flushedLsn < pool.getValue(p).lsn) flushLog()        // still the WAL rule
        step(); disk[p] = pool.getValue(p).copy()
    }
    private fun <R : Rec> append(make: (Int) -> R): R { step(); val r = make(log.size + 1); log += r; att[r.tx] = r.lsn; return r }

    fun analysis() {
        (log.getOrNull(master) as? CkEnd)?.let { att += it.att; dpt += it.dpt }   // the record after CHECKPOINT-BEGIN
        for (r in log.drop(maxOf(master - 1, 0))) when (r) {
            is End -> { att.remove(r.tx); winners.remove(r.tx) }
            is CkBegin, is CkEnd -> {}
            else -> {
                att[r.tx] = r.lsn
                if (r is Commit) winners += r.tx
                if (r is Update) dpt.putIfAbsent(r.page, r.lsn)
                if (r is Clr) dpt.putIfAbsent(r.page, r.lsn)
            }
        }
        say("analysis: att=$att dpt=$dpt committed=$winners")
    }

    fun redo() {
        val start = dpt.values.minOrNull() ?: (log.size + 1)    // nothing dirty: nothing to redo
        for (r in log.drop(start - 1)) {
            val (p, key, value) = when (r) {
                is Update -> Triple(r.page, r.key, r.after)
                is Clr -> Triple(r.page, r.key, r.value)
                else -> continue
            }
            val why = when {
                p !in dpt -> "P$p not dirty"
                r.lsn < dpt.getValue(p) -> "LSN < recLSN ${dpt[p]}"
                page(p).lsn >= r.lsn -> "pageLSN ${page(p).lsn} >= LSN"
                else -> null
            }
            if (why != null) { say("redo: skip ${r.lsn} ($why)"); continue }
            step(); page(p).data[key] = value; page(p).lsn = r.lsn
            say("redo: ${r.lsn} sets $key=$value on P$p")
            maybeFlushPage()
        }
        for (tx in winners) { append { End(it, tx, att.getValue(tx)) }; att.remove(tx) }
    }

    fun undo() {
        val next = TreeMap(att)                                  // loser -> next LSN to undo
        while (next.isNotEmpty()) {
            val (tx, lsn) = next.entries.maxBy { it.value }      // always the largest LSN first
            val n = when (val r = log[lsn - 1]) {
                is Update -> {
                    val c = append { Clr(it, tx, att.getValue(tx), r.page, r.key, r.before, undoNext = r.prev) }
                    page(r.page).data[r.key] = r.before; page(r.page).lsn = c.lsn
                    say("undo: $c"); maybeFlushPage(); r.prev
                }
                is Clr -> r.undoNext                             // already compensated: jump over it
                else -> r.prev                                   // ABORT: keep walking
            }
            if (n == 0) { append { End(it, tx, att.getValue(tx)) }; att.remove(tx); next.remove(tx) } else next[tx] = n
        }
        flushLog()
    }

    fun run() = apply { analysis(); redo(); undo() }
    fun state(): TreeMap<String, Int> = TreeMap<String, Int>().also { m -> disk.keys.forEach { m += page(it).data } }
}

fun restart(d: Durable, crashAt: Int = 0, rnd: java.util.Random = java.util.Random(0), say: (String) -> Unit = {}): Recovery =
    Recovery(d, crashAt, rnd, say).run()

fun main() {
    val log = listOf(                                            // exactly what survived Aries.kt's crash
        Update(1, 1, 0, 0, "a", 0, 10), Update(2, 2, 0, 1, "c", 0, 20), Update(3, 1, 1, 0, "b", 0, 11),
        CkBegin(4), CkEnd(5, mapOf(1 to 3, 2 to 2), mapOf(0 to 1, 1 to 2)),
        Update(6, 2, 2, 1, "d", 0, 21), Commit(7, 1, 3), End(8, 1, 7), Update(9, 3, 0, 0, "b", 11, 30),
        Abort(10, 2, 6), Clr(11, 2, 10, 1, "d", 0, 2), Clr(12, 2, 11, 1, "c", 0, 0), End(13, 2, 12),
        Update(14, 3, 9, 1, "c", 0, 31))
    val disk = mapOf(0 to Page(TreeMap(mapOf("a" to 10, "b" to 30)), 9), 1 to Page(TreeMap(mapOf("c" to 20, "d" to 21)), 6))
    val crashed = Durable(log, disk, master = 4)

    val r = restart(crashed, say = ::println)
    val want = r.state()
    println("recovered: $want")
    r.log.drop(log.size).forEach { println("   new log record $it") }

    var runs = 0; var bad = 0; var maxClrs = 0; var resumed = 0
    for (seed in 1L..20L) {                                      // seeds decide when pages get flushed
        var j = 0
        while (true) {                                           // crash before step 1, 2, ... until it finishes
            val first = Recovery(crashed, ++j, java.util.Random(seed)) {}
            val after = try { first.run(); break } catch (_: Crash) { first.durable() }
            val second = restart(after, rnd = java.util.Random(seed))
            runs++
            if (after.log.any { it is Clr && it.tx == 3 }) resumed++      // T3's undo had begun and survived
            if (second.state() != want) bad++
            val clrs = second.log.filterIsInstance<Clr>().groupingBy { it.tx to it.undoNext }.eachCount()
            maxClrs = maxOf(maxClrs, clrs.values.max())
        }
    }
    println("crash during recovery, then recover again: $runs runs, $bad wrong")
    println("$resumed runs found T3's undo half done; at most $maxClrs CLR per undone update")
}
