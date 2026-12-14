import kotlin.math.sqrt

fun dist(a: DoubleArray, b: DoubleArray): Double = sqrt(a.indices.sumOf { (a[it] - b[it]) * (a[it] - b[it]) })

fun greedy(graph: Map<Int, List<Int>>, points: List<DoubleArray>, start: Int, q: DoubleArray): Int {
    TODO("move to the closest neighbour while it improves; return where you stop")
}

fun recallAtK(found: List<Int>, truth: List<Int>): Double {
    TODO("fraction of truth that appears in found")
}
