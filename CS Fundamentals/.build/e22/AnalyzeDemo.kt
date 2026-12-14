fun main() {
    val samples = listOf(
        "The Fox's ﬁne CAFÉ",               // a possessive, the ﬁ ligature, an accent
        "Ｔｈｅ ＦＯＸ ｓａｉｄ",                 // full-width letters, as some keyboards type them
        "“Don’t,” said the Lion.",          // curly quotes and an apostrophe
        "running runs ran runner",
        "hoping hopping hoped hopped",
        "berries flies dies glasses foxes branches",
    )
    for (text in samples) {
        println(text)
        println("  terms   " + Analyzer.analyze(text, stem = false).joinToString(" ") { "${it.term}@${it.pos}" })
        println("  stemmed " + Analyzer.terms(text).joinToString(" "))
    }
}
