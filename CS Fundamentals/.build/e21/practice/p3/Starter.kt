data class Txn(val id: Int, val start: Long, val commit: Long?, val reads: Set<String>, val writes: Set<String>)

fun concurrent(a: Txn, b: Txn): Boolean = TODO("different, and each started before the other committed (null = never yet)")

fun rw(a: Txn, b: Txn): Boolean = TODO("concurrent, and a read something b writes")

fun pivots(txs: List<Txn>): List<Int> = TODO("ids with an incoming AND an outgoing rw edge")
