import java.io.File

val NAMES = listOf("custom", "type", "import", "function", "table", "memory", "global",
                   "export", "start", "element", "code", "data", "data count", "tag")

class Reader(private val bytes: ByteArray) {
    var pos = 0
    fun byte(): Int = bytes[pos++].toInt() and 0xff          // Kotlin bytes are signed too

    /** Unsigned LEB128: 7 bits per byte, low bits first; a set top bit means "more follows". */
    fun leb(): Long {
        var result = 0L
        var shift = 0
        while (true) {
            val b = byte()
            result = result or ((b and 0x7f).toLong() shl shift)
            if (b and 0x80 == 0) return result
            shift += 7
        }
    }
    val atEnd get() = pos >= bytes.size
}

fun main(args: Array<String>) {
    val r = Reader(File(args[0]).readBytes())
    val magic = List(4) { r.byte() }
    check(magic == listOf(0x00, 0x61, 0x73, 0x6d)) { "not a wasm module" }
    println("${args[0].substringAfterLast('/')}: version ${List(4) { r.byte() }.first()}")
    while (!r.atEnd) {
        val id = r.byte()
        val size = r.leb()
        val start = r.pos
        val count = if (id in 1..13 && id != 8 && id != 12) r.leb().toString() else "-"   // most sections start with an item count
        println("  %-10s %9d bytes  %6s items".format(NAMES[id], size, count))
        r.pos = start + size.toInt()
    }
}
