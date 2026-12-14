// Forgets the shift in step 2: the first code of each length no longer leaves room for the shorter ones.
fun canonicalCodes(lengths: IntArray): List<String> {
    val maxLen = lengths.maxOrNull() ?: 0
    val blCount = IntArray(maxLen + 1)
    for (len in lengths) if (len > 0) blCount[len]++
    val nextCode = IntArray(maxLen + 1)
    var code = 0
    for (bits in 1..maxLen) {
        code = code + blCount[bits - 1]
        nextCode[bits] = code
    }
    return lengths.map { len ->
        if (len == 0) "" else Integer.toBinaryString(nextCode[len]++).padStart(len, '0')
    }
}
