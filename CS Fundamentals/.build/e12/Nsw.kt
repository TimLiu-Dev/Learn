import java.util.BitSet
import java.util.PriorityQueue

// Part 3: a navigable small-world graph, i.e. one layer of HNSW. Each new node links both ways to the
// m nearest nodes already in the graph, found by searching the graph itself.
class NswIndex(private val data: Array<FloatArray>, m: Int, efConstruction: Int) {
    private val links = Array(data.size) { mutableListOf<Int>() }
    var distances = 0L                                             // dot products computed by searches so far

    init {
        for (id in 1 until data.size) {
            for (n in search(data[id], m, efConstruction)) { links[id] += n; links[n] += id }
        }
        distances = 0
    }

    // Beam search from node 0: keep the ef best nodes seen, always expand the closest unexpanded one,
    // and stop when the closest one left can't beat the worst of the ef. With ef = 1 it's plain greedy search.
    fun search(q: FloatArray, k: Int, ef: Int): IntArray {
        val worstFirst = compareBy<Hit> { it.score }.thenByDescending { it.id }
        val best = PriorityQueue(worstFirst)                       // at most ef results, worst on top
        val frontier = PriorityQueue(worstFirst.reversed())        // nodes to expand, closest on top
        val seen = BitSet(data.size)
        val start = Hit(0, dot(data[0], q)).also { distances++ }
        seen.set(0); best += start; frontier += start
        while (frontier.isNotEmpty()) {
            val c = frontier.poll()
            if (best.size >= ef && worstFirst.compare(c, best.peek()) < 0) break
            for (n in links[c.id]) {
                if (seen[n]) continue
                seen.set(n)
                val h = Hit(n, dot(data[n], q)).also { distances++ }
                if (best.size < ef || worstFirst.compare(h, best.peek()) > 0) {
                    frontier += h; best += h
                    if (best.size > ef) best.poll()
                }
            }
        }
        return best.sortedWith(worstFirst.reversed()).take(k).map { it.id }.toIntArray()
    }
}

fun main() {
    val all = dataset(50_200, 128, 100, 42)
    val data = all.copyOfRange(0, 50_000)
    val queries = all.copyOfRange(50_000, 50_200).toList()
    val ids = IntArray(data.size) { it }
    val (exactMs, truth) = msPerQuery(queries) { topK(data, it, 10, ids) }
    println(fmt("exact:   %6.3f ms/query  recall@10 1.000  dot products/query 50000", exactMs))

    val t0 = System.nanoTime()
    val index = NswIndex(data, m = 16, efConstruction = 64)          // pgvector's HNSW defaults
    println(fmt("built NSW (m=16, efConstruction=64) in %.1f s", (System.nanoTime() - t0) / 1e9))

    val greedyHits = queries.indices.count { index.search(queries[it], 1, 1)[0] == truth[it][0] }
    println(fmt("greedy (ef=1) finds the true nearest neighbour for %d of %d queries", greedyHits, queries.size))
    repeat(3) { queries.forEach { index.search(it, 10, 100) } }     // extra JIT warm-up
    for (ef in intArrayOf(10, 20, 50, 100)) {
        val (ms, found) = msPerQuery(queries) { index.search(it, 10, ef) }
        index.distances = 0
        queries.forEach { index.search(it, 10, ef) }
        val rec = found.indices.map { recall(found[it], truth[it]) }.average()
        println(fmt("ef=%3d: %6.3f ms/query  recall@10 %.3f  dot products/query %5d", ef, ms, rec, index.distances / queries.size))
    }
}
