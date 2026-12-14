import jdk.incubator.vector.IntVector
import jdk.incubator.vector.VectorOperators.GT

val INTS = IntVector.SPECIES_PREFERRED

fun countScalar(a: IntArray, threshold: Int) = a.count { it > threshold }

fun countVector(a: IntArray, threshold: Int): Int {
    var n = 0
    var i = 0
    val bound = INTS.loopBound(a.size)
    while (i < bound) {
        n += IntVector.fromArray(INTS, a, i).compare(GT, threshold).trueCount()   // lanes that said yes
        i += INTS.length()
    }
    while (i < a.size) { if (a[i] > threshold) n++; i++ }
    return n
}

fun main() {
    val rnd = java.util.Random(7)
    val a = IntArray(1_000_003) { rnd.nextInt(1000) }
    println("${countScalar(a, 900)} ${countVector(a, 900)}")
}
