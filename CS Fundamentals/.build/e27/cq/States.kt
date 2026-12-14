fun main() {
    val start = 0 to 0
    val seen = hashSetOf(start)
    val queue = ArrayDeque(listOf(start))
    while (queue.isNotEmpty()) {
        val (a, b) = queue.removeFirst()
        for (n in listOf((a + 1) % 3 to b, a to (a + b) % 3)) if (seen.add(n)) queue.add(n)
    }
    println(seen.size)
}
