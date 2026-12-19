// An r x c matrix is a DoubleArray of size r * c; entry (i, j) is at i * c + j.

// (n x m) times (m x p) gives (n x p). Use the i-k-j loop order.
fun matmul(a: DoubleArray, n: Int, m: Int, b: DoubleArray, p: Int): DoubleArray {
    TODO("check the sizes, then c[i * p + j] += a[i * m + k] * b[k * p + j]")
}

// (r x c) becomes (c x r).
fun transpose(a: DoubleArray, r: Int, c: Int): DoubleArray {
    TODO("entry (i, j) moves to (j, i)")
}
