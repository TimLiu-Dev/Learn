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
    TODO("solve t² + 2bt + c = 0 with b = (o - centre)·d and c = |o - centre|² - r²")
}

fun reflect(d: V, n: V): V {
    TODO("d minus twice its part along n")
}
