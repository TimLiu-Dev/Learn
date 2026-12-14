import kotlin.math.sqrt

fun dist(a: DoubleArray, b: DoubleArray): Double = sqrt(a.indices.sumOf { (a[it] - b[it]) * (a[it] - b[it]) })

// Takes one step and stops: it never walks the rest of the way.
fun greedy(graph: Map<Int, List<Int>>, points: List<DoubleArray>, start: Int, q: DoubleArray): Int {
    val best = graph[start].orEmpty().minByOrNull { dist(points[it], q) } ?: return start
    return if (dist(points[best], q) < dist(points[start], q)) best else start
}

fun recallAtK(found: List<Int>, truth: List<Int>): Double = truth.count { it in found }.toDouble() / truth.size
