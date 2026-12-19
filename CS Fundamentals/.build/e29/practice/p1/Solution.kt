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
    if (na == 0.0 || nb == 0.0) return 0.0                      // no direction, so no angle
    return dot(a, b) / (na * nb)
}

// Index of the document pointing in the direction closest to the query's.
fun mostSimilar(query: DoubleArray, docs: List<DoubleArray>): Int =
    docs.indices.maxByOrNull { cosine(query, docs[it]) }!!
