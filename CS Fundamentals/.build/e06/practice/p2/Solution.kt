// RFC 1951 §3.2.2: count codes per length, find the first code of each length, then hand out codes in symbol order.
fun canonicalCodes(lengths: IntArray): List<String> {
    val maxLen = lengths.maxOrNull() ?: 0
    val blCount = IntArray(maxLen + 1)
    for (len in lengths) if (len > 0) blCount[len]++          // step 1 (length 0 is not counted)
    val nextCode = IntArray(maxLen + 1)
    var code = 0
    for (bits in 1..maxLen) {                                   // step 2
        code = (code + blCount[bits - 1]) shl 1
        nextCode[bits] = code
    }
    return lengths.map { len ->                                 // step 3, in symbol order
        if (len == 0) "" else Integer.toBinaryString(nextCode[len]++).padStart(len, '0')
    }
}
