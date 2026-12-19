import java.util.Locale
import java.util.Random
import kotlin.math.sqrt
import kotlin.math.tanh

const val WIDTH = 256
const val BATCH = 100

fun std(a: DoubleArray): Double {
    val mean = a.average()
    return sqrt(a.sumOf { (it - mean) * (it - mean) } / a.size)
}

// normalise each example's WIDTH values to mean 0 and standard deviation 1 (Layer Normalization, no gain or bias)
fun layerNorm(a: DoubleArray) {
    for (r in 0 until BATCH) {
        val row = a.copyOfRange(r * WIDTH, (r + 1) * WIDTH)
        val mean = row.average(); val s = std(row)
        for (c in 0 until WIDTH) a[r * WIDTH + c] = (a[r * WIDTH + c] - mean) / (s + 1e-5)
    }
}

// push a batch through 10 layers a = act(W a) and print the spread of the activations at some depths
fun run(name: String, weightStd: Double, relu: Boolean, norm: Boolean) {
    val rnd = Random(3)
    var a = DoubleArray(BATCH * WIDTH) { rnd.nextGaussian() }
    val line = StringBuilder(String.format(Locale.ROOT, "%-26s", name))
    for (layer in 1..10) {
        val w = DoubleArray(WIDTH * WIDTH) { weightStd * rnd.nextGaussian() }
        val z = DoubleArray(BATCH * WIDTH)
        for (r in 0 until BATCH) for (i in 0 until WIDTH) {
            val ai = a[r * WIDTH + i]
            for (o in 0 until WIDTH) z[r * WIDTH + o] += ai * w[i * WIDTH + o]
        }
        if (norm) layerNorm(z)
        a = DoubleArray(z.size) { if (relu) maxOf(0.0, z[it]) else tanh(z[it]) }
        if (layer in setOf(1, 2, 5, 10)) line.append(String.format(Locale.ROOT, "%10.4f", std(a)))
    }
    val saturated = a.count { kotlin.math.abs(it) > 0.99 } * 100.0 / a.size
    println(line.toString() + (if (relu) "" else String.format(Locale.ROOT, "   %3.0f%% saturated", saturated)))
}

fun main() {
    val xavier = 1 / sqrt(WIDTH.toDouble()); val he = sqrt(2.0 / WIDTH)
    println("weights, activation          std of activations after layer 1, 2, 5, 10")
    run("N(0, 1), tanh", 1.0, relu = false, norm = false)
    run("N(0, 0.01²), tanh", 0.01, relu = false, norm = false)
    run("Xavier 1/sqrt(n), tanh", xavier, relu = false, norm = false)
    run("Xavier 1/sqrt(n), ReLU", xavier, relu = true, norm = false)
    run("He sqrt(2/n), ReLU", he, relu = true, norm = false)
    run("N(0, 0.01²), LN, ReLU", 0.01, relu = true, norm = true)
}
