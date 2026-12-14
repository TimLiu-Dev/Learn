data class Frame(val type: Int, val flags: Int, val stream: Int, val payload: String)

const val DATA = 0x0
const val HEADERS = 0x1
const val END_STREAM = 0x1

fun encodeHeader(length: Int, type: Int, flags: Int, stream: Int): ByteArray =
    TODO("3 bytes of length, 1 of type, 1 of flags, 4 of stream id (top bit cleared)")

fun demux(frames: List<Frame>): Map<Int, String> =
    TODO("collect DATA per stream; a stream is done at END_STREAM; completion order")
