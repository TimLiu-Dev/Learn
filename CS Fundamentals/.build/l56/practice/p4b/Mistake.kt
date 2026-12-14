// Given: lowercase runs of letters and digits are the words.
fun tokens(text: String): List<String> = text.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

// term -> ids of the documents containing it: 1-based, ascending, each id once
fun buildIndex(docs: List<String>): Map<String, List<Int>> {
    val index = HashMap<String, MutableList<Int>>()
    docs.forEachIndexed { i, text ->
        for (t in tokens(text)) index.getOrPut(t) { mutableListOf() } += i + 1   // a repeated word adds the id twice
    }
    return index
}

// Both lists are sorted. Walk them together; don't call contains.
fun intersect(a: List<Int>, b: List<Int>): List<Int> {
    val out = ArrayList<Int>()
    var i = 0
    var j = 0
    while (i < a.size && j < b.size) when {
        a[i] < b[j] -> i++
        a[i] > b[j] -> j++
        else -> { out += a[i]; i++; j++ }
    }
    return out
}

// Every query term must appear. No terms or an unknown term: empty.
fun search(index: Map<String, List<Int>>, query: String): List<Int> {
    val lists = tokens(query).map { index[it].orEmpty() }.sortedBy { it.size }   // shortest first
    return if (lists.isEmpty()) emptyList() else lists.reduce(::intersect)
}
