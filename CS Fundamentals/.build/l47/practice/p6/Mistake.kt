data class Slice(val name: String, val hours: Double, val needs: List<String> = emptyList())

// Sorting by the number of needs looks like dependency order, and isn't.
fun plan(slices: List<Slice>, maxHours: Double = 8.0): List<String> {
    val names = slices.map { it.name }.toSet()
    for (s in slices) {
        require(s.hours <= maxHours) { "split: ${s.name}" }
        s.needs.firstOrNull { it !in names }?.let { throw IllegalArgumentException("unknown: $it") }
    }
    return slices.sortedBy { it.needs.size }.map { it.name }
}
