// Mistake: the FIRST occurrence wins in the shift table (putIfAbsent), so some shifts are too big.
fun horspool(text: String, pat: String): Int {
    val m = pat.length
    if (m == 0) return 0
    val shift = HashMap<Char, Int>()
    for (i in 0 until m - 1) shift.putIfAbsent(pat[i], m - 1 - i)
    var s = 0
    while (s <= text.length - m) {
        var j = m - 1
        while (j >= 0 && text[s + j] == pat[j]) j--
        if (j < 0) return s
        s += shift[text[s + m - 1]] ?: m
    }
    return -1
}
