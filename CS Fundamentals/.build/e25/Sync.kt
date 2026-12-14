import java.util.PriorityQueue
import java.util.Random

// Two devices edit a shared counter and set, and sync over a channel that delays, loses and duplicates messages.
// State-based: send your whole state now and then, and merge what arrives. Op-based: send each operation once.

class Replica(val name: String) {
    val counts = sortedMapOf<String, Long>()                     // a G-Counter
    val adds = sortedMapOf<String, MutableSet<String>>()         // an OR-Set
    val tombstones = sortedSetOf<String>()
    private var tags = 0

    fun increment() = counts.merge(name, 1L, Long::plus)
    fun add(e: String) = "$name:${++tags}".also { adds.getOrPut(e) { sortedSetOf() } += it }
    fun remove(e: String) = adds[e].orEmpty().toSet().also { tombstones += it }
    fun merge(o: Replica) {
        for ((k, v) in o.counts) counts.merge(k, v, ::maxOf)
        for ((e, t) in o.adds) adds.getOrPut(e) { sortedSetOf() } += t
        tombstones += o.tombstones
    }
    fun copy() = Replica(name).also { it.merge(this) }
    fun size() = counts.size + adds.values.sumOf { it.size } + tombstones.size
    fun view() = "${counts.values.sum()} ${adds.keys.filter { e -> adds[e]!!.any { it !in tombstones } }}"
}

sealed interface Payload
data class State(val r: Replica) : Payload
data object Inc : Payload
data class Add(val e: String, val tag: String) : Payload
data class Remove(val tags: Set<String>) : Payload

class Channel(private val rnd: Random, private val loss: Double, private val dup: Double) {
    private class Msg(val at: Int, val seq: Int, val to: Int, val p: Payload)
    private val q = PriorityQueue<Msg>(compareBy({ it.at }, { it.seq }))
    private var seq = 0
    fun send(now: Int, to: Int, p: Payload) {
        if (rnd.nextDouble() < loss) return
        val copies = if (rnd.nextDouble() < dup) 2 else 1
        repeat(copies) { q += Msg(now + 1 + rnd.nextInt(100), seq++, to, p) }
    }
    fun due(now: Int): List<Pair<Int, Payload>> {
        val out = mutableListOf<Pair<Int, Payload>>()
        while (q.isNotEmpty() && q.peek().at <= now) q.poll().let { out += it.to to it.p }
        return out
    }
}

/** Returns true if both replicas end with the same view; [sent] collects message sizes. */
fun run(seed: Long, opBased: Boolean, loss: Double, dup: Double, sent: MutableList<Int>): Boolean {
    val rnd = Random(seed)
    val net = Channel(rnd, loss, dup)
    val r = listOf(Replica("A"), Replica("B"))
    val items = listOf("milk", "eggs", "bread", "tea")
    for (now in 0 until 3_000) {
        for ((to, p) in net.due(now)) when (p) {
            is State -> r[to].merge(p.r)
            Inc -> r[to].counts.merge(r[1 - to].name, 1L, Long::plus)
            is Add -> r[to].adds.getOrPut(p.e) { sortedSetOf() } += p.tag
            is Remove -> r[to].tombstones += p.tags
        }
        for (i in 0..1) {
            val other = 1 - i
            if (now < 1_000 && rnd.nextInt(20) == 0) {                 // a local edit, applied at once
                val e = items[rnd.nextInt(items.size)]
                val op: Payload = when (rnd.nextInt(4)) {
                    0, 1 -> { r[i].increment(); Inc }
                    2 -> Add(e, r[i].add(e))
                    else -> Remove(r[i].remove(e))
                }
                if (opBased) { net.send(now, other, op); sent += 1 }
            }
            if (!opBased && now % 20 == i) {                             // anti-entropy: ship the whole state
                net.send(now, other, State(r[i].copy())); sent += r[i].size()
            }
        }
    }
    return r[0].view() == r[1].view()
}

data class Setup(val label: String, val opBased: Boolean, val loss: Double, val dup: Double)

fun main() {
    println("1,000 seeds; 2 devices edit for 1,000 ticks, then the channel runs 2,000 more; delays 1-100 ticks")
    println("%-34s %-16s %s".format("design / channel", "converged", "avg message size"))
    for ((label, opBased, loss, dup) in listOf(
        Setup("state-based, 20% loss, 20% dup", false, 0.2, 0.2),
        Setup("op-based, 20% loss, 20% dup", true, 0.2, 0.2),
        Setup("op-based, 0% loss, 20% dup", true, 0.0, 0.2),
        Setup("op-based, reliable exactly-once", true, 0.0, 0.0),
    )) {
        val sizes = mutableListOf<Int>()
        val ok = (1L..1_000L).count { run(it, opBased, loss, dup, sizes) }
        println("%-34s %-16s %.1f entries".format(label, "$ok of 1000", sizes.average()))
    }
}
