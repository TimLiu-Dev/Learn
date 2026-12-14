fun zigzag(n: Int): Int = (n shl 1) xor (n shr 31)

fun unzigzag(z: Int): Int = (z ushr 1) xor -(z and 1)      // ushr: the sign lives in the low bit now

fun varint(v: Long): ByteArray {
    val out = mutableListOf<Byte>()
    var x = v
    while (x and 0x7FL.inv() != 0L) {
        out += ((x and 0x7F) or 0x80).toByte()
        x = x ushr 7
    }
    out += x.toByte()
    return out.toByteArray()
}

fun records(b: ByteArray): List<String> {
    var pos = 0
    fun readVarint(): Long {
        var result = 0L
        var shift = 0
        while (true) {
            val x = b[pos++].toInt() and 0xFF
            result = result or ((x and 0x7F).toLong() shl shift)
            if (x and 0x80 == 0) return result
            shift += 7
        }
    }
    val out = mutableListOf<String>()
    while (pos < b.size) {
        val tag = readVarint()
        val field = tag ushr 3
        val name = when ((tag and 7).toInt()) {
            0 -> { readVarint(); "VARINT" }
            1 -> { pos += 8; "I64" }
            2 -> { val n = readVarint().toInt(); pos += n; "LEN" }
            5 -> { pos += 4; "I32" }
            else -> error("unsupported wire type ${tag and 7}")
        }
        out += "$field:$name"
    }
    return out
}
