// term -> (doc -> sorted positions of the term in that doc)
typealias PositionalIndex = Map<String, Map<Int, List<Int>>>

fun phrase(index: PositionalIndex, query: List<Pair<String, Int>>): List<Int> =
    TODO("docs with every term at p + (its position - the first term's position)")

fun near(index: PositionalIndex, a: String, b: String, slop: Int): List<Int> =
    TODO("docs where a and b are at most slop positions apart, either order")
