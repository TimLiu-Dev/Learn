import jdk.incubator.vector.FloatVector
import jdk.incubator.vector.IntVector
import jdk.incubator.vector.VectorOperators.ADD
import kotlin.random.Random

val F = FloatVector.SPECIES_PREFERRED
val I = IntVector.SPECIES_PREFERRED

fun dotScalar(a: FloatArray, b: FloatArray): Float {
    var sum = 0f
    for (i in a.indices) sum += a[i] * b[i]
    return sum
}

fun dotVector(a: FloatArray, b: FloatArray): Float {
    var acc = FloatVector.zero(F)
    var i = 0
    val bound = F.loopBound(a.size)
    while (i < bound) {
        acc = FloatVector.fromArray(F, a, i).fma(FloatVector.fromArray(F, b, i), acc)
        i += F.length()
    }
    var sum = acc.reduceLanes(ADD)
    while (i < a.size) { sum += a[i] * b[i]; i++ }       // the tail
    return sum
}

fun sumScalar(a: IntArray): Int {
    var sum = 0
    for (x in a) sum += x
    return sum
}

fun sumVector(a: IntArray): Int {
    var acc = IntVector.zero(I)
    var i = 0
    val bound = I.loopBound(a.size)
    while (i < bound) { acc = acc.add(IntVector.fromArray(I, a, i)); i += I.length() }
    var sum = acc.reduceLanes(ADD)
    while (i < a.size) { sum += a[i]; i++ }
    return sum
}

// median of 15 timed rounds after 15 warm-up rounds; each round = 200 calls
fun microsPerCall(work: () -> Double): Double {
    var sink = 0.0
    val t = DoubleArray(15)
    for (round in 0 until 30) {
        val start = System.nanoTime()
        repeat(200) { sink += work() }
        if (round >= 15) t[round - 15] = (System.nanoTime() - start) / 200 / 1000.0
    }
    if (sink == 42.0) println()                          // keep the results alive
    t.sort()
    return t[7]
}

fun main() {
    println("float lanes: ${F.length()} (${F.vectorBitSize()}-bit), int lanes: ${I.length()}")
    val n = 1_000_003                                    // not a multiple of the lane count
    val rnd = Random(42)
    val a = FloatArray(n) { rnd.nextFloat() }
    val b = FloatArray(n) { rnd.nextFloat() }
    val xs = IntArray(n) { rnd.nextInt(100) }
    val exact = a.indices.sumOf { a[it].toDouble() * b[it] }

    println("dot  scalar = ${dotScalar(a, b)}, vector = ${dotVector(a, b)}, double = $exact")
    println("sum  scalar = ${sumScalar(xs)}, vector = ${sumVector(xs)}")
    println("dot  scalar %6.1f µs   vector %6.1f µs".format(
        microsPerCall { dotScalar(a, b).toDouble() }, microsPerCall { dotVector(a, b).toDouble() }))
    println("sum  scalar %6.1f µs   vector %6.1f µs".format(
        microsPerCall { sumScalar(xs).toDouble() }, microsPerCall { sumVector(xs).toDouble() }))
}
