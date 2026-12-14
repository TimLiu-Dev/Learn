// Final: one interface, three modes, one report. Compile with Vec.kt, Lsh.kt and Nsw.kt.
interface VectorIndex {
    fun search(q: FloatArray, k: Int): IntArray
}

class ExactIndex(private val data: Array<FloatArray>) : VectorIndex {
    private val ids = IntArray(data.size) { it }
    override fun search(q: FloatArray, k: Int) = topK(data, q, k, ids)
}

fun main(args: Array<String>) {
    val all = dataset(50_200, 128, 100, 42)                        // 50,000 indexed + 200 queries, seeded
    val data = all.copyOfRange(0, 50_000)
    val queries = all.copyOfRange(50_000, 50_200).toList()
    val modes: Map<String, () -> VectorIndex> = mapOf(
        "exact" to { ExactIndex(data) },
        "lsh" to { LshIndex(data, 10, 32, 99).let { lsh -> object : VectorIndex { override fun search(q: FloatArray, k: Int) = lsh.search(q, k) } } },
        "nsw" to { NswIndex(data, 16, 64).let { nsw -> object : VectorIndex { override fun search(q: FloatArray, k: Int) = nsw.search(q, k, 50) } } })
    val wanted = if (args.isEmpty()) modes.keys.toList() else args.toList()

    val truth = msPerQuery(queries) { ExactIndex(data).search(it, 10) }.second
    println("mode    build s  ms/query  recall@10")
    for (name in wanted) {
        val t0 = System.nanoTime()
        val index = modes.getValue(name)()
        val build = (System.nanoTime() - t0) / 1e9
        val (ms, found) = msPerQuery(queries) { index.search(it, 10) }
        val rec = found.indices.map { recall(found[it], truth[it]) }.average()
        println(fmt("%-6s %8.2f %9.3f %10.3f", name, build, ms, rec))
    }
}
