fun main() {
    val tasks = listOf(4 to 6, 2 to 5, 3 to 3)   // estimate to actual, in whole hours
    val ratios = tasks.map { (estimate, actual) -> actual / estimate }
    println("$ratios ${ratios.average()}")
}
