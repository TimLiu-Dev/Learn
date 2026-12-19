fun inverse(a: Long, m: Long): Long? {
    var (oldR, r) = a to m                      // remainders, as in Euclid
    var (oldX, x) = 1L to 0L                    // invariant: a * oldX ≡ oldR (mod m)
    while (r != 0L) {
        val q = oldR / r
        oldR = r.also { r = oldR - q * r }
        oldX = x.also { x = oldX - q * x }
    }
    return if (oldR == 1L) oldX % m else null                  // wrong: can be negative
}

fun powMod(b: Long, e: Long, m: Long): Long {
    var result = 1L; var base = Math.floorMod(b, m); var k = e
    while (k > 0) {
        if (k and 1L == 1L) result = result * base % m
        base = base * base % m
        k = k shr 1
    }
    return result
}
