fun main() {
    // 1. Overflow: every array access is checked
    val a = IntArray(4)
    try {
        for (i in 0..4) a[i] = i                    // the same <= bug as bugs.c
    } catch (e: ArrayIndexOutOfBoundsException) {
        println("overflow: ${e.message}")
    }

    // 2. Use after free: there's no free. While you can reach an object, it stays alive.
    var name: String? = "Ada"
    val kept = name
    name = null                                     // the nearest thing to free(): drop one reference
    println("still alive: $kept")

    // 3. Double free: nothing to call twice. 4. Leaks: only of objects you still reach (L24).
    val cache = ArrayList<ByteArray>()
    repeat(3) { cache.add(ByteArray(100)) }
    println("reachable, so never collected: ${cache.size} buffers")

    // 5. Signed overflow is defined: it wraps
    val x = Int.MAX_VALUE
    println("x + 1 > x is ${x + 1 > x}; x + 1 = ${x + 1}")
    println(runCatching { Math.addExact(x, 1) }.exceptionOrNull())
}
