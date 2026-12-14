// Two halves of exactly-once: a broker that drops retried duplicates (idempotent producer),
// and a consumer that stores its offset in the same place as its output.

class Broker(private val idempotent: Boolean) {
    val log = mutableListOf<String>()
    private val lastSeq = HashMap<Long, Int>()          // producer id -> last sequence number written

    fun append(producerId: Long, seq: Int, value: String): String {
        if (idempotent) {
            val last = lastSeq[producerId] ?: -1
            if (seq <= last) return "DUPLICATE"           // already written: ack again, write nothing
            if (seq != last + 1) return "OUT_OF_ORDER (expected ${last + 1})"
            lastSeq[producerId] = seq
        }
        log += value
        return "OK"
    }
}

// The producer resends until it gets an answer. The network loses the first answer for "b".
fun produce(broker: Broker): List<String> {
    var lostAcks = 1
    for ((seq, v) in listOf("a", "b", "c").withIndex()) {
        while (true) {
            val reply = broker.append(producerId = 7, seq = seq, value = v)
            if (v == "b" && lostAcks > 0) { lostAcks--; continue }   // reply lost: retry
            check(reply == "OK" || reply == "DUPLICATE")
            break
        }
    }
    return broker.log
}

val clicks = listOf("/home", "/cart", "/home", "/pay", "/home", "/cart")

// A "database" whose single write method is atomic, like one SQL transaction.
class Db { var counts = mapOf<String, Int>(); var offset = 0 }

class Crash : RuntimeException()

// Counts clicks per page. Every state change is a step; the run dies just before step crashAt.
fun countClicks(db: Db, committed: IntArray, offsetInDb: Boolean, crashAt: Int) {
    var steps = 0
    fun step() { if (steps++ == crashAt) throw Crash() }
    var pos = if (offsetInDb) db.offset else committed[0]          // where a restarted consumer resumes
    while (pos < clicks.size) {
        val page = clicks[pos]
        val newCounts = db.counts + (page to (db.counts[page] ?: 0) + 1)
        step()
        if (offsetInDb) { db.counts = newCounts; db.offset = pos + 1 }   // one transaction
        else {
            db.counts = newCounts
            step()
            committed[0] = pos + 1                                        // separate offset commit
        }
        pos++
    }
}

fun main() {
    println("idempotence off: log = ${produce(Broker(idempotent = false))}")
    println("idempotence on:  log = ${produce(Broker(idempotent = true))}")
    val b = Broker(idempotent = true)
    println("seq 0 -> ${b.append(9, 0, "x")}, seq 2 -> ${b.append(9, 2, "z")}")

    val truth = clicks.groupingBy { it }.eachCount()
    println("truth: $truth")
    for (offsetInDb in listOf(false, true)) {
        var wrong = 0; var points = 0; var example = ""
        for (crashAt in 0..20) {
            val db = Db(); val committed = intArrayOf(0)
            try { countClicks(db, committed, offsetInDb, crashAt) } catch (e: Crash) {
                points++
                countClicks(db, committed, offsetInDb, crashAt = -1)      // restart, no crash this time
                if (db.counts != truth) { wrong++; if (example == "") example = " e.g. ${db.counts}" }
            }
        }
        println((if (offsetInDb) "offset in the same transaction: " else "offset committed separately:    ") +
                "$points crash points, $wrong wrong$example")
    }
}
