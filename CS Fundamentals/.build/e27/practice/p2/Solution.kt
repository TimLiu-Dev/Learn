fun candidates(xs: List<Int>): List<List<Int>> {
    val removals = xs.indices.map { i -> xs.filterIndexed { j, _ -> j != i } }
    val smaller = xs.indices.flatMap { i ->
        listOf(0, xs[i] / 2, xs[i] - 1).filter { it in 0 until xs[i] }.distinct()
            .map { v -> xs.toMutableList().also { it[i] = v } }
    }
    return removals + smaller
}

fun shrink(input: List<Int>, fails: (List<Int>) -> Boolean): List<Int> {
    var current = input
    while (true) {
        current = candidates(current).firstOrNull(fails) ?: return current   // no smaller failure: done
    }
}
