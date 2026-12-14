// Given: lowercase runs of letters and digits are the words.
fun tokens(text: String): List<String> = text.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

// term -> ids of the documents containing it: 1-based, ascending, each id once
fun buildIndex(docs: List<String>): Map<String, List<Int>> =
    TODO("loop over docs with their index, add each distinct token's id")

// Both lists are sorted. Walk them together; don't call contains.
fun intersect(a: List<Int>, b: List<Int>): List<Int> =
    TODO("two pointers")

// Every query term must appear. No terms or an unknown term: empty.
fun search(index: Map<String, List<Int>>, query: String): List<Int> =
    TODO("intersect the postings of all the query's tokens")
