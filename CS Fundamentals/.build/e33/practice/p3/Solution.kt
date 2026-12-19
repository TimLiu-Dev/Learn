import java.util.Random

fun mulVec(m: Array<LongArray>, v: LongArray): LongArray =
    LongArray(m.size) { i -> m[i].indices.sumOf { j -> m[i][j] * v[j] } }

// One trial: O(n^2). If A·B = C it always says true; if not, it says true with probability at most 1/2.
fun freivaldsOnce(a: Array<LongArray>, b: Array<LongArray>, c: Array<LongArray>, rnd: Random): Boolean {
    val r = LongArray(a.size) { rnd.nextInt(2).toLong() }
    return mulVec(a, mulVec(b, r)).contentEquals(mulVec(c, r))
}

// Independent trials multiply the error: a wrong C survives all of them with probability at most 2^-trials.
fun probablyEqual(a: Array<LongArray>, b: Array<LongArray>, c: Array<LongArray>, trials: Int, rnd: Random): Boolean =
    (1..trials).all { freivaldsOnce(a, b, c, rnd) }
