import java.util.TreeMap

// The same eight blurbs as fts.sql. Document ids start at 1, like SQLite rowids.
val blurbs = listOf(
    "A secret society summons a dragon to take over the city of Ankh-Morpork.",
    "A hobbit joins thirteen dwarves to win back their mountain home from a dragon.",
    "A writer in 1976 California is pulled back in time to a Maryland plantation.",
    "A woman crosses a broken continent to find her daughter as the world ends.",
    "A novice learns that his god is now a small tortoise with very few believers.",
    "A young wizard sets loose a shadow and hunts it across the islands, meeting a dragon.",
    "A physicist leaves his anarchist moon to visit the rich planet his people fled.",
    "How to grow foxgloves, snapdragons and hollyhocks in a small city garden.",
)

// Tokenising decides what a "word" is: here, lowercase runs of letters and digits.
fun tokens(text: String): List<String> = text.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

class InvertedIndex(docs: List<String>) {
    private val postings = TreeMap<String, MutableList<Int>>()        // term -> doc ids, ascending
    init {
        docs.forEachIndexed { i, text ->
            for (t in tokens(text).toSet()) postings.getOrPut(t) { mutableListOf() } += i + 1   // ids arrive in order
        }
    }
    val terms get() = postings.size
    fun postings(term: String): List<Int> = postings[term].orEmpty()

    // AND query: intersect the postings lists, shortest first, so the work shrinks at every step.
    fun search(query: String): List<Int> =
        tokens(query).map { postings(it) }.sortedBy { it.size }.reduceOrNull(::intersect).orEmpty()
}

// Two sorted lists, two pointers (L50): O(a + b), never O(a × b).
fun intersect(a: List<Int>, b: List<Int>): List<Int> {
    val out = ArrayList<Int>()
    var i = 0; var j = 0
    while (i < a.size && j < b.size) when {
        a[i] < b[j] -> i++
        a[i] > b[j] -> j++
        else -> { out += a[i]; i++; j++ }
    }
    return out
}

fun main() {
    val index = InvertedIndex(blurbs)
    println("${blurbs.size} documents, ${index.terms} distinct terms")
    for (t in listOf("dragon", "city", "a", "snap")) println("postings %-7s %s".format(t, index.postings(t)))
    for (q in listOf("dragon", "Dragon CITY", "small city", "wizard tortoise")) println("search %-17s -> %s".format("\"$q\"", index.search(q)))
    val scan = blurbs.withIndex().filter { "dragon" in it.value.lowercase() }.map { it.index + 1 }
    println("substring scan for dragon -> $scan   (reads every character of every document)")
}
