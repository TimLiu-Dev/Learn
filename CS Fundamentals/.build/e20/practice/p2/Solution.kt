data class Row(val key: Int?, val tag: String)

val buildSizes = mutableListOf<Int>()          // given: records what you build on, for the checks

fun build(rows: List<Row>): Map<Int, List<Row>> {
    buildSizes += rows.size                    // keep this line
    val table = HashMap<Int, MutableList<Row>>()
    for (r in rows) {
        val k = r.key ?: continue              // NULL never equals anything, so don't even store it
        table.getOrPut(k) { mutableListOf() } += r
    }
    return table
}

fun hashJoin(left: List<Row>, right: List<Row>): List<Pair<String, String>> {
    val out = mutableListOf<Pair<String, String>>()
    if (left.size <= right.size) {
        val table = build(left)
        for (r in right) table[r.key ?: continue]?.forEach { l -> out += l.tag to r.tag }
    } else {
        val table = build(right)
        for (l in left) table[l.key ?: continue]?.forEach { r -> out += l.tag to r.tag }
    }
    return out
}
