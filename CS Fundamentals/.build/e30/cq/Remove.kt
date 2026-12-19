fun main() {
    val xs = mutableListOf(1, 2, 3)
    try {
        for (x in xs) {
            if (x == 2) xs.remove(x)    // removes the element 2, mid-loop
        }
        println(xs)
    } catch (e: ConcurrentModificationException) {
        println("CME")
    }
}
