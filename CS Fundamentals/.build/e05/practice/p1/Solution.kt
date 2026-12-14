import java.util.Random

fun IntArray.swap(i: Int, j: Int) { val t = this[i]; this[i] = this[j]; this[j] = t }

// Lomuto partition around a[hi]; returns the pivot's final index.
fun partition(a: IntArray, lo: Int, hi: Int): Int {
    val pivot = a[hi]
    var i = lo
    for (j in lo until hi) if (a[j] < pivot) { a.swap(i, j); i++ }
    a.swap(i, hi)
    return i
}

// The k-th smallest value of a (0-based). May reorder a.
fun select(a: IntArray, k: Int, rnd: Random): Int {
    require(k in a.indices) { "k = $k is outside 0 until ${a.size}" }
    var lo = 0
    var hi = a.size - 1
    while (lo < hi) {
        a.swap(lo + rnd.nextInt(hi - lo + 1), hi)    // a random pivot: no input is bad every time
        val p = partition(a, lo, hi)
        when {
            k == p -> return a[p]
            k < p -> hi = p - 1
            else -> lo = p + 1
        }
    }
    return a[lo]
}
