data class Txn(val id: Int, val start: Long, val commit: Long?, val reads: Set<String>, val writes: Set<String>)

fun concurrent(a: Txn, b: Txn): Boolean =
    a.id != b.id                                     // forgets to look at the timestamps

fun rw(a: Txn, b: Txn): Boolean = concurrent(a, b) && a.reads.any { it in b.writes }

fun pivots(txs: List<Txn>): List<Int> =
    txs.filter { t -> txs.any { rw(it, t) } && txs.any { rw(t, it) } }.map { it.id }
