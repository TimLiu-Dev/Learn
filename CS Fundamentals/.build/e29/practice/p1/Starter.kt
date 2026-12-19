import kotlin.math.sqrt

fun dot(a: DoubleArray, b: DoubleArray): Double {
    TODO("sum of a[i] * b[i]; throw IllegalArgumentException if the sizes differ")
}

fun norm(a: DoubleArray): Double = sqrt(dot(a, a))

fun cosine(a: DoubleArray, b: DoubleArray): Double {
    TODO("dot / (|a| * |b|), or 0.0 if either vector is all zeros")
}

// Index of the document pointing in the direction closest to the query's.
fun mostSimilar(query: DoubleArray, docs: List<DoubleArray>): Int {
    TODO("highest cosine wins")
}
