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

fun pageOf(key: String) = (key[0] - 'a') / 2                  // a, b live on P0; c, d on P1


data class Durable(val log: List<Rec>, val disk: Map<Int, Page>, val master: Int)   // what a crash leaves
class Crash : RuntimeException()

class Recovery(from: Durable, private val crashAt: Int, private val rnd: java.util.Random, private val bug: Bug = Bug.NONE) {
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
    }

    fun redo() {
        val start = dpt.values.minOrNull() ?: (log.size + 1)    // nothing dirty: nothing to redo
        for (r in log.drop(start - 1)) {
            val (p, key, value) = when (r) {
                is Update -> Triple(r.page, r.key, r.after)
                is Clr -> if (bug == Bug.SKIP_CLR_REDO) continue else Triple(r.page, r.key, r.value)
                else -> continue
            }
            val why = when {
                p !in dpt -> "P$p not dirty"
                r.lsn < dpt.getValue(p) -> "LSN < recLSN ${dpt[p]}"
                page(p).lsn >= r.lsn -> "pageLSN ${page(p).lsn} >= LSN"
                else -> null
            }
            if (why != null) continue
            step(); page(p).data[key] = value; page(p).lsn = r.lsn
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
                    maybeFlushPage(); r.prev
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


enum class Bug(val label: String) {
    NONE("correct"), NO_WAL_RULE("page before its log"), ACK_BEFORE_FLUSH("ack before log flush"), SKIP_CLR_REDO("redo skips CLRs")
}

class Store(private val crashAt: Int, private val bug: Bug) {
    private val log = mutableListOf<Rec>(); private var flushedLsn = 0; private var master = 0
    private val disk = TreeMap((0..1).associateWith { p -> Page(TreeMap(keysOn(p).associateWith { 0 }), 0) })
    private val pool = TreeMap<Int, Page>(); private val att = TreeMap<Int, Int>(); private val dpt = TreeMap<Int, Int>()
    val acked = mutableSetOf<Int>()
    var steps = 0; private set

    private fun step() { if (++steps == crashAt) throw Crash() }
    fun durable() = Durable(log.take(flushedLsn), disk.mapValues { it.value.copy() }, master)
    fun dirtyPages() = dpt.keys.toList()
    private fun page(p: Int) = pool.getOrPut(p) { disk.getValue(p).copy() }
    private fun <R : Rec> append(make: (Int) -> R): R {
        step(); val r = make(log.size + 1); log += r
        if (r.tx != 0) att[r.tx] = r.lsn
        return r
    }
    private fun apply(p: Int, key: String, value: Int, lsn: Int) {
        page(p).data[key] = value; page(p).lsn = lsn; dpt.putIfAbsent(p, lsn)
    }
    private fun flushLog() { if (flushedLsn < log.size) { step(); flushedLsn = log.size } }

    fun update(tx: Int, key: String, value: Int) {
        val p = pageOf(key)
        val r = append { Update(it, tx, att[tx] ?: 0, p, key, page(p).data.getValue(key), value) }
        apply(p, key, value, r.lsn)
    }
    fun commit(tx: Int) {
        append { Commit(it, tx, att.getValue(tx)) }
        if (bug == Bug.ACK_BEFORE_FLUSH) { step(); acked += tx; flushLog() } else { flushLog(); step(); acked += tx }
        append { End(it, tx, att.getValue(tx)) }; att.remove(tx)
    }
    fun abort(tx: Int) {
        var next = append { Abort(it, tx, att.getValue(tx)) }.prev
        while (next != 0) {
            val u = log[next - 1] as Update
            val c = append { Clr(it, tx, att.getValue(tx), u.page, u.key, u.before, undoNext = u.prev) }
            apply(u.page, u.key, u.before, c.lsn); next = u.prev
        }
        append { End(it, tx, att.getValue(tx)) }; att.remove(tx)
    }
    fun flushPage(p: Int) {
        if (bug != Bug.NO_WAL_RULE && flushedLsn < page(p).lsn) flushLog()
        step(); disk[p] = page(p).copy(); dpt.remove(p)
    }
    fun checkpoint() {
        val begin = append { CkBegin(it) }
        append { CkEnd(it, TreeMap(att), TreeMap(dpt)) }
        flushLog(); step(); master = begin.lsn                   // the master record is the last write
    }
}

fun keysOn(p: Int) = listOf("abcd"[2 * p].toString(), "abcd"[2 * p + 1].toString())

// A random but repeatable mix: four transactions, strict 2PL write locks, page flushes and checkpoints.
fun workload(db: Store, seed: Long) {
    val rnd = java.util.Random(seed)
    val locks = mutableMapOf<String, Int>(); val written = mutableMapOf<Int, Int>(); val done = mutableSetOf<Int>()
    repeat(16) {
        val live = (1..4).filter { it !in done }
        val choice = rnd.nextInt(10)
        when {
            choice < 5 && live.isNotEmpty() -> {
                val tx = live[rnd.nextInt(live.size)]
                val key = "abcd"[rnd.nextInt(4)].toString()
                if (locks.getOrPut(key) { tx } == tx) { db.update(tx, key, 10 * tx + rnd.nextInt(10)); written.merge(tx, 1, Int::plus) }
            }
            choice < 8 && written.isNotEmpty() -> {
                val tx = written.keys.sorted()[rnd.nextInt(written.size)]
                if (rnd.nextInt(3) == 0) db.abort(tx) else db.commit(tx)
                written.remove(tx); done += tx; locks.values.removeAll { it == tx }
            }
            choice < 9 && db.dirtyPages().isNotEmpty() -> db.flushPage(db.dirtyPages()[rnd.nextInt(db.dirtyPages().size)])
            else -> db.checkpoint()
        }
    }
}

fun expected(log: List<Rec>): TreeMap<String, Int> {             // the oracle: committed updates, in log order
    val winners = log.filterIsInstance<Commit>().map { it.tx }.toSet()
    val m = TreeMap("abcd".associate { it.toString() to 0 })
    for (u in log.filterIsInstance<Update>()) if (u.tx in winners) m[u.key] = u.after
    return m
}

fun main() {
    println("%-21s %6s %8s  %s".format("store", "seeds", "crashes", "failures"))
    for (bug in Bug.entries) {
        var crashes = 0; var failures = 0; var first = ""
        for (seed in 1L..200L) {
            val points = Store(0, bug).also { workload(it, seed) }.steps + 1
            for (k in 1..points) {
                val db = Store(k, bug)
                try { workload(db, seed) } catch (_: Crash) { }
                val crashed = db.durable(); crashes++
                val rnd = java.util.Random(seed * 1000 + k)
                val r1 = Recovery(crashed, 1 + rnd.nextInt(40), rnd, bug)      // crash again during recovery...
                val after = try { r1.run(); r1.durable() } catch (_: Crash) { r1.durable() }
                val got = Recovery(after, 0, rnd, bug).run().state()           // ...then recover for real
                val want = expected(crashed.log)
                val lost = db.acked.filter { tx -> crashed.log.none { it is Commit && it.tx == tx } }
                if (got != want || lost.isNotEmpty()) {
                    failures++
                    if (first.isEmpty()) first = "seed $seed, crash at $k: got $got want $want" + if (lost.isEmpty()) "" else ", acked T${lost.joinToString()} lost"
                }
            }
        }
        println("%-21s %6d %8d  %d".format(bug.label, 200, crashes, failures))
        if (first.isNotEmpty()) println("    first: $first")
    }
}
