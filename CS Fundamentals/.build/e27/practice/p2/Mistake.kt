// Only removes elements: the list gets shorter, but the numbers in it never get simpler.
fun candidates(xs: List<Int>): List<List<Int>> = xs.indices.map { i -> xs.filterIndexed { j, _ -> j != i } }

fun shrink(input: List<Int>, fails: (List<Int>) -> Boolean): List<Int> {
    var current = input
    while (true) {
        current = candidates(current).firstOrNull(fails) ?: return current
    }
}
