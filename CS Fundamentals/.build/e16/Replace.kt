// Page replacement: which resident page goes when a new one must come in?
// Each policy returns a trace: H for a hit, M for a miss (a page fault).
fun fifo(refs: List<Int>, frames: Int): String {
    val mem = ArrayDeque<Int>()
    return refs.joinToString("") { p ->
        if (p in mem) "H" else {
            if (mem.size == frames) mem.removeFirst()    // evict the page that came in first
            mem.addLast(p); "M"
        }
    }
}

fun lru(refs: List<Int>, frames: Int): String {
    val mem = ArrayDeque<Int>()                          // front = least recently used
    return refs.joinToString("") { p ->
        val hit = mem.remove(p)
        if (!hit && mem.size == frames) mem.removeFirst()
        mem.addLast(p)
        if (hit) "H" else "M"
    }
}

fun opt(refs: List<Int>, frames: Int): String {
    val mem = mutableListOf<Int>()
    return refs.indices.joinToString("") { i ->
        val p = refs[i]
        if (p in mem) "H" else {
            if (mem.size == frames) {                     // evict the page needed furthest in the future
                val future = refs.subList(i + 1, refs.size)
                mem.remove(mem.maxBy { q -> future.indexOf(q).let { if (it < 0) Int.MAX_VALUE else it } })
            }
            mem += p; "M"
        }
    }
}

fun clock(refs: List<Int>, frames: Int): String {
    val page = IntArray(frames) { -1 }
    val use = BooleanArray(frames)
    var hand = 0
    return refs.joinToString("") { p ->
        val slot = page.indexOf(p)
        if (slot >= 0) { use[slot] = true; "H" } else {
            while (use[hand]) { use[hand] = false; hand = (hand + 1) % frames }   // second chance
            page[hand] = p; use[hand] = true; hand = (hand + 1) % frames
            "M"
        }
    }
}

fun main() {
    val policies = listOf("FIFO" to ::fifo, "LRU" to ::lru, "OPT" to ::opt, "CLOCK" to ::clock)
    val stream = listOf(0, 1, 2, 0, 1, 3, 0, 3, 1, 2, 1)                 // OSTEP ch. 22, 3 frames
    println("stream $stream, 3 frames")
    for ((name, f) in policies) {
        val trace = f(stream, 3)
        println("%-5s %s  hits %d/11".format(name, trace, trace.count { it == 'H' }))
    }
    val belady = listOf(1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5)
    println("\nBelady's stream, page faults by frame count")
    println("frames   1  2  3  4  5")
    for ((name, f) in policies.take(2))
        println("%-5s  ".format(name) + (1..5).joinToString("") { "%3d".format(f(belady, it).count { c -> c == 'M' }) })
    println("\nLRU, 4 frames, a loop over k pages repeated 10 times")
    for (k in 3..6) {
        val loop = List(10) { (0 until k).toList() }.flatten()
        val faults = lru(loop, 4).count { it == 'M' }
        println("k=$k  faults ${faults}/${loop.size} (${100 * faults / loop.size}%)")
    }
}
