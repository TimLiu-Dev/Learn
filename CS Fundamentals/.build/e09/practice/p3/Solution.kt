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

// Scale both arrays with statistics learned from train alone.
fun scaleSplit(train: DoubleArray, test: DoubleArray): Pair<DoubleArray, DoubleArray> {
    val scaler = Scaler.fit(train)          // fit on train only, then apply everywhere
    return Pair(train.map { scaler.transform(it) }.toDoubleArray(), test.map { scaler.transform(it) }.toDoubleArray())
}
