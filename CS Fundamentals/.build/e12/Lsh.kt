import java.util.BitSet
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Part 2: random-hyperplane LSH. Each hyperplane gives one bit, sign(r · v); close vectors agree on most bits.
class LshIndex(private val data: Array<FloatArray>, bits: Int, tables: Int, seed: Long) {
    private val rnd = Random(seed)
    private val planes = Array(tables) { Array(bits) { FloatArray(data[0].size) { rnd.nextGaussian().toFloat() } } }
    private val buckets = Array(tables) { HashMap<Int, MutableList<Int>>() }

    init {
        for (id in data.indices) for (t in planes.indices) buckets[t].getOrPut(signature(t, data[id])) { mutableListOf() }.add(id)
    }

    private fun signature(t: Int, v: FloatArray): Int {
        var sig = 0
        for (i in planes[t].indices) if (dot(planes[t][i], v) >= 0) sig = sig or (1 shl i)
        return sig
    }

    // Everything that shares a bucket with q in at least one table.
    fun candidates(q: FloatArray): IntArray {
        val seen = BitSet(data.size)
        for (t in planes.indices) buckets[t][signature(t, q)]?.forEach { seen.set(it) }
        return seen.stream().toArray()
    }

    fun search(q: FloatArray, k: Int): IntArray = topK(data, q, k, candidates(q))   // exact re-rank of the candidates
}

fun main() {
    val rnd = Random(1)                                            // how often does one hyperplane agree?
    val u = normalize(FloatArray(128) { rnd.nextGaussian().toFloat() })
    val w0 = FloatArray(128) { rnd.nextGaussian().toFloat() }
    val uw = dot(u, w0)
    val w = normalize(FloatArray(128) { w0[it] - uw * u[it] })     // w is orthogonal to u
    for (degrees in intArrayOf(15, 45, 90, 135)) {
        val theta = degrees * PI / 180
        val v = FloatArray(128) { (cos(theta) * u[it] + sin(theta) * w[it]).toFloat() }
        var agree = 0
        repeat(10_000) {
            val r = FloatArray(128) { rnd.nextGaussian().toFloat() }
            if ((dot(r, u) >= 0) == (dot(r, v) >= 0)) agree++
        }
        println(fmt("angle %3d deg: bits agree %.3f of the time, formula 1 - angle/180 = %.3f", degrees, agree / 10_000.0, 1 - degrees / 180.0))
    }

    val all = dataset(50_200, 128, 100, 42)
    val data = all.copyOfRange(0, 50_000)
    val queries = all.copyOfRange(50_000, 50_200).toList()
    val ids = IntArray(data.size) { it }
    val (exactMs, truth) = msPerQuery(queries) { topK(data, it, 10, ids) }
    println(fmt("exact:            %6.2f ms/query  recall@10 1.000", exactMs))
    for ((bits, tables) in listOf(8 to 1, 8 to 8, 8 to 32, 10 to 32, 12 to 32, 12 to 64)) {
        val t0 = System.nanoTime()
        val index = LshIndex(data, bits, tables, 99)
        val buildMs = (System.nanoTime() - t0) / 1e6
        val (ms, found) = msPerQuery(queries) { index.search(it, 10) }
        val cands = queries.map { index.candidates(it).size }.average()
        val rec = found.indices.map { recall(found[it], truth[it]) }.average()
        println(fmt("bits=%2d tables=%2d %6.2f ms/query  recall@10 %.3f  candidates %7.0f  build %5.0f ms", bits, tables, ms, rec, cands, buildMs))
    }
}
