sealed interface Rec { val lsn: Int; val tx: Int; val prev: Int }
data class Update(override val lsn: Int, override val tx: Int, override val prev: Int, val key: String, val before: Int, val after: Int) : Rec
data class Clr(override val lsn: Int, override val tx: Int, override val prev: Int, val key: String, val value: Int, val undoNext: Int) : Rec
data class Abort(override val lsn: Int, override val tx: Int, override val prev: Int) : Rec
data class End(override val lsn: Int, override val tx: Int, override val prev: Int) : Rec

fun abort(log: MutableList<Rec>, data: MutableMap<String, Int>, tx: Int): Unit =
    TODO("ABORT, then one CLR per update walking prev backwards, then END")
