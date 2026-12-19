import kotlin.math.acos
import kotlin.math.sqrt

fun main() {
    val v = doubleArrayOf(1.0, 1.0, 1.0)
    val dot = v.sumOf { it * it }                   // v·v = 3.0
    val cos = dot / (sqrt(dot) * sqrt(dot))         // cosine of v with itself
    println(acos(cos))                              // the angle, in radians
}
