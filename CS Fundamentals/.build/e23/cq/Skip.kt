// Zone maps of four blocks: (min, max) of the ts column in each.
val zones = listOf(10L to 19L, 20L to 29L, 25L to 40L, 41L to 50L)

fun main() {
    val (lo, hi) = 27L to 41L                     // WHERE ts BETWEEN 27 AND 41
    val read = zones.indices.filter { zones[it].second >= lo && zones[it].first <= hi }
    println(read)
}
