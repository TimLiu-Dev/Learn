data class Row(val key: Int?, val tag: String)

val buildSizes = mutableListOf<Int>()          // given: records what you build on, for the checks

fun build(rows: List<Row>): Map<Int, List<Row>> {
    buildSizes += rows.size                    // keep this line
    TODO("key -> every row with that key; rows with a null key can never match")
}

fun hashJoin(left: List<Row>, right: List<Row>): List<Pair<String, String>> =
    TODO("build on the smaller side, probe with the other, emit (left.tag, right.tag)")
