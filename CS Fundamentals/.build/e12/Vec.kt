import java.util.Locale
import java.util.PriorityQueue
import java.util.Random
import kotlin.math.sqrt

// Shared helpers for E12: unit vectors, a seeded dataset, exact top-k with a heap, recall, timing.
fun dot(a: FloatArray, b: FloatArray): Float {
    var s = 0f
    for (i in a.indices) s += a[i] * b[i]
    return s
}

fun normalize(v: FloatArray): FloatArray {
    val n = sqrt(dot(v, v))
    return FloatArray(v.size) { v[it] / n }
}

// n unit vectors around `clusters` random centres: seeded, so every run (and both languages) see the same data.
fun dataset(n: Int, dims: Int, clusters: Int, seed: Long): Array<FloatArray> {
    val rnd = Random(seed)
    val centres = Array(clusters) { FloatArray(dims) { rnd.nextGaussian().toFloat() } }
    return Array(n) {
        val c = centres[rnd.nextInt(clusters)]
        normalize(FloatArray(dims) { c[it] + 0.6f * rnd.nextGaussian().toFloat() })
    }
}

class Hit(val id: Int, val score: Float)

// The k candidates with the highest dot product with q, best first. Cost: O(m·d + m log k) for m candidates.
fun topK(data: Array<FloatArray>, q: FloatArray, k: Int, candidates: IntArray): IntArray {
    val worstFirst = compareBy<Hit> { it.score }.thenByDescending { it.id }   // ties: the lower id wins
    val heap = PriorityQueue(k + 1, worstFirst)                     // min-heap: the worst of the best k on top
    for (id in candidates) {
        val hit = Hit(id, dot(data[id], q))
        if (heap.size < k) heap.add(hit)
        else if (worstFirst.compare(hit, heap.peek()) > 0) { heap.poll(); heap.add(hit) }
    }
    return heap.sortedWith(worstFirst.reversed()).map { it.id }.toIntArray()
}

fun recall(found: IntArray, truth: IntArray): Double = found.count { it in truth }.toDouble() / truth.size

fun fmt(pattern: String, vararg args: Any): String = String.format(Locale.ROOT, pattern, *args)

// Average milliseconds per query, after one untimed warm-up pass so the JIT has compiled the hot loop (L16, L24).
fun msPerQuery(queries: List<FloatArray>, search: (FloatArray) -> IntArray): Pair<Double, List<IntArray>> {
    queries.forEach { search(it) }
    val start = System.nanoTime()
    val results = queries.map(search)
    return (System.nanoTime() - start) / 1e6 / queries.size to results
}
