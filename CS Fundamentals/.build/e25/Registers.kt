// One field, two phones, concurrent writes: last-writer-wins and multi-value registers.

/** A timestamp made unique and totally ordered by breaking ties with the replica's name. */
data class Stamp(val time: Long, val replica: String) : Comparable<Stamp> {
    override fun compareTo(other: Stamp) = compareValuesBy(this, other, { it.time }, { it.replica })
}

data class Lww<T>(val value: T, val stamp: Stamp) {
    fun merge(o: Lww<T>) = if (o.stamp > stamp) o else this
    fun mergeNoTieBreak(o: Lww<T>) = if (o.stamp.time > stamp.time) o else this    // ties keep whatever is local
}

/** Keeps every value that no other value's version vector dominates. */
data class MvRegister(val entries: Set<Pair<String, Map<String, Int>>> = emptySet()) {
    fun assign(replica: String, value: String): MvRegister {
        val vv = entries.flatMap { it.second.entries }.groupBy({ it.key }, { it.value }).mapValues { it.value.max() }
        return MvRegister(setOf(value to vv + (replica to (vv[replica] ?: 0) + 1)))
    }
    fun merge(o: MvRegister): MvRegister {
        val all = entries + o.entries
        return MvRegister(all.filter { (_, v) -> all.none { (_, w) -> w != v && dominates(w, v) } }.toSet())
    }
    fun values() = entries.map { it.first }.sorted()
    private fun dominates(w: Map<String, Int>, v: Map<String, Int>) =
        (w.keys + v.keys).all { (w[it] ?: 0) >= (v[it] ?: 0) }
}

fun main() {
    println("== Phone clocks: B runs 5 minutes slow. A renames the list at 10:00, B at 10:01 (real time)")
    val a = Lww("Groceries", Stamp(36_000_000, "A"))            // 10:00:00 in ms since midnight
    val b = Lww("Weekend shop", Stamp(36_060_000 - 300_000, "B")) // 10:01 real, but B's clock says 9:56
    println("merged on both phones: '${a.merge(b).value}' and '${b.merge(a).value}'  (the later edit is lost)")

    println("== Equal timestamps (two edits in the same millisecond, or two Lamport clocks at 7)")
    val x = Lww("2 L", Stamp(7, "A"))
    val y = Lww("1 L", Stamp(7, "B"))
    println("no tie-break:   A keeps '${x.mergeNoTieBreak(y).value}', B keeps '${y.mergeNoTieBreak(x).value}'  (diverged)")
    println("with tie-break: A keeps '${x.merge(y).value}', B keeps '${y.merge(x).value}'")

    println("== Multi-value register with version vectors")
    val start = MvRegister().assign("A", "milk")
    val onA = start.assign("A", "2 L milk")                       // both edit offline, concurrently
    val onB = start.assign("B", "oat milk")
    val merged = onA.merge(onB)
    println("A: ${onA.entries}  B: ${onB.entries}")
    println("merged: ${merged.values()}  (concurrent: both kept, the app asks the user)")
    val resolved = merged.assign("A", "2 L oat milk")
    println("A resolves: ${resolved.entries}; merged with B's old state: ${resolved.merge(onB).values()}")
}
