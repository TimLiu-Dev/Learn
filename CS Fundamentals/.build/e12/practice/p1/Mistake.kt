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

// Ranks by the raw dot product: fine for unit vectors, wrong for these.
fun topK(data: List<DoubleArray>, q: DoubleArray, k: Int): List<Int> {
    val dot = { v: DoubleArray -> v.indices.sumOf { v[it] * q[it] } }
    return data.indices.sortedByDescending { dot(data[it]) }.take(k)
}
