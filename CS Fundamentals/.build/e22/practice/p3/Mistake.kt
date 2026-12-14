import kotlin.math.abs

typealias PositionalIndex = Map<String, Map<Int, List<Int>>>

// Checks that each term follows the previous one somewhere later, ignoring the exact offsets.
fun phrase(index: PositionalIndex, query: List<Pair<String, Int>>): List<Int> {
    if (query.isEmpty()) return emptyList()
    val lists = query.map { (term, _) -> index[term] ?: return emptyList() }
    val docs = lists.map { it.keys }.reduce { a, b -> a intersect b }
    return docs.filter { doc ->
        (1 until query.size).all { i -> lists[i].getValue(doc).max() > lists[i - 1].getValue(doc).min() }
    }.sorted()
}

fun near(index: PositionalIndex, a: String, b: String, slop: Int): List<Int> {
    val pa = index[a] ?: return emptyList()
    val pb = index[b] ?: return emptyList()
    return (pa.keys intersect pb.keys).filter { doc ->
        pa.getValue(doc).any { x -> pb.getValue(doc).any { y -> abs(x - y) <= slop } }
    }.sorted()
}
