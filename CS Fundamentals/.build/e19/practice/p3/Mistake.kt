fun encode(n: Long): List<Int> {
    val out = mutableListOf<Int>()
    var rest = n
    do {
        val low7 = (rest and 0x7f).toInt()
        rest = rest ushr 7
        out += if (rest != 0L) low7 or 0x80 else low7
    } while (rest != 0L)
    return out
}

// Mistake: the shift is an Int expression, so from the fifth byte on the bits are lost
fun decode(bytes: List<Int>, start: Int): Pair<Long, Int> {
    var result = 0L
    var shift = 0
    var i = start
    while (true) {
        val b = bytes[i++]
        result = result or ((b and 0x7f) shl shift).toLong()
        if (b and 0x80 == 0) return result to i
        shift += 7
    }
}
