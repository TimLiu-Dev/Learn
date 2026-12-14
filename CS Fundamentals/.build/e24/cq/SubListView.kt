fun main() {
    val log = mutableListOf("x=1", "x=2")
    val entries = log.subList(1, log.size)    // the AppendEntries payload, not copied
    log += "x=3"                              // a client command arrives before the message is sent
    try {
        println(entries)
    } catch (e: ConcurrentModificationException) {
        println("ConcurrentModificationException")
    }
}
