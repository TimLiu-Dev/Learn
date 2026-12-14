fun main() {
    val parent = 0 to 100                                  // a span from 0 ms to 100 ms
    val children = listOf(10 to 60, 30 to 90)              // two calls that overlap in time
    val bySum = (parent.second - parent.first) - children.sumOf { it.second - it.first }
    val covered = children.minOf { it.first }..children.maxOf { it.second }   // they overlap, so one interval
    val byUnion = (parent.second - parent.first) - (covered.last - covered.first)
    println("$bySum $byUnion")
}
