import java.util.Random

// Two phones count the same thing while offline. Which merge function gives the right total?

/** Grow-only counter: one entry per replica; a replica only ever raises its own entry. */
data class GCounter(val counts: Map<String, Long> = emptyMap()) {
    fun increment(replica: String) = GCounter(counts + (replica to (counts[replica] ?: 0L) + 1))
    fun value() = counts.values.sum()
    fun merge(o: GCounter) =
        GCounter((counts.keys + o.counts.keys).associateWith { maxOf(counts[it] ?: 0L, o.counts[it] ?: 0L) })
}

/** Increments and decrements as two grow-only counters. */
data class PNCounter(val p: GCounter = GCounter(), val n: GCounter = GCounter()) {
    fun increment(replica: String) = copy(p = p.increment(replica))
    fun decrement(replica: String) = copy(n = n.increment(replica))
    fun value() = p.value() - n.value()
    fun merge(o: PNCounter) = PNCounter(p.merge(o.p), n.merge(o.n))
}

/** Checks the three laws on random triples; returns e.g. "ok" or the first counterexample. */
fun <T> laws(rnd: Random, gen: (Random) -> T, merge: (T, T) -> T): List<String> {
    var comm = "ok"; var assoc = "ok"; var idem = "ok"
    repeat(10_000) {
        val (a, b, c) = Triple(gen(rnd), gen(rnd), gen(rnd))
        if (comm == "ok" && merge(a, b) != merge(b, a)) comm = "FAILS"
        if (assoc == "ok" && merge(merge(a, b), c) != merge(a, merge(b, c))) assoc = "FAILS"
        if (idem == "ok" && merge(a, a) != a) idem = "FAILS: $a merged with itself is ${merge(a, a)}"
    }
    return listOf(comm, assoc, idem)
}

fun randomG(rnd: Random) = GCounter(listOf("A", "B", "C").filter { rnd.nextBoolean() }.associateWith { rnd.nextInt(6).toLong() })

fun main() {
    val rnd = Random(25)
    println("== The three laws, 10,000 random triples each")
    println("%-16s %-12s %-12s %s".format("merge", "commutative", "associative", "idempotent"))
    val rows = listOf(
        "max of one Long" to laws(rnd, { it.nextInt(10).toLong() }, ::maxOf),
        "sum of one Long" to laws(rnd, { it.nextInt(10).toLong() }) { a, b -> a + b },
        "G-Counter" to laws(rnd, ::randomG) { a, b -> a.merge(b) },
        "PN-Counter" to laws(rnd, { PNCounter(randomG(it), randomG(it)) }) { a, b -> a.merge(b) },
    )
    for ((name, r) in rows) println("%-16s %-12s %-12s %s".format(name, r[0], r[1], r[2]))

    println("== Two phones each add 1 offline, sync, then sync again (a duplicate message)")
    fun <T> story(name: String, start: T, inc: (T, String) -> T, merge: (T, T) -> T, value: (T) -> Long) {
        var a = inc(start, "A"); var b = inc(start, "B")
        val (a1, b1) = merge(a, b) to merge(b, a); a = a1; b = b1
        val once = value(a)
        a = merge(a, b)
        println("%-16s after sync: %d and %d; after the duplicate: %d (want 2)".format(name, once, value(b), value(a)))
    }
    story("max of one Long", 0L, { x, _ -> x + 1 }, ::maxOf) { it }
    story("sum of one Long", 0L, { x, _ -> x + 1 }, { x, y -> x + y }) { it }
    story("G-Counter", GCounter(), GCounter::increment, GCounter::merge, GCounter::value)
    val pn = PNCounter().increment("A").increment("A").merge(PNCounter().decrement("B"))
    println("PN-Counter       A adds 2, B removes 1: ${pn.value()}, state $pn")
}
