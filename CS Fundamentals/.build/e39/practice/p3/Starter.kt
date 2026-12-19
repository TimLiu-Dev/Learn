sealed interface Rec { val lsn: Int }
data class Update(override val lsn: Int, val tx: Int, val page: Int) : Rec
data class Commit(override val lsn: Int, val tx: Int) : Rec
data class End(override val lsn: Int, val tx: Int) : Rec
data class CkEnd(override val lsn: Int, val att: Map<Int, Int>, val dpt: Map<Int, Int>) : Rec

data class Tables(val att: Map<Int, Int>, val dpt: Map<Int, Int>, val committed: Set<Int>)

fun analysis(log: List<Rec>): Tables = TODO("start from the CkEnd's tables, then scan forward")

fun shouldRedo(lsn: Int, page: Int, dpt: Map<Int, Int>, pageLsn: Int): Boolean =
    TODO("dirty, not older than recLSN, and newer than the page on disk")
