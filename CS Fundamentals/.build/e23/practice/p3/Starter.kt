data class Stats(val min: Long, val max: Long, val nulls: Long, val rows: Long)

fun mayMatch(s: Stats, op: String, value: Long): Boolean = TODO("can any row in [min, max] satisfy column op value?")

fun groupsToRead(all: List<Stats>, op: String, value: Long): List<Int> = TODO("indexes of the groups that may match")
