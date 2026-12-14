// First index of pat in text, or -1. Boyer–Moore–Horspool with a bad-character table.
fun horspool(text: String, pat: String): Int {
    val m = pat.length
    if (m == 0) return 0
    val shift = HashMap<Char, Int>()                     // missing key = char not in pattern: shift m
    for (i in 0 until m - 1) shift[pat[i]] = m - 1 - i   // later i overwrites: the last occurrence wins
    var s = 0
    while (s <= text.length - m) {
        var j = m - 1
        while (j >= 0 && text[s + j] == pat[j]) j--      // right to left
        if (j < 0) return s
        s += shift[text[s + m - 1]] ?: m                 // the char under the pattern's last position
    }
    return -1
}
