import kotlin.math.sqrt

class V(val x: Double, val y: Double, val z: Double) {
    operator fun plus(o: V) = V(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V) = V(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Double) = V(x * k, y * k, z * k)
    infix fun dot(o: V) = x * o.x + y * o.y + z * o.z
    override fun toString() = "($x, $y, $z)"
}

const val T_MIN = 1e-4     // ignore hits closer than this: rounding puts new rays just under the surface

fun hit(o: V, d: V, centre: V, r: Double): Double? {
    val oc = o - centre
    val b = oc dot d
    val c = (oc dot oc) - r * r
    val disc = b * b - c
    if (disc < 0) return null                      // the line misses the sphere
    val sq = sqrt(disc)
    if (-b - sq > T_MIN) return -b - sq            // the near side, in front of us
    if (-b + sq > T_MIN) return -b + sq            // we're inside: the far side
    return null                                    // both behind us (or at t ≈ 0)
}

fun reflect(d: V, n: V) = d - n * (2 * (d dot n))
