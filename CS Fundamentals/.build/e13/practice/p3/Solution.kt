data class Frame(val type: Int, val flags: Int, val stream: Int, val payload: String)

const val DATA = 0x0
const val HEADERS = 0x1
const val END_STREAM = 0x1

fun encodeHeader(length: Int, type: Int, flags: Int, stream: Int): ByteArray {
    val id = stream and 0x7fffffff                               // the reserved bit stays 0
    return byteArrayOf(
        (length shr 16).toByte(), (length shr 8).toByte(), length.toByte(),
        type.toByte(), flags.toByte(),
        (id shr 24).toByte(), (id shr 16).toByte(), (id shr 8).toByte(), id.toByte())
}

fun demux(frames: List<Frame>): Map<Int, String> {
    val open = mutableMapOf<Int, StringBuilder>()
    val done = linkedMapOf<Int, String>()                         // insertion order = completion order
    for (f in frames) {
        if (f.stream == 0 || (f.type != DATA && f.type != HEADERS)) continue
        val body = open.getOrPut(f.stream) { StringBuilder() }
        if (f.type == DATA) body.append(f.payload)
        if (f.flags and END_STREAM != 0) done[f.stream] = open.remove(f.stream).toString()
    }
    return done
}
