// The final: a click-stream pipeline over an in-process partitioned log.
// Producer (keyed by user, with retries that duplicate) -> 3 partitions -> a consumer group of two
// members that crash at random -> per-minute event-time windows with a watermark -> an upsert sink.
import java.util.Random
import java.util.TreeMap

data class Click(val id: Int, val user: String, val page: String, val time: Int, val arrival: Int)

enum class Bug { NONE, NO_DEDUP, OFFSET_WITHOUT_STATE, PROCESSING_TIME }

const val PARTITIONS = 3; const val MINUTE = 60; const val DELAY = 20; const val LATENESS = 30
val PAGES = listOf("/home", "/cart", "/pay", "/search")

fun partitionFor(user: String) = Math.floorMod(user.hashCode(), PARTITIONS)

// One partition's operator state. Copying it is the checkpoint.
class State(var offset: Int = 0, var maxSeen: Int = Int.MIN_VALUE,
            val windows: TreeMap<Int, TreeMap<String, MutableList<Int>>> = TreeMap(),   // start -> page -> click ids
            val fired: MutableSet<Int> = HashSet()) {
    fun copy() = State(offset, maxSeen, TreeMap(windows.mapValues { (_, pages) ->
        TreeMap(pages.mapValues { it.value.toMutableList() }) }), HashSet(fired))
    val watermark get() = if (maxSeen == Int.MIN_VALUE) Int.MIN_VALUE else maxSeen - DELAY
}

class Run(val seed: Int, val bug: Bug = Bug.NONE, val veryLate: Boolean = false) {
    val rnd = Random(seed.toLong())
    val log = List(PARTITIONS) { mutableListOf<Click>() }
    val clicks = mutableListOf<Click>()
    val sink = TreeMap<String, Int>()                // "p|start|page" -> count, written by upsert
    val late = sortedSetOf<Int>()
    var duplicates = 0; var crashes = 0; var maxDisorder = 0

    fun produce() {
        repeat(300) { i ->
            val time = rnd.nextInt(5 * MINUTE)
            clicks += Click(i, "u${rnd.nextInt(20)}", PAGES[rnd.nextInt(PAGES.size)], time, time + rnd.nextInt(DELAY + 1))
        }
        if (veryLate) clicks += Click(300, "u1", "/home", 5, 5 * MINUTE + 50)
        var maxTime = Int.MIN_VALUE
        for (c in clicks.sortedWith(compareBy({ it.arrival }, { it.id }))) {     // the order they reach the log
            maxDisorder = maxOf(maxDisorder, maxTime - c.time); maxTime = maxOf(maxTime, c.time)
            log[partitionFor(c.user)] += c
            if (rnd.nextInt(10) == 0) { log[partitionFor(c.user)] += c; duplicates++ }   // ack lost, resent
        }
    }

    fun process(st: State, p: Int, c: Click) {
        val t = if (bug == Bug.PROCESSING_TIME) c.arrival else c.time
        val start = t - Math.floorMod(t, MINUTE)
        if (start + MINUTE + LATENESS <= st.watermark) { late += c.id; return }
        val ids = st.windows.getOrPut(start) { TreeMap() }.getOrPut(c.page) { mutableListOf() }
        if (bug == Bug.NO_DEDUP || c.id !in ids) ids += c.id                         // dedupe inside the window
        if (start in st.fired) emit(st, p, start)
        st.maxSeen = maxOf(st.maxSeen, t)
        advance(st, p, st.watermark)
    }

    fun advance(st: State, p: Int, wm: Int) {
        for (start in st.windows.headMap(wm - MINUTE, true).keys) if (st.fired.add(start)) emit(st, p, start)
        st.windows.headMap(wm - MINUTE - LATENESS, true).clear()
    }

    fun emit(st: State, p: Int, start: Int) {
        for ((page, ids) in st.windows.getValue(start)) sink["$p|$start|$page"] = ids.size
    }

    fun consume() {
        val committed = HashMap<Int, State>()            // partition -> checkpoint (offset + state, committed together)
        val live = HashMap<Int, State>()                 // in-memory state of whoever owns the partition now
        val members = sortedSetOf("c1", "c2")
        var away: String? = null
        while ((0 until PARTITIONS).any { (committed[it]?.offset ?: 0) < log[it].size }) {
            val ms = members.filter { it != away }
            away = null
            for ((i, m) in ms.withIndex()) for (p in (0 until PARTITIONS).filter { it % ms.size == i }) {
                val st = live.getOrPut(p) {                                      // (re)assigned: restore
                    val cp = committed[p] ?: State()
                    if (bug == Bug.OFFSET_WITHOUT_STATE) State(offset = cp.offset) else cp.copy()
                }
                for (c in log[p].subList(st.offset, minOf(log[p].size, st.offset + 5))) {
                    if (rnd.nextInt(100) < 3) {                                  // crash: m loses its memory
                        crashes++; away = m
                        (0 until PARTITIONS).filter { it % ms.size == i }.forEach { live.remove(it) }
                        break
                    }
                    process(st, p, c); st.offset++
                }
                if (away == m) break
                committed[p] = st.copy()                                         // commit offset + state
            }
        }
        for (p in 0 until PARTITIONS) advance(committed[p] ?: State(), p, Int.MAX_VALUE)   // end of input
    }

    fun report(): Map<String, Int> {
        val out = TreeMap<String, Int>()
        for ((k, n) in sink) { val (_, start, page) = k.split("|"); out.merge("${mmss(start.toInt())} $page", n, Int::plus) }
        return out.filterValues { it > 0 }
    }

    fun truth(): Map<String, Int> = TreeMap(clicks.filter { it.id !in late }
        .groupingBy { "${mmss(it.time - Math.floorMod(it.time, MINUTE))} ${it.page}" }.eachCount())
}

fun mmss(t: Int) = "%02d:%02d".format(t / 60, t % 60)

fun run(seed: Int, bug: Bug = Bug.NONE, veryLate: Boolean = false) = Run(seed, bug, veryLate).apply { produce(); consume() }

fun main() {
    val r = run(seed = 1)
    println("seed 1: ${r.clicks.size} clicks, ${r.duplicates} duplicated in the log, out of order by up to ${r.maxDisorder} s, ${r.crashes} crashes")
    println("partition sizes: ${r.log.map { it.size }}")
    println("first minute: " + r.report().filterKeys { it.startsWith("00:00") })
    println("counts match: ${r.report() == r.truth()}")

    val ok = (1..200).count { s -> run(s).let { it.report() == it.truth() } }
    println("200 seeds: $ok match, crashes in total ${(1..200).sumOf { run(it).crashes }}")

    val l = run(seed = 1, veryLate = true)
    println("very late click: side output ${l.late}, counts match: ${l.report() == l.truth()}")

    for (bug in listOf(Bug.NO_DEDUP, Bug.OFFSET_WITHOUT_STATE, Bug.PROCESSING_TIME)) {
        val bad = (1..200).count { s -> run(s, bug).let { it.report() != it.truth() } }
        println("seeded bug $bug: $bad of 200 seeds give wrong counts")
    }
}
