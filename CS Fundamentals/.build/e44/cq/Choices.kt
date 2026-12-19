fun main() {
    val load = intArrayOf(0, 0, 0)
    val choices = listOf(0 to 1, 0 to 2, 1 to 0, 2 to 1)   // each ball's two random bins
    for ((a, b) in choices) {
        val best = if (load[b] < load[a]) b else a        // a tie keeps the first choice
        load[best]++
    }
    println(load.joinToString(" "))
}
