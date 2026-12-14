// Journal records (OSTEP ch. 42 calls them TxB, the logged blocks, and TxE).
sealed interface Rec
data class Begin(val tx: Int) : Rec
data class Write(val tx: Int, val block: String, val value: String) : Rec
data class Commit(val tx: Int) : Rec

fun recover(disk: Map<String, String>, journal: List<Rec>): Map<String, String> {
    val committed = journal.filterIsInstance<Commit>().map { it.tx }.toSet()
    val result = disk.toMutableMap()
    for (rec in journal) {
        if (rec is Write && rec.tx in committed) result[rec.block] = rec.value   // redo, in log order
    }
    return result
}
