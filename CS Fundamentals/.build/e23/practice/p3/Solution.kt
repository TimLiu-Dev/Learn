data class Stats(val min: Long, val max: Long, val nulls: Long, val rows: Long)

fun mayMatch(s: Stats, op: String, value: Long): Boolean {
    if (s.nulls == s.rows) return false                       // only nulls: no comparison is ever true
    return when (op) {
        "=" -> value in s.min..s.max
        "<" -> s.min < value                                  // the smallest value is the best candidate
        "<=" -> s.min <= value
        ">" -> s.max > value                                  // the largest value is the best candidate
        ">=" -> s.max >= value
        else -> throw IllegalArgumentException("unknown operator $op")
    }
}

fun groupsToRead(all: List<Stats>, op: String, value: Long): List<Int> = all.indices.filter { mayMatch(all[it], op, value) }
