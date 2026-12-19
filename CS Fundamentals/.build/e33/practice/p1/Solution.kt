// T(n) = a·T(n/b) + n^d, with T(1) = 1, for n a power of b.

fun pow(x: Long, e: Int): Long { var r = 1L; repeat(e) { r *= x }; return r }

fun direct(a: Int, b: Int, d: Int, n: Long): Long =
    if (n == 1L) 1 else a * direct(a, b, d, n / b) + pow(n, d)

fun levelSum(a: Int, b: Int, d: Int, n: Long): Long {
    var total = 0L
    var nodes = 1L          // a^j
    var size = n            // n / b^j
    while (true) {
        total += nodes * pow(size, d)
        if (size == 1L) return total   // the leaves: (n/b^L)^d = 1 each
        nodes *= a
        size /= b
    }
}

// The level ratio is r = a / b^d. Compare whole numbers, never logarithms in floating point.
fun masterCase(a: Int, b: Int, d: Int): String {
    val bd = pow(b.toLong(), d)
    return when {
        a < bd -> "root"
        a.toLong() == bd -> "equal"
        else -> "leaves"
    }
}
