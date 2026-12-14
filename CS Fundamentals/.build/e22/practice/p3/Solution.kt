import kotlin.math.abs

// term -> (doc -> sorted positions of the term in that doc)
typealias PositionalIndex = Map<String, Map<Int, List<Int>>>

fun phrase(index: PositionalIndex, query: List<Pair<String, Int>>): List<Int> {
    if (query.isEmpty()) return emptyList()
    val lists = query.map { (term, _) -> index[term] ?: return emptyList() }
    val docs = lists.map { it.keys }.reduce { a, b -> a intersect b }      // AND first
    val start = query[0].second
    return docs.filter { doc ->
        lists[0].getValue(doc).any { p ->
            query.indices.all { i -> (p + query[i].second - start) in lists[i].getValue(doc) }
        }
    }.sorted()
}

fun near(index: PositionalIndex, a: String, b: String, slop: Int): List<Int> {
    val pa = index[a] ?: return emptyList()
    val pb = index[b] ?: return emptyList()
    return (pa.keys intersect pb.keys).filter { doc ->
        pa.getValue(doc).any { x -> pb.getValue(doc).any { y -> abs(x - y) <= slop } }
    }.sorted()
}
