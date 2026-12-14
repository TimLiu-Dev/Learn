// First index of pat in text, or -1. Boyer–Moore–Horspool with a bad-character table.
fun horspool(text: String, pat: String): Int {
    val m = pat.length
    if (m == 0) return 0
    val shift = HashMap<Char, Int>()                     // missing key = char not in pattern: shift m
    TODO("fill shift, then slide a window over text, comparing right to left")
}
