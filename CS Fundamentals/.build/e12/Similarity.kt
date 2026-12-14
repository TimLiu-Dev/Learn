import java.util.Random
import kotlin.math.sqrt

// Part 1: three similarity measures, the curse of dimensionality, and exact k-NN with a heap.
fun cosine(a: FloatArray, b: FloatArray) = dot(a, b) / (sqrt(dot(a, a)) * sqrt(dot(b, b)))
fun euclid(a: FloatArray, b: FloatArray): Float {
    var s = 0f
    for (i in a.indices) s += (a[i] - b[i]) * (a[i] - b[i])
    return sqrt(s)
}

fun main() {
    val a = floatArrayOf(3f, 4f)
    val b = floatArrayOf(4f, 3f)
    val c = floatArrayOf(6f, 8f)                                   // same direction as a, twice as long
    println(fmt("a,b: dot=%.2f cos=%.4f dist=%.4f", dot(a, b), cosine(a, b), euclid(a, b)))
    println(fmt("a,c: dot=%.2f cos=%.4f dist=%.4f", dot(a, c), cosine(a, c), euclid(a, c)))
    val (ua, ub) = normalize(a) to normalize(b)
    println(fmt("unit a,b: dot=%.4f dist^2=%.4f 2-2cos=%.4f", dot(ua, ub), euclid(ua, ub) * euclid(ua, ub), 2 - 2 * dot(ua, ub)))

    val rnd = Random(7)                                            // the curse of dimensionality
    for (d in intArrayOf(2, 10, 100, 1000)) {
        val points = Array(2000) { FloatArray(d) { rnd.nextFloat() } }
        val q = FloatArray(d) { rnd.nextFloat() }
        val dists = points.map { euclid(it, q) }
        println(fmt("d=%4d nearest=%.3f farthest=%.3f farthest/nearest=%.2f", d, dists.min(), dists.max(), dists.max() / dists.min()))
    }

    val all = dataset(50_200, 128, 100, 42)
    val data = all.copyOfRange(0, 50_000)
    val queries = all.copyOfRange(50_000, 50_200).toList()
    val ids = IntArray(data.size) { it }
    val (heapMs, heapRes) = msPerQuery(queries) { q -> topK(data, q, 10, ids) }
    val (sortMs, sortRes) = msPerQuery(queries) { q ->
        val scores = FloatArray(data.size) { dot(data[it], q) }
        ids.sortedByDescending { scores[it] }.take(10).toIntArray()  // score everything, sort everything
    }
    val same = heapRes.indices.all { heapRes[it].contentEquals(sortRes[it]) }
    println(fmt("exact top-10 over 50000 x 128: heap %.2f ms/query, full sort %.2f ms/query, same answers: %b", heapMs, sortMs, same))
    println("query 0 -> " + heapRes[0].joinToString(" "))
}
