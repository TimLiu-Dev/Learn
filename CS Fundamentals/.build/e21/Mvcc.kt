// Snapshot isolation with version chains: readers never wait, writers check at commit.
const val INF = Long.MAX_VALUE

class Version(val value: Int, val begin: Long, var end: Long = INF) {    // visible during [begin, end)
    override fun toString() = "$value@[$begin,${if (end == INF) "∞" else end})"
}

class SiTx(val id: Int, val start: Long) {
    val writes = mutableMapOf<String, Int>()     // private until commit
    var state = "active"
}

class MvccStore(init: Map<String, Int>) {
    private var clock = 1L
    val chains = init.mapValues { mutableListOf(Version(it.value, 1)) }.toMutableMap()
    private val active = mutableListOf<SiTx>()
    private var nextId = 1

    fun begin() = SiTx(nextId++, clock).also { active += it }   // snapshot = everything committed so far

    // Visibility rule: committed at or before my snapshot, and not yet replaced as of my snapshot.
    private fun visible(v: Version, snapshot: Long) = v.begin <= snapshot && snapshot < v.end

    fun read(t: SiTx, key: String): Int =
        t.writes[key] ?: chains.getValue(key).last { visible(it, t.start) }.value   // my own writes first

    fun latest(key: String) = chains.getValue(key).last().value     // newest committed, no transaction

    fun write(t: SiTx, key: String, value: Int) { t.writes[key] = value }

    fun commit(t: SiTx): Boolean {
        active -= t
        if (t.writes.isEmpty()) { t.state = "committed"; println("  T${t.id} COMMIT (read-only)"); return true }
        // First-committer-wins: did anyone commit a newer version of a key I wrote, after my snapshot?
        val lost = t.writes.keys.firstOrNull { chains.getValue(it).last().begin > t.start }
        if (lost != null) { t.state = "aborted"; println("  T${t.id} ABORT: $lost changed since my snapshot (first committer wins)"); return false }
        val ts = ++clock
        for ((k, v) in t.writes) {
            chains.getValue(k).last().end = ts                       // close the old version...
            chains.getValue(k) += Version(v, ts)                      // ...and append the new one
        }
        t.state = "committed"; println("  T${t.id} COMMIT at ts $ts")
        return true
    }

    // Vacuum: a version that ended at or before the oldest active snapshot is invisible to everyone, forever.
    fun vacuum(): Int {
        val horizon = active.minOfOrNull { it.start } ?: clock
        var removed = 0
        for (chain in chains.values) removed += chain.count { it.end <= horizon }.also { chain.removeAll { it.end <= horizon } }
        return removed
    }
}

fun main() {
    println("1. Readers never block, and see their snapshot")
    val db = MvccStore(mapOf("a" to 100))
    val reader = db.begin()
    val writer = db.begin()
    db.write(writer, "a", 200)
    println("  T${reader.id} reads a = ${db.read(reader, "a")} while T${writer.id} has written 200, uncommitted")
    db.commit(writer)
    println("  T${reader.id} reads a = ${db.read(reader, "a")} after T${writer.id} committed (same snapshot)")
    val late = db.begin()
    println("  T${late.id}, started later, reads a = ${db.read(late, "a")}")
    println("  chain a: ${db.chains["a"]}")
    db.commit(reader); db.commit(late)                                // read-only: nothing to check

    println("2. Two increments of the same key")
    val t1 = db.begin(); val t2 = db.begin()
    db.write(t1, "a", db.read(t1, "a") + 1)
    db.write(t2, "a", db.read(t2, "a") + 1)
    db.commit(t1); db.commit(t2)
    println("  a = ${db.latest("a")}; chain a: ${db.chains["a"]}")

    println("3. Vacuum")
    val old = db.begin()                                              // a long-running reader
    repeat(5) { val t = db.begin(); db.write(t, "a", db.read(t, "a") + 1); db.commit(t) }
    println("  ${db.chains.getValue("a").size} versions; vacuum removed ${db.vacuum()} while T${old.id} is open")
    println("  T${old.id} still reads a = ${db.read(old, "a")}")
    db.commit(old)
    println("  vacuum removed ${db.vacuum()} after it ended; chain a: ${db.chains["a"]}")
}
