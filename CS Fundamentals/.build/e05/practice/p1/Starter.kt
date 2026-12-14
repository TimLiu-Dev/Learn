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
    TODO("check k; loop: random pivot in lo..hi, swap to hi, partition, keep the side with k")
}
