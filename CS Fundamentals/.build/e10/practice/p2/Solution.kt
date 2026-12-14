// Count adjacent symbol pairs, weighted by word frequency. Use a LinkedHashMap.
fun countPairs(vocab: Map<List<String>, Int>): LinkedHashMap<Pair<String, String>, Int> {
    val counts = LinkedHashMap<Pair<String, String>, Int>()
    for ((symbols, freq) in vocab) {
        for (i in 0 until symbols.size - 1) {
            val pair = symbols[i] to symbols[i + 1]
            counts[pair] = (counts[pair] ?: 0) + freq
        }
    }
    return counts
}

// Replace each (a, b) in symbols with the single symbol a + b, left to right, without overlaps.
fun merge(symbols: List<String>, pair: Pair<String, String>): List<String> {
    val out = mutableListOf<String>()
    var i = 0
    while (i < symbols.size) {
        if (i + 1 < symbols.size && symbols[i] == pair.first && symbols[i + 1] == pair.second) {
            out += pair.first + pair.second
            i += 2
        } else {
            out += symbols[i]
            i += 1
        }
    }
    return out
}

// Given: learn n merges. Ties go to the pair counted first (LinkedHashMap keeps that order).
fun learn(words: Map<String, Int>, n: Int): List<Pair<String, String>> {
    var vocab: Map<List<String>, Int> = words.entries.associate { (w, f) -> (w.map { it.toString() } + "</w>") to f }
    val merges = mutableListOf<Pair<String, String>>()
    repeat(n) {
        val best = countPairs(vocab).maxByOrNull { it.value }?.key ?: return merges
        merges += best
        vocab = vocab.entries.associate { (s, f) -> merge(s, best) to f }
    }
    return merges
}
