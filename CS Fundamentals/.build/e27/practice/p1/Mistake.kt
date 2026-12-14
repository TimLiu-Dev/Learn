fun edges(path: List<String>): Map<String, Int> =
    path.zipWithNext { a, b -> "$a>$b" }.groupingBy { it }.eachCount()

fun bucket(count: Int): Int = when {
    count <= 3 -> count
    count <= 7 -> 4
    count <= 15 -> 5
    count <= 31 -> 6
    count <= 127 -> 7
    else -> 8
}

// Uses the raw count instead of the bucket: a loop running 48 times instead of 47 looks "new".
class CoverageMap {
    private val seen = HashSet<String>()

    fun interesting(path: List<String>): Boolean {
        var found = false
        for ((edge, n) in edges(path)) if (seen.add("$edge#$n")) found = true
        return found
    }
}
