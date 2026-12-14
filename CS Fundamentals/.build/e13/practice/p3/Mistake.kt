data class Frame(val type: Int, val flags: Int, val stream: Int, val payload: String)

const val DATA = 0x0
const val HEADERS = 0x1
const val END_STREAM = 0x1

fun encodeHeader(length: Int, type: Int, flags: Int, stream: Int): ByteArray {
    val id = stream and 0x7fffffff
    return byteArrayOf(
        (length shr 16).toByte(), (length shr 8).toByte(), length.toByte(),
        type.toByte(), flags.toByte(),
        (id shr 24).toByte(), (id shr 16).toByte(), (id shr 8).toByte(), id.toByte())
}

// Treats the connection as one byte stream, like HTTP/1.1: every DATA payload goes into one body.
fun demux(frames: List<Frame>): Map<Int, String> {
    val all = StringBuilder()
    val done = linkedMapOf<Int, String>()
    for (f in frames) {
        if (f.stream == 0) continue
        if (f.type == DATA) all.append(f.payload)
        if (f.flags and END_STREAM != 0) { done[f.stream] = all.toString(); all.clear() }
    }
    return done
}
