import java.util.PriorityQueue
import java.util.Random

// A shared shopping list for two phones and a server: an add-wins OR-Set of items, plus a last-writer-wins
// quantity and "done" flag per item, stamped with Lamport clocks. Then a randomized convergence test.

data class Stamp(val time: Long, val replica: String) : Comparable<Stamp> {
    override fun compareTo(other: Stamp) = compareValuesBy(this, other, { it.time }, { it.replica })
}

data class Lww<T>(val value: T, val stamp: Stamp)

class ShoppingList(val replica: String, private val tieBreak: Boolean = true) {
    private var clock = 0L                                         // Lamport clock: max on merge, +1 per write
    private var tags = 0
    private val adds = sortedMapOf<String, MutableSet<String>>()
    private val tombstones = sortedSetOf<String>()
    private val qty = sortedMapOf<String, Lww<Int>>()
    private val done = sortedMapOf<String, Lww<Boolean>>()

    private fun stamp() = Stamp(++clock, replica)
    private fun <T> pick(a: Lww<T>, b: Lww<T>) =
        if (tieBreak) maxOf(a, b, compareBy { it.stamp }) else if (b.stamp.time > a.stamp.time) b else a

    fun contains(item: String) = adds[item].orEmpty().any { it !in tombstones }
    fun add(item: String, n: Int) {
        adds.getOrPut(item) { sortedSetOf() } += "$replica:${++tags}"
        qty[item] = Lww(n, stamp()); done[item] = Lww(false, stamp())
    }
    fun remove(item: String) { tombstones += adds[item].orEmpty() }
    fun setQty(item: String, n: Int) { if (contains(item)) qty[item] = Lww(n, stamp()) }
    fun check(item: String) { if (contains(item)) done[item] = Lww(true, stamp()) }

    fun merge(o: ShoppingList) {
        clock = maxOf(clock, o.clock)
        for ((e, t) in o.adds) adds.getOrPut(e) { sortedSetOf() } += t
        tombstones += o.tombstones
        for ((k, v) in o.qty) qty[k] = qty[k]?.let { pick(it, v) } ?: v
        for ((k, v) in o.done) done[k] = done[k]?.let { pick(it, v) } ?: v
    }
    fun copy() = ShoppingList(replica, tieBreak).also { it.merge(this); it.clock = clock; it.tags = tags }
    fun view() = adds.keys.filter(::contains).map { "$it x${qty[it]!!.value}" + if (done[it]!!.value) " done" else "" }
}

/** Phones A (0) and B (1) sync only with the server (2), over a channel that delays, loses and duplicates. */
fun converges(seed: Long, tieBreak: Boolean): Boolean {
    val rnd = Random(seed)
    val r = listOf(ShoppingList("A", tieBreak), ShoppingList("B", tieBreak), ShoppingList("S", tieBreak))
    val online = booleanArrayOf(true, true)
    class Msg(val at: Int, val seq: Int, val to: Int, val from: Int, val state: ShoppingList)
    val q = PriorityQueue<Msg>(compareBy({ it.at }, { it.seq }))
    var seq = 0
    fun send(now: Int, from: Int, to: Int) {
        if (rnd.nextDouble() < 0.2) return                                   // lost
        repeat(if (rnd.nextDouble() < 0.2) 2 else 1) { q += Msg(now + 1 + rnd.nextInt(50), seq++, to, from, r[from].copy()) }
    }
    val items = listOf("milk", "eggs", "bread", "tea", "rice", "apples")
    for (now in 0 until 4_000) {
        while (q.isNotEmpty() && q.peek().at <= now) {
            val m = q.poll()
            if (m.to < 2 && !online[m.to]) continue                          // a phone that is offline hears nothing
            r[m.to].merge(m.state)
            if (m.to == 2) send(now, 2, m.from)                              // the server answers with its state
        }
        for (p in 0..1) {
            if (now < 2_000 && rnd.nextInt(100) == 0) online[p] = !online[p]
            if (now >= 2_000) online[p] = true
            if (now < 2_000 && rnd.nextInt(15) == 0) {
                val item = items[rnd.nextInt(items.size)]
                when (rnd.nextInt(4)) {
                    0 -> r[p].add(item, 1 + rnd.nextInt(3))
                    1 -> r[p].remove(item)
                    2 -> r[p].setQty(item, 1 + rnd.nextInt(5))
                    else -> r[p].check(item)
                }
            }
            if (online[p] && now % 25 == p) send(now, p, 2)
        }
    }
    return r[0].view() == r[2].view() && r[1].view() == r[2].view()
}

fun main() {
    println("== Scenarios (A and B start in sync, edit offline, then sync through the server)")
    fun scenario(title: String, setup: (ShoppingList) -> Unit, onA: (ShoppingList) -> Unit, onB: (ShoppingList) -> Unit) {
        val s = ShoppingList("S"); val a = ShoppingList("A"); val b = ShoppingList("B")
        setup(a); s.merge(a); b.merge(s)
        onA(a); onB(b)
        s.merge(a); s.merge(b); a.merge(s); b.merge(s)
        println("%-44s A %s | B %s | S %s".format(title, a.view(), b.view(), s.view()))
    }
    scenario("A removes milk, B changes its quantity", { it.add("milk", 1) }, { it.remove("milk") }, { it.setQty("milk", 3) })
    scenario("A removes milk, B adds milk again", { it.add("milk", 1) }, { it.remove("milk") }, { it.add("milk", 2) })
    scenario("both set the eggs quantity at clock 3", { it.add("eggs", 1) }, { it.setQty("eggs", 6) }, { it.setQty("eggs", 12) })
    scenario("A ticks bread off, B changes its quantity", { it.add("bread", 1) }, { it.check("bread") }, { it.setQty("bread", 2) })

    println("== Randomized: 2,000 ticks of offline edits, flaky connectivity, 20% loss, 20% dup; then everyone online")
    for (tieBreak in listOf(true, false)) {
        val bad = (1L..500L).filter { !converges(it, tieBreak) }
        println("%-30s converged in %d of 500 seeds%s".format(if (tieBreak) "LWW with replica tie-break" else "LWW without tie-break",
            500 - bad.size, if (bad.isEmpty()) "" else "; first failure: seed ${bad.first()}"))
    }
}
