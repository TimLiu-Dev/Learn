import java.util.Random

fun mulVec(m: Array<LongArray>, v: LongArray): LongArray =
    LongArray(m.size) { i -> m[i].indices.sumOf { j -> m[i][j] * v[j] } }

// The mistake: r = all ones, every time. It's fast and deterministic, and it only compares row sums.
fun freivaldsOnce(a: Array<LongArray>, b: Array<LongArray>, c: Array<LongArray>, rnd: Random): Boolean {
    val r = LongArray(a.size) { 1L }
    return mulVec(a, mulVec(b, r)).contentEquals(mulVec(c, r))
}

fun probablyEqual(a: Array<LongArray>, b: Array<LongArray>, c: Array<LongArray>, trials: Int, rnd: Random): Boolean =
    (1..trials).all { freivaldsOnce(a, b, c, rnd) }
