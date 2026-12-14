fun main() {
    val ttl = 3000L
    val lastBeat = 1000L
    val states = listOf(3999L, 4000L, 4001L).map { now ->
        if (now - lastBeat > ttl) "gone" else "alive"
    }
    println(states)
}
