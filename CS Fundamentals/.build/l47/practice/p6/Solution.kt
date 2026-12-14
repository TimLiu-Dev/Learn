data class Slice(val name: String, val hours: Double, val needs: List<String> = emptyList())

fun plan(slices: List<Slice>, maxHours: Double = 8.0): List<String> {
    val names = slices.map { it.name }.toSet()
    for (s in slices) {
        require(s.hours <= maxHours) { "split: ${s.name}" }
        s.needs.firstOrNull { it !in names }?.let { throw IllegalArgumentException("unknown: $it") }
    }
    val done = linkedSetOf<String>()
    while (done.size < slices.size) {
        // Kahn's algorithm, in input order: the first slice not done whose needs are all done.
        val next = slices.firstOrNull { it.name !in done && done.containsAll(it.needs) }
            ?: throw IllegalArgumentException("cycle")
        done += next.name
    }
    return done.toList()
}
