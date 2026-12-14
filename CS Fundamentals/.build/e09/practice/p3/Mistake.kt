import kotlin.math.sqrt

class Scaler(val mean: Double, val sd: Double) {
    fun transform(x: Double): Double = if (sd == 0.0) 0.0 else (x - mean) / sd

    companion object {
        fun fit(train: DoubleArray): Scaler {
            val mean = train.average()
            val variance = train.sumOf { (it - mean) * (it - mean) } / train.size
            return Scaler(mean, sqrt(variance))
        }
    }
}

// Leaky: fits the scaler on train + test together.
fun scaleSplit(train: DoubleArray, test: DoubleArray): Pair<DoubleArray, DoubleArray> {
    val scaler = Scaler.fit(train + test)
    return Pair(train.map { scaler.transform(it) }.toDoubleArray(), test.map { scaler.transform(it) }.toDoubleArray())
}
