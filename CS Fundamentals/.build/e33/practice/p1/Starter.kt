// T(n) = a·T(n/b) + n^d, with T(1) = 1, for n a power of b.

fun pow(x: Long, e: Int): Long { var r = 1L; repeat(e) { r *= x }; return r }

fun direct(a: Int, b: Int, d: Int, n: Long): Long {
    TODO("T(1) = 1; otherwise a · T(n / b) + n^d")
}

fun levelSum(a: Int, b: Int, d: Int, n: Long): Long {
    TODO("add a^j · (n / b^j)^d for every level j, down to the leaves where n / b^j = 1")
}

// "root" when the level costs shrink, "equal" when they're all the same, "leaves" when they grow.
fun masterCase(a: Int, b: Int, d: Int): String {
    TODO("compare a with b^d")
}
