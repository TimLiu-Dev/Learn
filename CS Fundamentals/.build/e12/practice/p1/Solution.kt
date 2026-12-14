import java.util.PriorityQueue
import kotlin.math.sqrt

fun cosine(a: DoubleArray, b: DoubleArray): Double {
    var dot = 0.0
    var na = 0.0
    var nb = 0.0
    for (i in a.indices) { dot += a[i] * b[i]; na += a[i] * a[i]; nb += b[i] * b[i] }
    require(na > 0 && nb > 0) { "cosine of a zero vector is undefined" }
    return dot / (sqrt(na) * sqrt(nb))
}

fun topK(data: List<DoubleArray>, q: DoubleArray, k: Int): List<Int> {
    val worstFirst = compareBy<Pair<Int, Double>> { it.second }.thenByDescending { it.first }
    val heap = PriorityQueue(worstFirst)                    // never more than k entries
    for ((i, v) in data.withIndex()) {
        val hit = i to cosine(v, q)
        if (heap.size < k) heap += hit
        else if (worstFirst.compare(hit, heap.peek()) > 0) { heap.poll(); heap += hit }
    }
    return heap.sortedWith(worstFirst.reversed()).map { it.first }
}
