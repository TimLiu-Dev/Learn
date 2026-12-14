// Count adjacent symbol pairs, weighted by word frequency. Use a LinkedHashMap.
fun countPairs(vocab: Map<List<String>, Int>): LinkedHashMap<Pair<String, String>, Int> {
    TODO("for every word and every i, add the word's count to the pair (symbols[i], symbols[i + 1])")
}

// Replace each (a, b) in symbols with the single symbol a + b, left to right, without overlaps.
fun merge(symbols: List<String>, pair: Pair<String, String>): List<String> {
    TODO("walk with an index; on a match emit a + b and skip two, otherwise emit one and skip one")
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
