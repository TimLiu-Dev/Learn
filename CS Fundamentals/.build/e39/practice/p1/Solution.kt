sealed interface Rec { val tx: Int }
data class Update(override val tx: Int, val key: String, val before: Int, val after: Int) : Rec
data class Commit(override val tx: Int) : Rec

fun recover(disk: Map<String, Int>, log: List<Rec>): Map<String, Int> {
    val d = disk.toMutableMap()
    val winners = log.filterIsInstance<Commit>().map { it.tx }.toSet()
    val updates = log.filterIsInstance<Update>()
    for (u in updates) d[u.key] = u.after                                   // redo: repeat history
    for (u in updates.asReversed()) if (u.tx !in winners) d[u.key] = u.before   // undo: newest first
    return d
}
