import java.io.File
import java.util.Locale
import java.util.Random
import kotlin.math.ln
import kotlin.math.pow

// ---------- the text: Alice's Adventures in Wonderland, Project Gutenberg #11 ----------
fun loadText(path: String): String {
    val raw = File(path).readText()
    val start = raw.indexOf('\n', raw.indexOf("*** START OF")) + 1
    val end = raw.indexOf("*** END OF")
    return raw.substring(start, end).trim().replace(Regex("\\s+"), " ")
}

// ---------- a character n-gram model: P(next char | previous n-1 chars) from counts ----------
class CharModel(val order: Int, text: String) {
    val counts = HashMap<String, HashMap<Char, Int>>()
    val alphabet = text.toSortedSet().toList()
    init {
        for (i in order - 1 until text.length) {
            val context = text.substring(i - order + 1, i)
            counts.getOrPut(context) { HashMap() }.merge(text[i], 1, Int::plus)
        }
    }

    // Add-one smoothing, so a character never seen in this context still gets a little probability.
    fun prob(context: String, c: Char): Double {
        val next = counts[context]
        val total = next?.values?.sum() ?: 0
        return ((next?.get(c) ?: 0) + 1.0) / (total + alphabet.size)
    }

    // Average bits per character on unseen text: E09's log loss, in base 2.
    fun bitsPerChar(test: String): Double {
        var sum = 0.0
        for (i in order - 1 until test.length) sum -= ln(prob(test.substring(i - order + 1, i), test[i])) / ln(2.0)
        return sum / (test.length - order + 1)
    }

    // Temperature on counts: weight = count^(1/T), the same as softmax(ln(count) / T).
    fun generate(start: String, length: Int, temperature: Double, rnd: Random): String {
        val sb = StringBuilder(start)
        repeat(length) {
            val next = counts[sb.substring(sb.length - order + 1)] ?: return sb.toString()
            val chars = next.keys.sorted()
            val weights = chars.map { next.getValue(it).toDouble().pow(1 / temperature) }
            var u = rnd.nextDouble() * weights.sum()
            var pick = chars.last()
            for (k in chars.indices) { u -= weights[k]; if (u < 0) { pick = chars[k]; break } }
            sb.append(pick)
        }
        return sb.toString()
    }
}

// ---------- a BPE tokenizer trained on the same text (as in Part 2) ----------
const val END = "</w>"
fun words(text: String) = Regex("[a-z]+").findAll(text.lowercase()).map { it.value }.toList()
fun split(word: String): List<String> = word.map { it.toString() } + END

fun merge(symbols: List<String>, a: String, b: String): List<String> {
    val out = ArrayList<String>(symbols.size)
    var i = 0
    while (i < symbols.size) {
        if (i < symbols.size - 1 && symbols[i] == a && symbols[i + 1] == b) { out += a + b; i += 2 } else { out += symbols[i]; i++ }
    }
    return out
}

fun learnBpe(trainWords: List<String>, merges: Int): List<Pair<String, String>> {
    val freq = LinkedHashMap<String, Int>()
    for (w in trainWords) freq.merge(w, 1, Int::plus)
    var vocab = freq.entries.map { split(it.key) to it.value }
    val learned = mutableListOf<Pair<String, String>>()
    repeat(merges) {
        val pairs = LinkedHashMap<Pair<String, String>, Int>()
        for ((s, f) in vocab) for (i in 0 until s.size - 1) pairs.merge(s[i] to s[i + 1], f, Int::plus)
        val best = pairs.maxByOrNull { it.value }?.key ?: return learned
        learned += best
        vocab = vocab.map { (s, f) -> merge(s, best.first, best.second) to f }
    }
    return learned
}

fun encode(word: String, merges: List<Pair<String, String>>) =
    merges.fold(split(word)) { s, (a, b) -> merge(s, a, b) }

fun main() {
    val text = loadText("data/alice.txt")
    val cut = text.length * 9 / 10                       // train on 90%, measure on the last 10%
    val train = text.substring(0, cut)
    val test = text.substring(cut)
    println("characters: ${text.length} (train $cut, test ${text.length - cut}), distinct: ${text.toSet().size}")

    val alphabetSize = train.toSet().size
    println(String.format(Locale.ROOT, "uniform guess: %.2f bits per character", ln(alphabetSize.toDouble()) / ln(2.0)))
    for (order in 1..3) {
        val m = CharModel(order, train)
        println(String.format(Locale.ROOT, "%d-gram, context of %d: %.2f bits per character on test", order, order - 1, m.bitsPerChar(test)))
    }

    val trigram = CharModel(3, train)
    val rnd = Random(11)
    for (t in listOf(0.5, 1.0, 1.5)) println("T=$t: " + trigram.generate("Alice ", 120, t, rnd))

    val merges = learnBpe(words(train), 500)
    println("first BPE merges: " + merges.take(8).joinToString(", ") { "${it.first}+${it.second}" })
    val testWords = words(test)
    val tokens = testWords.sumOf { encode(it, merges).size }
    println("test text: ${testWords.size} words -> $tokens tokens (${testWords.sumOf { it.length + 1 }} characters with word ends)")
    for (w in listOf("alice", "rabbit", "wonderland", "hatter", "unbelievable", "tokenizer")) {
        println("$w -> ${encode(w, merges).joinToString(" ")}")
    }
}
