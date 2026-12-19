sealed interface Rec { val tx: Int }
data class Update(override val tx: Int, val key: String, val before: Int, val after: Int) : Rec
data class Commit(override val tx: Int) : Rec

fun recover(disk: Map<String, Int>, log: List<Rec>): Map<String, Int> =
    TODO("redo every update forwards, then undo the losers' updates")
