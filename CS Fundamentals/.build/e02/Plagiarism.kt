// Multi-pattern Rabin–Karp: which 30-char stretches of an essay appear anywhere in a book?
// Hash every window of the book once into a map, then roll one window over the essay.
import java.io.File
import kotlin.random.Random

const val P = 1_000_000_007L                             // a prime modulus; products of two values < P fit in a Long
const val L = 30                                         // window length, in characters

// Lowercase, and turn every run of non-letters into one space, so "can’t" and "can't" agree.
fun normalise(s: String) = s.lowercase().replace(Regex("[^a-z]+"), " ").trim()

class Roller(private val base: Long) {
    private var high = 1L                                // base^(L-1) mod P: the weight of the leaving char
    init { repeat(L - 1) { high = high * base % P } }
    fun first(s: String, from: Int): Long {
        var h = 0L
        for (i in from until from + L) h = (h * base + s[i].code) % P
        return h
    }
    fun roll(h: Long, out: Char, `in`: Char): Long {
        val x = (h - out.code * high % P + P) % P        // + P keeps it non-negative (L48: floorMod)
        return (x * base + `in`.code) % P
    }
}

fun main() {
    val raw = File("data/alice.txt").readText()
    val book = normalise(raw.substringAfter("*** START OF").substringBefore("*** END OF"))
    val essay = normalise("""
        My essay on Wonderland. The heroine is bored at the start: Alice was beginning to get very
        tired of sitting by her sister on the bank, and nothing happens. Later the cat explains the
        rules of the place. "Oh you can't help that," said the Cat, "we're all mad here". I think the
        book is really about growing up, and about how rules stop making sense.""")

    val r = Roller(Random(2026).nextLong(256, P))        // a random base: attackers can't plan collisions
    val index = HashMap<Long, MutableList<Int>>()        // window hash -> where it starts in the book
    var h = r.first(book, 0)
    for (i in 0..book.length - L) {
        if (i > 0) h = r.roll(h, book[i - 1], book[i + L - 1])
        index.getOrPut(h) { mutableListOf() } += i
    }
    val texts = (0..book.length - L).mapTo(HashSet()) { book.substring(it, it + L) }.size
    println("book: ${book.length} chars, ${book.length - L + 1} windows, $texts distinct texts, ${index.size} distinct hashes")

    val copied = BooleanArray(essay.length)
    var windows = 0; var hits = 0; var falseHits = 0
    h = r.first(essay, 0)
    for (i in 0..essay.length - L) {
        if (i > 0) h = r.roll(h, essay[i - 1], essay[i + L - 1])
        windows++
        val starts = index[h] ?: continue
        if (starts.any { book.regionMatches(it, essay, i, L) }) { hits++; for (j in i until i + L) copied[j] = true }
        else falseHits++                                 // same hash, different text: verification saved us
    }
    println("essay: ${essay.length} chars, $windows windows, $hits copied, $falseHits false hash hits")
    println("copied: %.0f%% of the essay's characters".format(100.0 * copied.count { it } / essay.length))
    var i = 0
    while (i < essay.length) {                           // print each copied stretch
        if (!copied[i]) { i++; continue }
        val j = (i until essay.length).firstOrNull { !copied[it] } ?: essay.length
        println("  [$i, $j) \"${essay.substring(i, j)}\"")
        i = j
    }
}
