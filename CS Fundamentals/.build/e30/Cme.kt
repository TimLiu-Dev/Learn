fun main() {
    val xs = mutableListOf(1, 2, 3)
    try {
        for (x in xs) {
            if (x == 2) xs.add(4)                       // Rust refuses to compile this (E0502)
        }
    } catch (e: ConcurrentModificationException) {
        println("caught $e")
    }
    println("after: $xs")                               // the add happened; the next step threw

    val ys = mutableListOf(1, 2, 3)
    val extra = ys.filter { it == 2 }.map { 4 }        // collect first...
    ys += extra                                         // ...then mutate, as in fixed.rs
    println("fixed: $ys")
}
