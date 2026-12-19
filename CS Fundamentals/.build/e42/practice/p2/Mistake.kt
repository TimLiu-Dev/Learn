import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sqrt

fun groverStep(amp: DoubleArray, marked: Int) {
    amp[marked] = -amp[marked]                         // the oracle: one query
    val mean = amp.average()
    for (i in amp.indices) amp[i] = mean - amp[i]      // the mistake: reflects about mean/2, not the mean
}

fun iterations(n: Int) = floor(PI / 4 * sqrt((1 shl n).toDouble())).toInt()

fun successAfter(n: Int, marked: Int, k: Int): Double {
    val size = 1 shl n
    val amp = DoubleArray(size) { 1 / sqrt(size.toDouble()) }
    repeat(k) { groverStep(amp, marked) }
    return amp[marked] * amp[marked]                   // Born rule: probability = amplitude²
}
