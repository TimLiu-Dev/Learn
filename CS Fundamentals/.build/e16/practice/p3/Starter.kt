// Journal records (OSTEP ch. 42 calls them TxB, the logged blocks, and TxE).
sealed interface Rec
data class Begin(val tx: Int) : Rec
data class Write(val tx: Int, val block: String, val value: String) : Rec
data class Commit(val tx: Int) : Rec

fun recover(disk: Map<String, String>, journal: List<Rec>): Map<String, String> {
    TODO("find the committed transactions, then apply their writes in log order")
}
