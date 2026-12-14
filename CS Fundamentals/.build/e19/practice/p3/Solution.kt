/** Unsigned LEB128 bytes for n >= 0, each in 0..255. */
fun encode(n: Long): List<Int> {
    require(n >= 0) { "unsigned only: $n" }
    val out = mutableListOf<Int>()
    var rest = n
    do {
        val low7 = (rest and 0x7f).toInt()
        rest = rest ushr 7
        out += if (rest != 0L) low7 or 0x80 else low7     // more to come? set the top bit
    } while (rest != 0L)
    return out
}

/** Reads one number at start. Returns (value, index just after its last byte). */
fun decode(bytes: List<Int>, start: Int): Pair<Long, Int> {
    var result = 0L
    var shift = 0
    var i = start
    while (true) {
        val b = bytes[i++]
        result = result or ((b and 0x7f).toLong() shl shift)
        if (b and 0x80 == 0) return result to i
        shift += 7
    }
}
