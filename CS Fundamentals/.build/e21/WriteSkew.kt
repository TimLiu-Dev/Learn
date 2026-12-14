// Write skew under snapshot isolation, and a simplified SSI check that catches it.
class Tx(val id: Int, val start: Long) {
    val reads = mutableSetOf<String>()
    val writes = mutableMapOf<String, Int>()
    var commitTs = Long.MAX_VALUE                     // MAX = still running
    var state = "active"
}

class SnapshotDb(init: Map<String, Int>, private val ssi: Boolean) {
    private var clock = 1L
    private val chains = init.mapValues { mutableListOf(it.value to 1L) }.toMutableMap()   // (value, commit ts)
    private val txs = mutableListOf<Tx>()

    fun begin() = Tx(txs.size + 1, clock).also { txs += it }
    fun read(t: Tx, k: String): Int {
        t.reads += k
        return t.writes[k] ?: chains.getValue(k).last { it.second <= t.start }.first     // snapshot read
    }
    fun write(t: Tx, k: String, v: Int) { t.writes[k] = v }
    fun latest(k: String) = chains.getValue(k).last().first

    // Two transactions are concurrent if neither committed before the other started.
    private fun concurrent(a: Tx, b: Tx) = a !== b && a.state != "aborted" && b.state != "aborted" &&
        a.start < b.commitTs && b.start < a.commitTs
    // a -rw-> b: a read a key that b writes, and a's snapshot can't see b's write. So a "runs before" b.
    private fun rw(a: Tx, b: Tx) = concurrent(a, b) && a.reads.any { it in b.writes }

    fun commit(t: Tx): Boolean {
        if (t.writes.keys.any { k -> chains.getValue(k).last().second > t.start })
            return abort(t, "first committer wins")
        if (ssi) {
            val others = txs.filter { concurrent(it, t) }
            val inn = others.filter { rw(it, t) }; val out = others.filter { rw(t, it) }
            if (inn.isNotEmpty() && out.isNotEmpty())                                    // t is the pivot
                return abort(t, "pivot: rw in from ${inn.joinToString { "T${it.id}" }}, out to ${out.joinToString { "T${it.id}" }}")
            for (b in others.filter { it.state == "committed" }) {                       // a committed pivot next to t
                if (rw(t, b) && txs.any { rw(b, it) }) return abort(t, "T${b.id} is a committed pivot")
                if (rw(b, t) && txs.any { rw(it, b) }) return abort(t, "T${b.id} is a committed pivot")
            }
        }
        t.commitTs = ++clock; t.state = "committed"
        t.writes.forEach { (k, v) -> chains.getValue(k) += v to t.commitTs }
        println("  T${t.id} COMMIT")
        return true
    }
    private fun abort(t: Tx, why: String): Boolean { t.state = "aborted"; println("  T${t.id} ABORT ($why)"); return false }
}

// The doctors' rule: you may go off call only if someone else stays on call.
fun goOffCall(db: SnapshotDb, t: Tx, me: String) {
    val onCall = db.read(t, "alice") + db.read(t, "bob")
    if (onCall >= 2) db.write(t, me, 0)
}

fun doctors(ssi: Boolean) {
    val db = SnapshotDb(mapOf("alice" to 1, "bob" to 1), ssi)
    val t1 = db.begin(); val t2 = db.begin()
    goOffCall(db, t1, "alice")            // both read 2 on call, from the same snapshot...
    goOffCall(db, t2, "bob")
    db.commit(t1); db.commit(t2)          // ...and write DIFFERENT rows, so first-committer-wins never fires
    println("  on call now: ${db.latest("alice") + db.latest("bob")}")
}

fun main() {
    println("1. Doctors under snapshot isolation"); doctors(ssi = false)
    println("2. Doctors under SI + simplified SSI"); doctors(ssi = true)

    println("3. Disjoint work under SSI: no reason to abort")
    val db = SnapshotDb(mapOf("x" to 0, "y" to 0), ssi = true)
    val t1 = db.begin(); val t2 = db.begin()
    db.write(t1, "x", db.read(t1, "x") + 1)
    db.write(t2, "y", db.read(t2, "y") + 1)
    db.commit(t1); db.commit(t2)
    println("  x = ${db.latest("x")}, y = ${db.latest("y")}")
}
