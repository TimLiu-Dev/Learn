import java.util.Locale

// Row at a time (the Volcano iterator model, as in E20): every operator hands up one row per next() call.
class Row(val type: Int, val amount: Long)
interface RowOp { fun next(): Row? }

class RowScan(private val e: Events) : RowOp {
    private var i = 0
    override fun next(): Row? = if (i < e.n) Row(e.type[i], e.amount[i]).also { i++ } else null
}
class RowFilter(private val input: RowOp, private val keep: (Row) -> Boolean) : RowOp {
    override fun next(): Row? { while (true) { val r = input.next() ?: return null; if (keep(r)) return r } }
}
fun rowSum(op: RowOp): Long { var s = 0L; while (true) { val r = op.next() ?: return s; s += r.amount } }

// Batch at a time: each next() hands up 1,024 rows as plain arrays plus a selection vector of live positions.
class Batch(val type: IntArray, val amount: LongArray, var size: Int, val sel: IntArray, var selected: Int)
interface BatchOp { fun next(): Batch? }

class BatchScan(private val e: Events, private val size: Int = 1024) : BatchOp {
    private var from = 0
    private val batch = Batch(IntArray(size), LongArray(size), 0, IntArray(size), 0)   // reused: no garbage
    override fun next(): Batch? {
        if (from >= e.n) return null
        val n = minOf(size, e.n - from)
        System.arraycopy(e.type, from, batch.type, 0, n); System.arraycopy(e.amount, from, batch.amount, 0, n)
        batch.size = n; batch.selected = n
        for (i in 0 until n) batch.sel[i] = i
        from += n
        return batch
    }
}
class BatchFilterEq(private val input: BatchOp, private val code: Int) : BatchOp {
    override fun next(): Batch? {
        val b = input.next() ?: return null
        var k = 0
        for (j in 0 until b.selected) { val i = b.sel[j]; if (b.type[i] == code) b.sel[k++] = i }   // a tight loop over ints
        b.selected = k
        return b
    }
}
fun batchSum(op: BatchOp): Long {
    var s = 0L
    while (true) { val b = op.next() ?: return s; for (j in 0 until b.selected) s += b.amount[b.sel[j]] }
}

fun main() {
    val e = Events(10_000_000)
    val purchase = Events.TYPES.indexOf("purchase")
    val tasks = listOf<Pair<String, () -> Long>>(
        "row at a time (Volcano)" to { rowSum(RowFilter(RowScan(e)) { it.type == purchase }) },
        "batch at a time (1,024 rows)" to { batchSum(BatchFilterEq(BatchScan(e), purchase)) },
        "one hand-written loop" to { var s = 0L; for (i in 0 until e.n) if (e.type[i] == purchase) s += e.amount[i]; s },
    )
    fun timeAll() = tasks.forEach { (name, task) ->
        var best = Double.MAX_VALUE; var r = 0L
        repeat(15) { val t = System.nanoTime(); r = task(); best = minOf(best, (System.nanoTime() - t) / 1e6) }
        println("  %-30s %6.1f ms   sum %,d".format(Locale.ROOT, name, best, r))
    }
    println("SUM(amount) WHERE type = 'purchase' over %,d rows".format(Locale.ROOT, e.n))
    println("only this plan has ever run:")
    timeAll()

    // A real engine runs many plan shapes through the same operator classes. Run a few others,
    // so the JIT sees several filters and operator classes at the same call sites, then time again.
    val cart = Events.TYPES.indexOf("cart")
    repeat(20) {
        rowSum(RowFilter(RowFilter(RowScan(e)) { it.type != 0 }) { it.amount > 0 })
        rowSum(RowFilter(RowScan(e)) { it.type == cart })
        batchSum(BatchFilterEq(BatchFilterEq(BatchScan(e), cart), cart))
    }
    println("after three other plans have run:")
    timeAll()
}
