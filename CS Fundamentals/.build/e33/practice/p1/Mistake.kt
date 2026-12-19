// T(n) = a·T(n/b) + n^d, with T(1) = 1, for n a power of b.

fun pow(x: Long, e: Int): Long { var r = 1L; repeat(e) { r *= x }; return r }

fun direct(a: Int, b: Int, d: Int, n: Long): Long =
    if (n == 1L) 1 else a * direct(a, b, d, n / b) + pow(n, d)

fun levelSum(a: Int, b: Int, d: Int, n: Long): Long {
    var total = 0L
    var nodes = 1L
    var size = n
    while (true) {
        total += nodes * pow(size, d)
        if (size == 1L) return total
        nodes *= a
        size /= b
    }
}

// The mistake: comparing log_b(a) with d in floating point.
fun masterCase(a: Int, b: Int, d: Int): String {
    val e = Math.log(a.toDouble()) / Math.log(b.toDouble())
    return when {
        e < d -> "root"
        e == d.toDouble() -> "equal"
        else -> "leaves"
    }
}
