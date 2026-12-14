import java.util.Random

fun IntArray.swap(i: Int, j: Int) { val t = this[i]; this[i] = this[j]; this[j] = t }

fun partition(a: IntArray, lo: Int, hi: Int): Int {
    val pivot = a[hi]
    var i = lo
    for (j in lo until hi) if (a[j] < pivot) { a.swap(i, j); i++ }
    a.swap(i, hi)
    return i
}

// Always the last element as pivot: correct, but quadratic on sorted input.
fun select(a: IntArray, k: Int, rnd: Random): Int {
    require(k in a.indices)
    var lo = 0
    var hi = a.size - 1
    while (lo < hi) {
        val p = partition(a, lo, hi)
        when {
            k == p -> return a[p]
            k < p -> hi = p - 1
            else -> lo = p + 1
        }
    }
    return a[lo]
}
