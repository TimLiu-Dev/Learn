data class Slice(val name: String, val hours: Double, val needs: List<String> = emptyList())

fun plan(slices: List<Slice>, maxHours: Double = 8.0): List<String> =
    TODO("check sizes and needs, then repeatedly take the first slice whose needs are all done")
