// Exercise: an OR search, ranked by how many of the query's words each document contains.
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

fun tokens(text: String): List<String> = text.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

// term -> doc ids, the same index as Inverted.kt
val postings: Map<String, List<Int>> = buildMap<String, MutableList<Int>> {
    blurbs.forEachIndexed { i, text -> for (t in tokens(text).toSet()) getOrPut(t) { mutableListOf() } += i + 1 }
}

fun ranked(query: String): List<Pair<Int, Int>> {
    val hits = HashMap<Int, Int>()                                     // doc id -> query words it contains
    for (term in tokens(query).toSet()) for (doc in postings[term].orEmpty()) hits.merge(doc, 1, Int::plus)
    return hits.toList().sortedWith(compareByDescending<Pair<Int, Int>> { it.second }.thenBy { it.first })
}

fun main() {
    for (q in listOf("small city dragon", "wizard", "the moon", "City city CITY"))
        println("%-19s -> %s".format("\"$q\"", ranked(q).joinToString { (doc, n) -> "$doc ($n)" }))
}
