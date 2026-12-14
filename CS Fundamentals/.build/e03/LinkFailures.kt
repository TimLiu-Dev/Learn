import java.util.ArrayDeque

// How many network links can fail before sites A and B lose contact?
// Max flow with capacity 1 per link (both directions) = the most link-disjoint routes = the fewest links to cut.
val sites = listOf("A", "B", "C", "D", "E", "F", "G", "H")
val links = listOf("A-C", "A-D", "A-E", "C-D", "D-E", "C-E", "C-F", "E-H", "B-F", "B-G", "B-H", "F-G", "G-H")
    .map { it.split("-").map(sites::indexOf) }

fun reach(s: Int, open: (Int, Int) -> Boolean): Set<Int> {
    val seen = linkedSetOf(s)
    val queue = ArrayDeque(listOf(s))
    while (queue.isNotEmpty()) {
        val u = queue.removeFirst()
        for (v in sites.indices) if (open(u, v) && seen.add(v)) queue.addLast(v)
    }
    return seen
}

fun main() {
    val n = sites.size; val s = 0; val t = 1
    val cap = Array(n) { IntArray(n) }
    for ((u, v) in links) { cap[u][v] = 1; cap[v][u] = 1 }  // a two-way link: one unit each way
    var flow = 0
    while (true) {
        val parent = IntArray(n) { -1 }.also { it[s] = s }
        val queue = ArrayDeque(listOf(s))
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            for (v in 0 until n) if (parent[v] == -1 && cap[u][v] > 0) { parent[v] = u; queue.addLast(v) }
        }
        if (parent[t] == -1) break
        var v = t
        while (v != s) { val u = parent[v]; cap[u][v]--; cap[v][u]++; v = u }
        flow++
    }
    val side = reach(s) { u, v -> cap[u][v] > 0 }
    val cut = links.filter { (u, v) -> (u in side) != (v in side) }.map { (u, v) -> sites[u] + "-" + sites[v] }
    println("link-disjoint routes A to B: $flow")
    println("min cut: $cut")

    // Brute force: the smallest set of failed links that separates A from B.
    val smallest = (0 until (1 shl links.size)).filter { mask ->
        val up = links.filterIndexed { i, _ -> (mask shr i) and 1 == 0 }
        t !in reach(s) { u, v -> up.any { it == listOf(u, v) || it == listOf(v, u) } }
    }.minOf { Integer.bitCount(it) }
    println("brute force: fewest failures that cut A from B = $smallest")
}
