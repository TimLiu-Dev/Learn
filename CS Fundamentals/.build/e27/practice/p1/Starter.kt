fun edges(path: List<String>): Map<String, Int> =
    TODO("count each consecutive pair as \"from>to\"")

fun bucket(count: Int): Int =
    TODO("1, 2, 3, 4-7, 8-15, 16-31, 32-127, 128+ -> 1..8")

class CoverageMap {
    private val seen = HashSet<String>()      // "edge#bucket" pairs seen so far

    fun interesting(path: List<String>): Boolean =
        TODO("true if any edge has a bucket not seen before for it")
}
