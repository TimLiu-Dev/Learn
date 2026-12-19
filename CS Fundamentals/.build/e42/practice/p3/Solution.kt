fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

// Smallest r > 0 with a^r mod n == 1 (assumes gcd(a, n) == 1).
fun period(a: Int, n: Int): Int {
    var r = 1
    var p = a % n
    while (p != 1) { p = p * a % n; r++ }
    return r
}

// The two factors (smaller first), or null when this a doesn't help.
fun factorFromPeriod(a: Int, r: Int, n: Int): Pair<Int, Int>? {
    if (r % 2 != 0) return null                        // no square root to use
    var x = 1
    repeat(r / 2) { x = x * a % n }                    // x = a^(r/2) mod n, and x² = 1 mod n
    if (x == n - 1) return null                        // x = -1: (x - 1)(x + 1) = 0 tells us nothing
    val p = gcd(x - 1, n); val q = gcd(x + 1, n)
    return Pair(minOf(p, q), maxOf(p, q))
}
