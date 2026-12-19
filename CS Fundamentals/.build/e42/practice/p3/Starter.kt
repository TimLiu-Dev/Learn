fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

// Smallest r > 0 with a^r mod n == 1 (assumes gcd(a, n) == 1).
fun period(a: Int, n: Int): Int {
    TODO("multiply by a mod n until you get back to 1")
}

// The two factors (smaller first), or null when this a doesn't help.
fun factorFromPeriod(a: Int, r: Int, n: Int): Pair<Int, Int>? {
    TODO("x = a^(r/2) mod n, then gcd(x - 1, n) and gcd(x + 1, n)")
}
