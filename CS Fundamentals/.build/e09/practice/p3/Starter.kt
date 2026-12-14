import kotlin.math.sqrt

class Scaler(val mean: Double, val sd: Double) {
    fun transform(x: Double): Double = TODO("(x - mean) / sd, or 0.0 when sd is 0")

    companion object {
        fun fit(train: DoubleArray): Scaler = TODO("mean and population standard deviation of train")
    }
}

// Scale both arrays with statistics learned from train alone.
fun scaleSplit(train: DoubleArray, test: DoubleArray): Pair<DoubleArray, DoubleArray> {
    val scaler = Scaler.fit(train + test)   // BUG: the test data leaks into the statistics
    return Pair(train.map { scaler.transform(it) }.toDoubleArray(), test.map { scaler.transform(it) }.toDoubleArray())
}
