sealed interface Rec { val lsn: Int; val tx: Int; val prev: Int }
data class Update(override val lsn: Int, override val tx: Int, override val prev: Int, val key: String, val before: Int, val after: Int) : Rec
data class Clr(override val lsn: Int, override val tx: Int, override val prev: Int, val key: String, val value: Int, val undoNext: Int) : Rec
data class Abort(override val lsn: Int, override val tx: Int, override val prev: Int) : Rec
data class End(override val lsn: Int, override val tx: Int, override val prev: Int) : Rec

fun abort(log: MutableList<Rec>, data: MutableMap<String, Int>, tx: Int) {
    var last = log.last { it.tx == tx }.lsn                      // the transaction's newest record
    log += Abort(log.size + 1, tx, last); last = log.size
    var next = log[last - 1].prev
    while (next != 0) {
        val u = log[next - 1] as Update
        data[u.key] = u.before
        log += Clr(log.size + 1, tx, last, u.key, u.before, undoNext = u.lsn); last = log.size          // wrong: the record just undone
        next = u.prev
    }
    log += End(log.size + 1, tx, last)
}
