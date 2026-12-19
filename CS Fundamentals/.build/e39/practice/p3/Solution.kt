sealed interface Rec { val lsn: Int }
data class Update(override val lsn: Int, val tx: Int, val page: Int) : Rec
data class Commit(override val lsn: Int, val tx: Int) : Rec
data class End(override val lsn: Int, val tx: Int) : Rec
data class CkEnd(override val lsn: Int, val att: Map<Int, Int>, val dpt: Map<Int, Int>) : Rec

data class Tables(val att: Map<Int, Int>, val dpt: Map<Int, Int>, val committed: Set<Int>)

fun analysis(log: List<Rec>): Tables {
    val start = log.first() as CkEnd
    val att = start.att.toMutableMap(); val dpt = start.dpt.toMutableMap(); val committed = mutableSetOf<Int>()
    for (r in log.drop(1)) when (r) {
        is Update -> { att[r.tx] = r.lsn; dpt.putIfAbsent(r.page, r.lsn) }   // recLSN: the OLDEST dirtying record
        is Commit -> { att[r.tx] = r.lsn; committed += r.tx }
        is End -> { att.remove(r.tx); committed -= r.tx }
        is CkEnd -> {}
    }
    return Tables(att, dpt, committed)
}

fun shouldRedo(lsn: Int, page: Int, dpt: Map<Int, Int>, pageLsn: Int): Boolean {
    val recLsn = dpt[page] ?: return false          // flushed since the checkpoint: already on disk
    return lsn >= recLsn && pageLsn < lsn
}
