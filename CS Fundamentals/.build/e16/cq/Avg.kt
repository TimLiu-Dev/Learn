fun main() {
    val lengths = listOf(4, 1, 2)        // all arrive at t = 0, run FIFO in this order
    var t = 0
    val turnaround = lengths.map { t += it; t }
    println(turnaround.sum() / lengths.size)
}
