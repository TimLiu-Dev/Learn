import java.util.Random

// Quickselect: the k-th smallest (0-based) without sorting. Partition as in L18, then keep ONE side.
var compares = 0L

fun IntArray.swap(i: Int, j: Int) { val t = this[i]; this[i] = this[j]; this[j] = t }

fun partition(a: IntArray, lo: Int, hi: Int): Int {        // Lomuto, pivot at a[hi]
    val pivot = a[hi]
    var i = lo
    for (j in lo until hi) { compares++; if (a[j] < pivot) { a.swap(i, j); i++ } }
    a.swap(i, hi)
    return i
}

// pick(lo, hi) chooses the pivot's index; it's swapped to hi, then we partition.
fun select(a: IntArray, k: Int, pick: (Int, Int) -> Int): Int {
    var lo = 0; var hi = a.size - 1
    while (lo < hi) {
        a.swap(pick(lo, hi), hi)
        val j = partition(a, lo, hi)
        when {
            k == j -> return a[j]
            k < j -> hi = j - 1                              // the answer is left of the pivot
            else -> lo = j + 1                               // ...or right of it
        }
    }
    return a[lo]
}

fun main() {
    val rnd = Random(5)
    val strategies = linkedMapOf<String, (Int, Int) -> Int>(
        "last" to { _, hi -> hi },
        "random" to { lo, hi -> lo + rnd.nextInt(hi - lo + 1) },
    )
    println("compares / n to find the median")
    println("n        last+sorted  last+shuffled  random+sorted  random+shuffled")
    for (n in listOf(2_000, 4_000, 8_000, 16_000)) {
        val sorted = IntArray(n) { it }
        val shuffled = sorted.copyOf()
        for (i in n - 1 downTo 1) shuffled.swap(i, rnd.nextInt(i + 1))   // Fisher–Yates
        val cells = mutableListOf<String>()
        for ((_, pick) in strategies) for (input in listOf(sorted, shuffled)) {
            compares = 0
            val got = select(input.copyOf(), n / 2, pick)
            check(got == n / 2) { "wrong answer $got" }            // the median of 0..n-1 is n/2
            cells += "%.1f".format(compares.toDouble() / n)
        }
        println("%-8d %11s  %13s  %13s  %15s".format(n, cells[0], cells[1], cells[2], cells[3]))
    }
}
