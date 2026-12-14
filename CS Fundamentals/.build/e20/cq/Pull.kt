fun main() {
    val plan = listOf(3, 8, 5, 12).asSequence()        // a Sequence pulls, like next()
        .onEach { print("s$it ") }                      // the scan
        .filter { it > 4 }
        .onEach { print("p$it ") }                      // rows that passed the filter
        .take(1)                                        // LIMIT 1
    println(plan.toList())
}
