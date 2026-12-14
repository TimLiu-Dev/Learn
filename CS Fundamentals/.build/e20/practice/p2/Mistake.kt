data class Row(val key: Int?, val tag: String)

val buildSizes = mutableListOf<Int>()          // given: records what you build on, for the checks

fun build(rows: List<Row>): Map<Int, List<Row>> {
    buildSizes += rows.size                    // keep this line
    @Suppress("UNCHECKED_CAST")                // HashMap happily stores a null key...
    return rows.groupBy { it.key } as Map<Int, List<Row>>
}

fun hashJoin(left: List<Row>, right: List<Row>): List<Pair<String, String>> {
    val out = mutableListOf<Pair<String, String>>()
    if (left.size <= right.size) {
        val table = build(left)
        for (r in right) table[r.key as Int?]?.forEach { l -> out += l.tag to r.tag }
    } else {
        val table = build(right)
        for (l in left) table[l.key as Int?]?.forEach { r -> out += l.tag to r.tag }
    }
    return out
}
