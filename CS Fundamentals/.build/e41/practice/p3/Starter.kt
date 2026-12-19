const val P = 97L; const val A = 3L; const val B = 2L

data class Pt(val x: Long, val y: Long)

fun inv(a: Long): Long {                               // a^(P-2) mod P is a^-1 (Fermat)
    var r = 1L; var b = Math.floorMod(a, P); var e = P - 2
    while (e > 0) { if (e and 1L == 1L) r = r * b % P; b = b * b % P; e = e shr 1 }
    return r
}

fun add(p: Pt?, q: Pt?): Pt? = TODO("O cases, P + (-P), tangent if p == q, else chord")

fun times(k: Long, p: Pt?): Pt? = TODO("double-and-add over the bits of k")
