const val P = 97L; const val A = 3L; const val B = 2L

data class Pt(val x: Long, val y: Long)

fun inv(a: Long): Long {                               // a^(P-2) mod P is a^-1 (Fermat)
    var r = 1L; var b = Math.floorMod(a, P); var e = P - 2
    while (e > 0) { if (e and 1L == 1L) r = r * b % P; b = b * b % P; e = e shr 1 }
    return r
}

fun add(p: Pt?, q: Pt?): Pt? {
    if (p == null) return q
    if (q == null) return p
    if (p.x == q.x && Math.floorMod(p.y + q.y, P) == 0L) return null        // P + (-P) = O
    val s = if (p == q) Math.floorMod(3 * p.x * p.x + A, P) * inv(2 * p.y) % P   // tangent
            else Math.floorMod(q.y - p.y, P) * inv(q.x - p.x) % P                // chord
    val x3 = Math.floorMod(s * s - p.x - q.x, P)
    return Pt(x3, Math.floorMod(s * (p.x - x3) - p.y, P))
}

fun times(k: Long, p: Pt?): Pt? {
    var result: Pt? = null; var x = p; var n = k
    while (n > 0) {
        if (n and 1L == 1L) result = add(result, x)
        x = add(x, x)
        n = n shr 1
    }
    return result
}
