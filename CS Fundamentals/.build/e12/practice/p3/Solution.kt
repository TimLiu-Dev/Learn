import kotlin.math.sqrt

fun dist(a: DoubleArray, b: DoubleArray): Double = sqrt(a.indices.sumOf { (a[it] - b[it]) * (a[it] - b[it]) })

fun greedy(graph: Map<Int, List<Int>>, points: List<DoubleArray>, start: Int, q: DoubleArray): Int {
    var current = start
    while (true) {
        val best = graph[current].orEmpty().minByOrNull { dist(points[it], q) }   // first one wins ties
        if (best == null || dist(points[best], q) >= dist(points[current], q)) return current   // a local minimum
        current = best
    }
}

fun recallAtK(found: List<Int>, truth: List<Int>): Double = truth.count { it in found }.toDouble() / truth.size
