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

class Db {
    // Survives a crash:
    val disk = TreeMap(mapOf(0 to Page(TreeMap(mapOf("a" to 0, "b" to 0)), 0),
                             1 to Page(TreeMap(mapOf("c" to 0, "d" to 0)), 0)))
    val log = mutableListOf<Rec>()
    var flushedLsn = 0                                           // log records 1..flushedLsn are on disk
    var master = 0                                               // LSN of the last complete CHECKPOINT-BEGIN
    // Lost in a crash:
    val pool = TreeMap<Int, Page>()                              // the buffer pool
    val att = TreeMap<Int, Int>()                                // active transactions: tx -> lastLSN
    val dpt = TreeMap<Int, Int>()                                // dirty pages: page -> recLSN

    private fun <R : Rec> append(make: (lsn: Int) -> R): R {
        val r = make(log.size + 1); log += r
        if (r.tx != 0) att[r.tx] = r.lsn
        return r
    }
    private fun page(p: Int) = pool.getOrPut(p) { disk.getValue(p).copy() }
    private fun apply(p: Int, key: String, value: Int, lsn: Int) {
        val pg = page(p); pg.data[key] = value; pg.lsn = lsn
        dpt.putIfAbsent(p, lsn)                                  // recLSN: first record that dirtied it
    }
    fun flushLog() { flushedLsn = log.size }

    fun update(tx: Int, key: String, value: Int) {
        val p = pageOf(key)
        val r = append { Update(it, tx, att[tx] ?: 0, p, key, page(p).data.getValue(key), value) }
        apply(p, key, value, r.lsn)
    }
    fun commit(tx: Int) {
        append { Commit(it, tx, att.getValue(tx)) }
        flushLog()                                               // durable now: safe to tell the client
        append { End(it, tx, att.getValue(tx)) }; att.remove(tx)
    }
    fun abort(tx: Int) {
        var next = append { Abort(it, tx, att.getValue(tx)) }.prev
        while (next != 0) {                                      // walk the prev chain backwards
            val u = log[next - 1] as Update
            val c = append { Clr(it, tx, att.getValue(tx), u.page, u.key, u.before, undoNext = u.prev) }
            apply(u.page, u.key, u.before, c.lsn)
            next = u.prev
        }
        append { End(it, tx, att.getValue(tx)) }; att.remove(tx)
    }
    fun flushPage(p: Int) {
        val pg = pool.getValue(p)
        if (flushedLsn < pg.lsn) { println("   WAL rule: pageLSN ${pg.lsn} > flushedLSN $flushedLsn, flush log first"); flushLog() }
        disk[p] = pg.copy(); dpt.remove(p)
    }
    fun checkpoint() {                                           // fuzzy: nobody waits
        val begin = append { CkBegin(it) }
        append { CkEnd(it, TreeMap(att), TreeMap(dpt)) }
        flushLog(); master = begin.lsn
    }
}

fun main() {
    val db = Db()
    db.update(1, "a", 10); db.update(2, "c", 20); db.update(1, "b", 11)
    db.checkpoint()
    db.update(2, "d", 21)
    db.commit(1)
    println("flush P1 while T2 is running (steal):"); db.flushPage(1)
    db.update(3, "b", 30)
    db.abort(2)
    db.update(3, "c", 31)
    println("flush P0:"); db.flushPage(0)
    db.update(3, "a", 32)
    println("before the crash: att=${db.att} dpt=${db.dpt} flushedLSN=${db.flushedLsn}")
    db.pool.forEach { (p, pg) -> println("   buffer P$p $pg") }
    println("--- crash: the buffer pool, ATT, DPT and log records after ${db.flushedLsn} are gone ---")
    println("master record -> ${db.master}")
    db.log.take(db.flushedLsn).forEach { println("   $it") }
    db.disk.forEach { (p, pg) -> println("   disk P$p $pg") }
}
