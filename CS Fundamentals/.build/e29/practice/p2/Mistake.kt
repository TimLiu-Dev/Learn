// An r x c matrix is a DoubleArray of size r * c; entry (i, j) is at i * c + j.

// (n x m) times (m x p) gives (n x p). Use the i-k-j loop order.
fun matmul(a: DoubleArray, n: Int, m: Int, b: DoubleArray, p: Int): DoubleArray {
    require(a.size == n * m) { "a has ${a.size} entries, not $n x $m" }
    require(b.size == m * p) { "b has ${b.size} entries, not $m x $p" }
    val c = DoubleArray(n * p)
    for (i in 0 until n) for (k in 0 until m) {
        val aik = a[i * m + k]
        for (j in 0 until p) c[i * p + j] += aik * b[k * m + j]  // BUG: a's row width used for b
    }
    return c
}

// (r x c) becomes (c x r).
fun transpose(a: DoubleArray, r: Int, c: Int): DoubleArray {
    val t = DoubleArray(r * c)
    for (i in 0 until r) for (j in 0 until c) t[j * r + i] = a[i * c + j]
    return t
}
