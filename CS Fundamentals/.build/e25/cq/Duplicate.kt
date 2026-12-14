fun sumMerge(x: Map<String, Long>, y: Map<String, Long>) =
    (x.keys + y.keys).associateWith { (x[it] ?: 0L) + (y[it] ?: 0L) }

fun maxMerge(x: Map<String, Long>, y: Map<String, Long>) =
    (x.keys + y.keys).associateWith { maxOf(x[it] ?: 0L, y[it] ?: 0L) }

fun main() {
    val a = mapOf("A" to 2L)
    val b = mapOf("B" to 1L)
    val s = sumMerge(sumMerge(a, b), b)      // B's state arrives twice
    val m = maxMerge(maxMerge(a, b), b)
    println("${s.values.sum()} ${m.values.sum()}")
}
