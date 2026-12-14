import java.lang.foreign.Arena
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout.JAVA_INT

fun main() {
    val leaked: MemorySegment
    Arena.ofConfined().use { arena ->
        // 1,000 ints = 4,000 bytes outside the Java heap
        val ints = arena.allocate(JAVA_INT, 1_000)
        for (i in 0 until 1_000) ints.setAtIndex(JAVA_INT, i.toLong(), i * i)
        println("bytes: ${ints.byteSize()}")
        println("ints[999]: ${ints.getAtIndex(JAVA_INT, 999)}")
        try {
            ints.getAtIndex(JAVA_INT, 1_000)                   // one past the end
        } catch (e: IndexOutOfBoundsException) {
            println("out of bounds: ${e.javaClass.simpleName}")
        }
        leaked = ints
    }   // use { } calls close(): the 4,000 bytes are freed here
    println("alive after close? ${leaked.scope().isAlive}")
    try {
        leaked.getAtIndex(JAVA_INT, 0)
    } catch (e: IllegalStateException) {
        println("use after free: ${e.message}")
    }
}
