import java.lang.invoke.MethodHandles
import java.lang.invoke.VarHandle
import java.util.concurrent.CyclicBarrier
import kotlin.concurrent.thread

class Cell { @JvmField var x = 0; @JvmField var y = 0 }   // @JvmField: real public fields a VarHandle can find

val X: VarHandle = MethodHandles.lookup().findVarHandle(Cell::class.java, "x", Int::class.javaPrimitiveType)
val Y: VarHandle = MethodHandles.lookup().findVarHandle(Cell::class.java, "y", Int::class.javaPrimitiveType)

// The writer sets x, then y. The reader reads y, then x. Seeing y == 1 but x == 0 means the order broke.
fun broken(mode: String, cells: Array<Cell>): Long {
    val go = CyclicBarrier(2)
    var count = 0L
    val writer = thread {
        go.await()
        for (c in cells) when (mode) {
            "plain" -> { c.x = 1; c.y = 1 }
            "opaque" -> { X.setOpaque(c, 1); Y.setOpaque(c, 1) }
            else -> { c.x = 1; Y.setRelease(c, 1) }               // release: earlier writes stay before it
        }
    }
    val reader = thread {
        go.await()
        var n = 0L
        for (c in cells) {
            val y: Int; val x: Int
            when (mode) {
                "plain" -> { y = c.y; x = c.x }
                "opaque" -> { y = Y.getOpaque(c) as Int; x = X.getOpaque(c) as Int }
                else -> { y = Y.getAcquire(c) as Int; x = c.x }   // acquire: later reads stay after it
            }
            if (y == 1 && x == 0) n++
        }
        count = n
    }
    writer.join(); reader.join()
    return count
}

fun main() {
    for (mode in listOf("plain", "opaque", "release/acquire")) {
        var total = 0L
        repeat(40) { total += broken(mode, Array(1_000_000) { Cell() }) }
        println("%-16s y=1 but x=0 seen %d times in 40,000,000 tries".format("$mode:", total))
    }
}
