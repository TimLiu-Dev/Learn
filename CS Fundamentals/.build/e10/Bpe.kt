// Byte-pair encoding (Sennrich et al. 2016): start from characters plus an end-of-word
// marker, then repeatedly merge the most frequent adjacent pair into one new symbol.
const val END = "</w>"

fun split(word: String): List<String> = word.map { it.toString() } + END

// Count adjacent pairs, weighted by word frequency. LinkedHashMap keeps first-seen order,
// so ties go to the pair seen first.
fun countPairs(vocab: Map<List<String>, Int>): Map<Pair<String, String>, Int> {
    val counts = LinkedHashMap<Pair<String, String>, Int>()
    for ((symbols, freq) in vocab) {
        for (i in 0 until symbols.size - 1) {
            val pair = symbols[i] to symbols[i + 1]
            counts[pair] = (counts[pair] ?: 0) + freq
        }
    }
    return counts
}

// Replace every occurrence of the pair (a, b) in one word with the single symbol ab.
fun merge(symbols: List<String>, pair: Pair<String, String>): List<String> {
    val out = mutableListOf<String>()
    var i = 0
    while (i < symbols.size) {
        if (i < symbols.size - 1 && symbols[i] == pair.first && symbols[i + 1] == pair.second) {
            out += pair.first + pair.second
            i += 2
        } else {
            out += symbols[i]
            i += 1
        }
    }
    return out
}

fun learn(words: Map<String, Int>, merges: Int): List<Pair<String, String>> {
    var vocab: Map<List<String>, Int> = words.entries.associate { split(it.key) to it.value }
    val learned = mutableListOf<Pair<String, String>>()
    repeat(merges) {
        val counts = countPairs(vocab)
        val best = counts.maxByOrNull { it.value } ?: return learned
        println("merge ${learned.size + 1}: ${best.key.first} + ${best.key.second} (seen ${best.value} times)")
        learned += best.key
        vocab = vocab.entries.associate { merge(it.key, best.key) to it.value }
    }
    return learned
}

// Tokenise a new word by replaying the merges in the order they were learned.
fun encode(word: String, merges: List<Pair<String, String>>): List<String> =
    merges.fold(split(word)) { symbols, pair -> merge(symbols, pair) }

fun main() {
    // The word counts from the paper's example: low x5, lower x2, newest x6, widest x3.
    val merges = learn(linkedMapOf("low" to 5, "lower" to 2, "newest" to 6, "widest" to 3), 10)
    for (word in listOf("lowest", "newer", "wider", "slow")) {
        println("$word -> ${encode(word, merges).joinToString(" ")}")
    }
}
