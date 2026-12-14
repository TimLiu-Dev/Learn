// grepf: a tiny `grep -F` (fixed-string search) with three interchangeable matchers.
// usage: grepf [-a kmp|bmh|jdk] [-n] [-c] PATTERN FILE...      or: grepf --selftest
import java.io.File
import kotlin.random.Random

interface Matcher { fun indexIn(text: String, from: Int = 0): Int }   // first match at or after from, or -1

class Kmp(private val pat: String) : Matcher {
    private val pi = IntArray(pat.length).also { pi ->               // built once per pattern, reused per line
        var k = 0
        for (i in 1 until pat.length) {
            while (k > 0 && pat[i] != pat[k]) k = pi[k - 1]
            if (pat[i] == pat[k]) k++
            pi[i] = k
        }
    }
    override fun indexIn(text: String, from: Int): Int {
        if (pat.isEmpty()) return minOf(maxOf(from, 0), text.length)
        var k = 0
        for (i in maxOf(from, 0) until text.length) {
            while (k > 0 && text[i] != pat[k]) k = pi[k - 1]
            if (text[i] == pat[k]) k++
            if (k == pat.length) return i - k + 1
        }
        return -1
    }
}

class Bmh(private val pat: String) : Matcher {
    private val shift = IntArray(Char.MAX_VALUE.code + 1) { pat.length }.also { t ->
        for (i in 0 until pat.length - 1) t[pat[i].code] = pat.length - 1 - i
    }
    override fun indexIn(text: String, from: Int): Int {
        val m = pat.length
        if (m == 0) return minOf(maxOf(from, 0), text.length)
        var s = maxOf(from, 0)
        while (s <= text.length - m) {
            var j = m - 1
            while (j >= 0 && text[s + j] == pat[j]) j--
            if (j < 0) return s
            s += shift[text[s + m - 1].code]
        }
        return -1
    }
}

class Jdk(private val pat: String) : Matcher {
    override fun indexIn(text: String, from: Int) = text.indexOf(pat, from)
}

fun matcher(alg: String, pat: String): Matcher = when (alg) {
    "kmp" -> Kmp(pat)
    "bmh" -> Bmh(pat)
    "jdk" -> Jdk(pat)
    else -> throw IllegalArgumentException("unknown algorithm: $alg")
}

fun countAll(m: Matcher, text: String): Int {                        // every occurrence, overlaps included
    var n = 0
    var i = m.indexIn(text, 0)
    while (i >= 0) { n++; i = m.indexIn(text, i + 1) }
    return n
}

fun selfTest() {
    val rnd = Random(2026)
    var cases = 0
    repeat(200_000) {
        val alphabet = if (it % 2 == 0) "ab" else "abc"
        val text = String(CharArray(rnd.nextInt(0, 40)) { alphabet[rnd.nextInt(alphabet.length)] })
        val pat = String(CharArray(rnd.nextInt(0, 6)) { alphabet[rnd.nextInt(alphabet.length)] })
        val from = rnd.nextInt(-2, 45)
        val expected = text.indexOf(pat, from)
        for (alg in listOf("kmp", "bmh")) {
            val got = matcher(alg, pat).indexIn(text, from)
            check(got == expected) { "$alg: text=\"$text\" pat=\"$pat\" from=$from: got $got, indexOf says $expected" }
        }
        cases++
    }
    println("differential test: $cases random cases, kmp and bmh agree with indexOf")

    val book = File("data/alice.txt").readText().repeat(10)                 // natural text, 1.7 M chars
    val aaa = "a".repeat(1_000_000)                                          // adversarial text
    val runs = listOf(
        Triple("book × 10", book, "Mock Turtle"),
        Triple("a × 1M", aaa, "a".repeat(99) + "b"),
        Triple("a × 1M", aaa, "b" + "a".repeat(99)))
    // Warm-up (L16): run every matcher 200,000 times on small inputs that take every branch (found, not
    // found, odd from values, Latin-1 and UTF-16 strings), so C2 compiles it, indexOf intrinsic included,
    // before anything is timed. The book's curly quotes make it a UTF-16 string (JEP 254, compact strings).
    val latin = "abcdefghijklmnopqrstuvwxyz".repeat(40)
    val wide = latin + "“”"
    for (alg in listOf("kmp", "bmh", "jdk")) {
        val found = matcher(alg, "klmnopqrstu"); val missing = matcher(alg, "xyzabcdefghijq")
        var sink = 0L
        repeat(200_000) {
            val small = if (it % 2 == 0) latin else wide
            sink += found.indexIn(small, it % 1100 - 5) + missing.indexIn(small, it % 9)
        }
        check(sink != 42L)
    }
    println("\ntext       pattern            count     kmp ms    bmh ms    jdk ms")
    for ((name, text, pat) in runs) {
        val times = listOf("kmp", "bmh", "jdk").map { alg ->
            val m = matcher(alg, pat)
            repeat(3) { countAll(m, text) }
            var best = Long.MAX_VALUE
            repeat(5) { val t0 = System.nanoTime(); countAll(m, text); best = minOf(best, System.nanoTime() - t0) }
            best / 1e6
        }
        val label = if (pat.length > 12) pat.take(3) + "…" + pat.takeLast(2) + " (m=${pat.length})" else pat
        println("%-10s %-18s %5d %10.2f %9.2f %9.2f".format(name, label, countAll(Jdk(pat), text), times[0], times[1], times[2]))
    }
}

fun main(args: Array<String>) {
    if (args.firstOrNull() == "--selftest") return selfTest()
    var alg = "bmh"; var numbers = false; var countOnly = false
    var i = 0
    while (i < args.size && args[i].startsWith("-")) {
        when (args[i]) {
            "-a" -> alg = args[++i]
            "-n" -> numbers = true
            "-c" -> countOnly = true
            else -> { System.err.println("unknown option ${args[i]}"); return }
        }
        i++
    }
    if (args.size - i < 2) { System.err.println("usage: grepf [-a kmp|bmh|jdk] [-n] [-c] PATTERN FILE..."); return }
    val m = matcher(alg, args[i])
    val files = args.drop(i + 1)
    for (f in files) {
        val prefix = if (files.size > 1) "$f:" else ""
        var count = 0
        File(f).useLines { lines ->
            lines.forEachIndexed { no, line ->
                if (m.indexIn(line) >= 0) {
                    count++
                    if (!countOnly) println(prefix + (if (numbers) "${no + 1}:" else "") + line)
                }
            }
        }
        if (countOnly) println("$prefix$count")
    }
}
