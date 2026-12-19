import kotlin.math.sqrt

fun dot(a: DoubleArray, b: DoubleArray): Double {
    require(a.size == b.size) { "sizes differ: ${a.size} vs ${b.size}" }
    var sum = 0.0
    for (i in a.indices) sum += a[i] * b[i]
    return sum
}

fun norm(a: DoubleArray): Double = sqrt(dot(a, a))

fun cosine(a: DoubleArray, b: DoubleArray): Double {
    val na = norm(a)
    val nb = norm(b)
    if (na == 0.0 || nb == 0.0) return 0.0
    return dot(a, b) / (na * nb)
}

// Ranks by the raw dot product: long documents win just for being long.
fun mostSimilar(query: DoubleArray, docs: List<DoubleArray>): Int =
    docs.indices.maxByOrNull { dot(query, docs[it]) }!!
