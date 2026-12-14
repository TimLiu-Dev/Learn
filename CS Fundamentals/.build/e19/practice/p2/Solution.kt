private val AMOUNT = Regex("(-?)([0-9]+)(?:\\.([0-9]{1,2}))?")   // kotlin.text.Regex is common

/** "12.05" -> 1205; null if the text isn't a plain amount with at most two decimals. */
fun parseCents(text: String): Long? {
    val m = AMOUNT.matchEntire(text) ?: return null
    val (sign, whole, fraction) = m.destructured
    val cents = whole.toLong() * 100 + fraction.padEnd(2, '0').toLong()   // "5" means 50 cents
    return if (sign == "-") -cents else cents
}
