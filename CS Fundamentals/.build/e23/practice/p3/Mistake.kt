data class Stats(val min: Long, val max: Long, val nulls: Long, val rows: Long)

// "<" checks that the WHOLE group is below the value, so it skips groups that are only partly below.
fun mayMatch(s: Stats, op: String, value: Long): Boolean {
    if (s.nulls == s.rows) return false
    return when (op) {
        "=" -> value in s.min..s.max
        "<" -> s.max < value
        "<=" -> s.max <= value
        ">" -> s.min > value
        ">=" -> s.min >= value
        else -> throw IllegalArgumentException("unknown operator $op")
    }
}

fun groupsToRead(all: List<Stats>, op: String, value: Long): List<Int> = all.indices.filter { mayMatch(all[it], op, value) }
